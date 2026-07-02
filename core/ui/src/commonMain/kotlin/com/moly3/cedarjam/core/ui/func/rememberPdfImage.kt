package com.moly3.cedarjam.core.ui.func

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import co.touchlab.kermit.Logger
import com.moly3.cedarjam.core.domain.func.hiddenDirectory
import com.moly3.cedarjam.core.domain.func.pathWrapper
import com.moly3.cedarjam.core.domain.io
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.io.files.Path
import kotlinx.io.files.SystemFileSystem

object PdfPreviewLoader {

    private val cacheMap = mutableMapOf<String, String>()
    private val mutexMap = mutableMapOf<String, Mutex>()
    private val mapMutex = Mutex()
    private val globalRenderMutex = Mutex()

    fun getCachedPath(fullPath: String): String? {
        return cacheMap[fullPath]
    }

    fun putCachedPath(fullPath: String, previewPath: String) {
        cacheMap[fullPath] = previewPath
    }

    suspend fun loadOrGenerate(
        fullPath: String,
        fileToSave: String
    ): String {

        val mutex = mapMutex.withLock {
            mutexMap.getOrPut(fileToSave) { Mutex() }
        }

        return mutex.withLock {

            // If another coroutine already generated it
            if (SystemFileSystem.exists(Path(fileToSave))) {
                return fileToSave
            }

            globalRenderMutex.withLock {
                // Double check if another coroutine generated it while waiting for the global lock
                if (SystemFileSystem.exists(Path(fileToSave))) {
                    return fileToSave
                }

                val bitmap = getPdfImage(
                    fullPath,
                    page = 0,
                    density = 0.1f
                )

                // Persist as WebP; fall back to PNG bytes if the platform can't encode WebP
                // (Coil sniffs content, so the .webp filename is fine either way).
                if (!ThumbnailCache.writeWebp(fileToSave, bitmap)) {
                    bitmap.saveAsPng(fileToSave)
                }

                fileToSave
            }
        }
    }
}

@Composable
fun rememberPdfImage(
    workspaceFullPath: String?,
    fullPath: String?
): String? {

    val initialValue = remember(fullPath) {
        fullPath?.let { PdfPreviewLoader.getCachedPath(it) }
    }
    var previewPath by remember(fullPath) { mutableStateOf(initialValue) }

    LaunchedEffect(fullPath, workspaceFullPath) {
        if (previewPath != null) return@LaunchedEffect

        val loader: PdfPreviewLoader = PdfPreviewLoader
        if (fullPath == null || workspaceFullPath == null) {
            previewPath = null
            return@LaunchedEffect
        }

        launch(io) {
            try {
                val size = SystemFileSystem.metadataOrNull(Path(fullPath))?.size ?: 0L
                val pathHash = getStableStringHash(fullPath)
                val fileToSave = pathWrapper(
                    workspaceFullPath,
                    hiddenDirectory,
                    "image_cache",
                    "pdf_preview_${pathHash}_$size.webp"
                ).pathString

                val result = loader.loadOrGenerate(
                    fullPath,
                    fileToSave
                )
                withContext(Dispatchers.Main) {
                    loader.putCachedPath(fullPath, result)
                    previewPath = result
                }
            } catch (exc: Exception) {
                Logger.w { exc.toString() }
            }
        }
    }

    return previewPath
}

private fun getStableStringHash(str: String): String {
    var hash = 0L
    for (char in str) {
        hash = 31L * hash + char.code
    }
    val positiveHash = hash and 0xFFFFFFFFL
    return positiveHash.toString(16)
}