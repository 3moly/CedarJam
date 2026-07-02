package com.moly3.cedarjam.core.ui.func

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageBitmapConfig
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import co.touchlab.kermit.Logger
import com.moly3.cedarjam.core.domain.func.hiddenDirectory
import com.moly3.cedarjam.core.domain.func.pathWrapper
import com.moly3.cedarjam.core.domain.io
import com.moly3.cedarjam.core.domain.model.canvas.ShapeData
import com.moly3.cedarjam.core.domain.model.canvas.ShapeImpl
import com.moly3.cedarjam.core.domain.model.canvas.StylusPathImpl
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.io.buffered
import kotlinx.io.files.Path as IoPath
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

/**
 * Renders a small thumbnail of a `.canvas` file (shapes / freehand drawings /
 * connections) and caches it as a PNG inside the workspace `image_cache`, then
 * serves it to coil via [AsyncImage]. The cache key embeds the file size, so a
 * change to the canvas regenerates the preview. Mirrors [PdfPreviewLoader].
 */
object CanvasPreviewLoader {

    private val json = Json {
        ignoreUnknownKeys = true
        classDiscriminator = "type"
    }

    private val cacheMap = mutableMapOf<String, String>()
    private val mutexMap = mutableMapOf<String, Mutex>()
    private val mapMutex = Mutex()
    private val globalRenderMutex = Mutex()

    fun getCachedPath(fullPath: String): String? = cacheMap[fullPath]

    fun putCachedPath(fullPath: String, previewPath: String) {
        cacheMap[fullPath] = previewPath
    }

    /** @return the cached preview path, or null when the canvas has nothing to draw. */
    suspend fun loadOrGenerate(fullPath: String, fileToSave: String): String? {
        val mutex = mapMutex.withLock { mutexMap.getOrPut(fileToSave) { Mutex() } }

        return mutex.withLock {
            if (SystemFileSystem.exists(IoPath(fileToSave))) return fileToSave

            globalRenderMutex.withLock {
                if (SystemFileSystem.exists(IoPath(fileToSave))) return fileToSave

                val text = SystemFileSystem.source(IoPath(fullPath)).buffered().use { it.readString() }
                val bitmap = renderCanvasPreview(text) ?: return null
                bitmap.saveAsPng(fileToSave)
                fileToSave
            }
        }
    }

    private fun renderCanvasPreview(text: String, targetMax: Int = 512): ImageBitmap? {
        val root = json.parseToJsonElement(text).jsonObject

        val shapes = (root["shapes"]?.jsonArray ?: emptyList()).mapNotNull {
            runCatching { json.decodeFromJsonElement<ShapeImpl>(it) }.getOrNull()
        }
        val drawings = (root["drawing"]?.jsonArray ?: emptyList()).mapNotNull {
            runCatching { json.decodeFromJsonElement<StylusPathImpl>(it) }.getOrNull()
        }
        val connections = (root["connections"]?.jsonArray ?: emptyList()).mapNotNull { el ->
            val obj = runCatching { el.jsonObject }.getOrNull() ?: return@mapNotNull null
            val from = obj["fromBox"]?.jsonPrimitive?.longOrNull ?: return@mapNotNull null
            val to = obj["toBox"]?.jsonPrimitive?.longOrNull ?: return@mapNotNull null
            from to to
        }

        if (shapes.isEmpty() && drawings.isEmpty()) return null

        // World bounds across every primitive.
        var minX = Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        fun include(x: Float, y: Float) {
            if (x < minX) minX = x
            if (y < minY) minY = y
            if (x > maxX) maxX = x
            if (y > maxY) maxY = y
        }
        for (s in shapes) {
            include(s.position.x, s.position.y)
            include(s.position.x + s.size.x, s.position.y + s.size.y)
        }
        for (d in drawings) for (p in d.points) include(p.x, p.y)
        if (minX > maxX || minY > maxY) return null

        val pad = maxOf(maxX - minX, maxY - minY) * 0.06f + 8f
        minX -= pad; minY -= pad; maxX += pad; maxY += pad
        val worldW = (maxX - minX).coerceAtLeast(1f)
        val worldH = (maxY - minY).coerceAtLeast(1f)
        val scale = targetMax / maxOf(worldW, worldH)

        val bw = (worldW * scale).toInt().coerceIn(1, targetMax)
        val bh = (worldH * scale).toInt().coerceIn(1, targetMax)
        fun tx(x: Float) = (x - minX) * scale
        fun ty(y: Float) = (y - minY) * scale

        val bitmap = ImageBitmap(bw, bh, config = ImageBitmapConfig.Argb8888)
        val canvas = Canvas(bitmap)

        // Connections first, behind the shapes.
        val byId = shapes.associateBy { it.id }
        val connectionPaint = Paint().apply {
            color = Color(0xFF9E9E9E)
            style = PaintingStyle.Stroke
            strokeWidth = (1.5f * scale).coerceIn(1f, 4f)
            isAntiAlias = true
        }
        for ((fromId, toId) in connections) {
            val a = byId[fromId] ?: continue
            val b = byId[toId] ?: continue
            canvas.drawLine(
                Offset(tx(a.position.x + a.size.x / 2f), ty(a.position.y + a.size.y / 2f)),
                Offset(tx(b.position.x + b.size.x / 2f), ty(b.position.y + b.size.y / 2f)),
                connectionPaint
            )
        }

        val fillPaint = Paint().apply { style = PaintingStyle.Fill; isAntiAlias = true }
        val borderPaint = Paint().apply {
            color = Color(0xFFBDBDBD)
            style = PaintingStyle.Stroke
            strokeWidth = (1f * scale).coerceIn(1f, 3f)
            isAntiAlias = true
        }
        val strokePaint = Paint().apply {
            style = PaintingStyle.Stroke
            strokeCap = StrokeCap.Round
            strokeJoin = StrokeJoin.Round
            isAntiAlias = true
        }

        for (s in shapes) {
            val left = tx(s.position.x)
            val top = ty(s.position.y)
            val right = left + s.size.x * scale
            val bottom = top + s.size.y * scale
            when (val data = s.data) {
                is ShapeData.Drawing -> {
                    // Path points are local to the shape box.
                    drawStylusPath(
                        canvas = canvas,
                        paint = strokePaint,
                        color = data.value.color,
                        pointsX = data.value.points.map { left + it.x * scale },
                        pointsY = data.value.points.map { top + it.y * scale },
                        strokeWidths = data.value.points.map { (it.strokeWidth * scale).coerceAtLeast(1f) }
                    )
                }

                is ShapeData.Text, is ShapeData.FileNode, is ShapeData.CollectionRow -> {
                    fillPaint.color = s.color ?: Color(0xFF6E7787)
                    canvas.drawRect(Rect(left, top, right, bottom), fillPaint)
                    canvas.drawRect(Rect(left, top, right, bottom), borderPaint)
                }
            }
        }

        // Standalone freehand drawings (world coordinates).
        for (d in drawings) {
            drawStylusPath(
                canvas = canvas,
                paint = strokePaint,
                color = d.color,
                pointsX = d.points.map { tx(it.x) },
                pointsY = d.points.map { ty(it.y) },
                strokeWidths = d.points.map { (it.strokeWidth * scale).coerceAtLeast(1f) }
            )
        }

        return bitmap
    }

