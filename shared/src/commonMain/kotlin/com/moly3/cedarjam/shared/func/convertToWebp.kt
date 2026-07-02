package com.moly3.cedarjam.shared.func

import androidx.compose.ui.graphics.ImageBitmap

expect fun convertToWebp(inputBytes: ByteArray, quality: Int = 80): ByteArray?
expect fun convertToWebp(imageBitmap: ImageBitmap, quality: Int = 80): ByteArray?
expect fun decodeToImageBitmap(bytes: ByteArray): ImageBitmap