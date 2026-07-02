package com.moly3.cedarjam.shared.service

import androidx.compose.ui.graphics.ImageBitmap
import com.moly3.cedarjam.core.domain.service.IImageTransform
import com.moly3.cedarjam.core.ui.func.cropNormalized

class ImageTransform : IImageTransform {
    override fun getPdfImage(
        path: String,
        page: Int,
        density: Float
    ): ImageBitmap {
        return com.moly3.cedarjam.core.ui.func.getPdfImage(
            path = path,
            page = page,
            density = density
        )
    }

    override fun cropNormalized(
        imageBitmap: ImageBitmap,
        x: Float,
        y: Float,
        width: Float,
        height: Float
    ): ImageBitmap {
        return imageBitmap.cropNormalized(
            x = x,
            y = y,
            width = width,
            height = height
        )
    }

    override fun convertToWebp(
        inputBytes: ByteArray,
        quality: Int
    ): ByteArray? {
        return com.moly3.cedarjam.shared.func.convertToWebp(inputBytes, quality)
    }

    override fun convertToWebp(imageBitmap: ImageBitmap, quality: Int): ByteArray? {
        return com.moly3.cedarjam.shared.func.convertToWebp(imageBitmap, quality)
    }

    override fun decodeToImageBitmap(bytes: ByteArray): ImageBitmap {
        return com.moly3.cedarjam.shared.func.decodeToImageBitmap(bytes)
    }
}