    private fun drawStylusPath(
        canvas: Canvas,
        paint: Paint,
        color: Color,
        pointsX: List<Float>,
        pointsY: List<Float>,
        strokeWidths: List<Float>
    ) {
        if (pointsX.size < 2) return
        paint.color = color
        val path = Path()
        path.moveTo(pointsX[0], pointsY[0])
        for (i in 1 until pointsX.size) {
            val midX = (pointsX[i - 1] + pointsX[i]) / 2f
            val midY = (pointsY[i - 1] + pointsY[i]) / 2f
            paint.strokeWidth = (strokeWidths[i - 1] + strokeWidths[i]) / 2f
            if (i == 1) path.lineTo(midX, midY) else path.quadraticTo(pointsX[i - 1], pointsY[i - 1], midX, midY)
            canvas.drawPath(path, paint)
            path.reset()
            path.moveTo(midX, midY)
        }
    }
}

@Composable
fun rememberCanvasImage(
    workspaceFullPath: String?,
    fullPath: String?
): String? {
    val initialValue = remember(fullPath) {
        fullPath?.let { CanvasPreviewLoader.getCachedPath(it) }
    }
    var previewPath by remember(fullPath) { mutableStateOf(initialValue) }

    LaunchedEffect(fullPath, workspaceFullPath) {
        if (previewPath != null) return@LaunchedEffect
        if (fullPath == null || workspaceFullPath == null) {
            previewPath = null
            return@LaunchedEffect
        }
        launch(io) {
            try {
                val size = SystemFileSystem.metadataOrNull(IoPath(fullPath))?.size ?: 0L
                val pathHash = canvasStableHash(fullPath)
                val fileToSave = pathWrapper(
                    workspaceFullPath,
                    hiddenDirectory,
                    "image_cache",
                    "canvas_preview_${pathHash}_$size.png"
                ).pathString

                val result = CanvasPreviewLoader.loadOrGenerate(fullPath, fileToSave)
                if (result != null) {
                    withContext(Dispatchers.Main) {
                        CanvasPreviewLoader.putCachedPath(fullPath, result)
                        previewPath = result
                    }
                }
            } catch (exc: Exception) {
                Logger.w { "rememberCanvasImage: $exc" }
            }
        }
    }

    return previewPath
}

private fun canvasStableHash(str: String): String {
    var hash = 0L
    for (char in str) hash = 31L * hash + char.code
    return (hash and 0xFFFFFFFFL).toString(16)
}
