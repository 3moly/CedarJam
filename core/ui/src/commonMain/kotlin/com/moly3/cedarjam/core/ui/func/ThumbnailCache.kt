package com.moly3.cedarjam.core.ui.func

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalInspectionMode
import com.moly3.cedarjam.core.domain.func.hiddenDirectory
import com.moly3.cedarjam.core.domain.func.pathWrapper
import com.moly3.cedarjam.core.domain.io
import com.moly3.cedarjam.core.ui.compositions.LocalWorkspacePath
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.io.buffered
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem
import kotlinx.io.readByteArray

/**
 * Workspace-backed thumbnail cache. Anything that renders a heavy resource (PDF
 * pages, crops) for a *preview* should go through here instead of rendering on
 * every recomposition/scroll.
 *
 * Lookup order on a request: in-memory LRU → `<workspace>/<hidden>/image_cache/<key>.webp`
 * on disk → render (the expensive path) then persist the result as WebP. The disk
 * layer survives restarts and is shared by every UI surface, so a book page is
 * rendered at most once per workspace.
 *
 * All entry points are `suspend` and must be called off the main thread.
 */
object ThumbnailCache {

    private const val CACHE_DIR = "image_cache"
    private const val WEBP_QUALITY = 75

    /** Default render scale for previews — small enough to stay cheap, sharp enough for cards. */
    const val THUMB_DENSITY = 0.6f

    /**
     * Keeps recently shown bitmaps hot so short scrolls never re-decode from disk.
     * Bounded so off-screen previews don't pin too much memory — the WebP disk layer
     * is the real cache; this is just a smoothing buffer.
     */
    private const val MEMORY_CAPACITY = 32
    private val memory = LinkedHashMap<String, ImageBitmap>()
    private val memoryMutex = Mutex()

    private val keyMutexes = HashMap<String, Mutex>()
    private val keyMutexesGuard = Mutex()

    /** PDF renderers are not reentrant/thread-safe — serialise the actual renders. */
    private val pdfRenderMutex = Mutex()

    private suspend fun memGet(key: String): ImageBitmap? = memoryMutex.withLock {
        // Re-insert to mark most-recently-used (commonMain LinkedHashMap is insertion-ordered).
        val value = memory.remove(key) ?: return@withLock null
        memory[key] = value
        value
    }

    private suspend fun memPut(key: String, bitmap: ImageBitmap) = memoryMutex.withLock {
        memory.remove(key)
        memory[key] = bitmap
        while (memory.size > MEMORY_CAPACITY) {
            val oldest = memory.keys.iterator().next()
            memory.remove(oldest)
        }
    }

    private suspend fun keyMutex(key: String): Mutex = keyMutexesGuard.withLock {
        keyMutexes.getOrPut(key) { Mutex() }
    }

    /**
     * Return the thumbnail for [cacheKey], rendering via [render] only on a full miss.
     * [render] is invoked at most once across concurrent callers for the same key.
     */
    suspend fun loadOrRender(
        workspaceFullPath: String,
        cacheKey: String,
        render: suspend () -> ImageBitmap?,
    ): ImageBitmap? {
        memGet(cacheKey)?.let { return it }
        return keyMutex(cacheKey).withLock {
            memGet(cacheKey) ?: run {
                val file = pathWrapper(
                    workspaceFullPath, hiddenDirectory, CACHE_DIR, "$cacheKey.webp"
                ).pathString

                val fromDisk = readBytesOrNull(file)?.let { decodeImageBitmapOrNull(it) }
                if (fromDisk != null) {
                    memPut(cacheKey, fromDisk)
                    fromDisk
                } else {
                    render()?.also { rendered ->
                        runCatching {
                            encodeWebp(rendered, WEBP_QUALITY)?.let { writeBytes(file, it) }
                        }
                        memPut(cacheKey, rendered)
                    }
                }
            }
        }
    }

    /** Best-effort encode of [bitmap] to a WebP file at [path]. Returns true on success. */
    fun writeWebp(path: String, bitmap: ImageBitmap, quality: Int = WEBP_QUALITY): Boolean {
        val bytes = encodeWebp(bitmap, quality) ?: return false
        return runCatching { writeBytes(path, bytes) }.isSuccess
    }

    /** Serialised, exception-safe PDF page render. [page0] is 0-based. */
    suspend fun renderPdfPage(fullPath: String, page0: Int, density: Float): ImageBitmap? =
        pdfRenderMutex.withLock {
            runCatching { getPdfImage(fullPath, page0, density) }.getOrNull()
        }

    /** Byte size of the source file — folded into cache keys so edits invalidate stale thumbnails. */
    fun fileSignature(fullPath: String): Long = try {
        SystemFileSystem.metadataOrNull(Path(fullPath))?.size ?: 0L
    } catch (e: Exception) {
        0L
    }

