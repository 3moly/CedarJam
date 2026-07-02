package com.moly3.cedarjam.shared.func

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.ByteArrayOutputStream

@RequiresApi(Build.VERSION_CODES.ICE_CREAM_SANDWICH)
actual fun convertToWebp(inputBytes: ByteArray, quality: Int): ByteArray? {
    return try {
        val bitmap = BitmapFactory.decodeByteArray(inputBytes, 0, inputBytes.size)
            ?: return null

        ByteArrayOutputStream().use { outputStream ->
            val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                if (quality >= 100) {
                    Bitmap.CompressFormat.WEBP_LOSSLESS
                } else {
                    Bitmap.CompressFormat.WEBP_LOSSY
                }
            } else {
                @Suppress("DEPRECATION")
                Bitmap.CompressFormat.WEBP
            }

            val success = bitmap.compress(format, quality.coerceIn(0, 100), outputStream)
            bitmap.recycle()

            if (success) outputStream.toByteArray() else null
        }
    } catch (e: Exception) {
        println("Failed to convert image: ${e.message}")
        null
    }
}

@RequiresApi(Build.VERSION_CODES.ICE_CREAM_SANDWICH)
actual fun convertToWebp(
    imageBitmap: ImageBitmap,
    quality: Int
): ByteArray? {
    return try {
        val bitmap = imageBitmap.asAndroidBitmap()

        ByteArrayOutputStream().use { outputStream ->
            val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                if (quality >= 100) {
                    Bitmap.CompressFormat.WEBP_LOSSLESS
                } else {
                    Bitmap.CompressFormat.WEBP_LOSSY
                }
            } else {
                @Suppress("DEPRECATION")
                Bitmap.CompressFormat.WEBP
            }

            val success = bitmap.compress(format, quality.coerceIn(0, 100), outputStream)

            if (success) outputStream.toByteArray() else null
        }
    } catch (e: Exception) {
        println("Failed to convert image: ${e.message}")
        null
    }
}

actual fun decodeToImageBitmap(bytes: ByteArray): ImageBitmap {
    return BitmapFactory.decodeByteArray(bytes, 0, bytes.size).asImageBitmap()
}