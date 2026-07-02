package com.moly3.cedarjam.core.ui.func

import androidx.compose.ui.graphics.ImageBitmap

/**
 * Encode a bitmap to WebP bytes for on-disk thumbnail caching. Returns null if the
 * platform can't encode (the cache then keeps the bitmap in memory only).
 */
expect fun encodeWebp(imageBitmap: ImageBitmap, quality: Int = 75): ByteArray?

/** Decode cached image bytes (WebP/PNG/…) back into a bitmap, or null on failure. */
expect fun decodeImageBitmapOrNull(bytes: ByteArray): ImageBitmap?