    fun pdfPageKey(bookRelativePath: String, page: Int, density: Float, signature: Long): String =
        "pdf_${stableHash(bookRelativePath)}_p${page}_d${(density * 100).toInt()}_$signature"

    fun cropKey(
        bookRelativePath: String,
        page: Int,
        x: Float, y: Float, width: Float, height: Float,
        signature: Long,
    ): String = "crop_${stableHash(bookRelativePath)}_p${page}_" +
        "${qi(x)}_${qi(y)}_${qi(width)}_${qi(height)}_$signature"

    private fun qi(f: Float): Int = (f * 1000).toInt()

    private fun stableHash(value: String): String {
        var hash = 0L
        for (char in value) hash = 31L * hash + char.code
        return (hash and 0xFFFFFFFFL).toString(16)
    }

    private fun readBytesOrNull(path: String): ByteArray? = try {
        val p = Path(path)
        if (!SystemFileSystem.exists(p)) null
        else SystemFileSystem.source(p).buffered().use { it.readByteArray() }
    } catch (e: Exception) {
        null
    }

    private fun writeBytes(path: String, bytes: ByteArray) {
        val p = Path(path)
        p.parent?.let { if (!SystemFileSystem.exists(it)) SystemFileSystem.createDirectories(it) }
        SystemFileSystem.sink(p).buffered().use { it.write(bytes) }
    }
}

/**
 * Cached thumbnail of a PDF page. Drop-in for synchronous PDF rendering in any
 * preview/grid — the page is rendered once per workspace and reused everywhere.
 *
 * @param bookRelativePath workspace-relative path to the PDF (null/blank ⇒ no image).
 * @param page 1-based page number.
 */
@Composable
fun rememberPdfThumbnail(
    bookRelativePath: String?,
    page: Int = 1,
    density: Float = ThumbnailCache.THUMB_DENSITY,
): ImageBitmap? {
    val workspace = LocalWorkspacePath.current
    var bitmap by remember(bookRelativePath, page, density, workspace) {
        mutableStateOf<ImageBitmap?>(null)
    }
    if (LocalInspectionMode.current) {
        bitmap = generatePreviewBitmap()
    }
    LaunchedEffect(bookRelativePath, page, density, workspace) {
        if (bookRelativePath.isNullOrEmpty() || workspace.isEmpty()) {
            bitmap = null
            return@LaunchedEffect
        }
        launch(io) {
            val full = pathWrapper(workspace, bookRelativePath).pathString
            val signature = ThumbnailCache.fileSignature(full)
            val key = ThumbnailCache.pdfPageKey(bookRelativePath, page, density, signature)
            val result = ThumbnailCache.loadOrRender(workspace, key) {
                ThumbnailCache.renderPdfPage(full, (page - 1).coerceAtLeast(0), density)
            }
            withContext(Dispatchers.Main) { bitmap = result }
        }
    }
    return bitmap
}

/**
 * Cached crop of a normalised region on a PDF page. Shares the page render with
 * [rememberPdfThumbnail] (same `density`), so showing a highlight plus its page
 * preview costs a single PDF render.
 */
@Composable
fun rememberPdfCropThumbnail(
    bookRelativePath: String?,
    page: Int,
    x: Float,
    y: Float,
    width: Float,
    height: Float,
    density: Float = ThumbnailCache.THUMB_DENSITY,
): ImageBitmap? {
    val workspace = LocalWorkspacePath.current
    var bitmap by remember(bookRelativePath, page, x, y, width, height, density, workspace) {
        mutableStateOf<ImageBitmap?>(null)
    }
    LaunchedEffect(bookRelativePath, page, x, y, width, height, density, workspace) {
        if (bookRelativePath.isNullOrEmpty() || workspace.isEmpty()) {
            bitmap = null
            return@LaunchedEffect
        }
        launch(io) {
            val full = pathWrapper(workspace, bookRelativePath).pathString
            val signature = ThumbnailCache.fileSignature(full)
            val pageKey = ThumbnailCache.pdfPageKey(bookRelativePath, page, density, signature)
            val cropK = ThumbnailCache.cropKey(bookRelativePath, page, x, y, width, height, signature)
            val result = ThumbnailCache.loadOrRender(workspace, cropK) {
                val pageBitmap = ThumbnailCache.loadOrRender(workspace, pageKey) {
                    ThumbnailCache.renderPdfPage(full, (page - 1).coerceAtLeast(0), density)
                } ?: return@loadOrRender null
                pageBitmap.cropNormalized(x, y, width, height)
            }
            withContext(Dispatchers.Main) { bitmap = result }
        }
    }
    return bitmap
}
