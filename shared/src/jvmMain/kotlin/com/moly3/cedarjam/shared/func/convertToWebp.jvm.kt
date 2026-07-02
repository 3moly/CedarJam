package com.moly3.cedarjam.shared.func

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asSkiaBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import org.jetbrains.skia.EncodedImageFormat
import org.jetbrains.skia.Image

actual fun convertToWebp(inputBytes: ByteArray, quality: Int): ByteArray? {
    return try {
        val image = Image.makeFromEncoded(inputBytes)
        val webpData = image.encodeToData(EncodedImageFormat.WEBP, quality)
        webpData?.bytes
    } catch (e: Exception) {
        println("Failed to convert image: ${e.message}")
        null
    }
}

actual fun convertToWebp(
    imageBitmap: ImageBitmap,
    quality: Int
): ByteArray? {
    return try {
        val image = Image.makeFromBitmap(imageBitmap.asSkiaBitmap())
        val webpData = image.encodeToData(EncodedImageFormat.WEBP, quality)
        webpData?.bytes
    } catch (e: Exception) {
        println("Failed to convert image: ${e.message}")
        null
    }
}

actual fun decodeToImageBitmap(bytes: ByteArray): ImageBitmap {
    return Image.makeFromEncoded(bytes).toComposeImageBitmap()
}