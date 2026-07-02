package com.moly3.cedarjam.core.ui.func

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image

actual fun encodeWebp(imageBitmap: ImageBitmap, quality: Int): ByteArray? {
    return try {
        Image.makeFromBitmap(imageBitmap.asSkiaBitmap())
            .encodeToData(EncodedImageFormat.WEBP, quality)
            ?.bytes
    } catch (e: Exception) {
        null
    }
}

actual fun decodeImageBitmapOrNull(bytes: ByteArray): ImageBitmap? {
    return try {
        Image.makeFromEncoded(bytes).toComposeImageBitmap()
    } catch (e: Exception) {
        null
    }
}
