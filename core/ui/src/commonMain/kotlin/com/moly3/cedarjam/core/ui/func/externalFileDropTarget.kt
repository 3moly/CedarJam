package com.moly3.cedarjam.core.ui.func

import androidx.compose.ui.Modifier

/** A file dropped onto the app from the OS (desktop drag & drop). */
class DroppedFile(
    val name: String,
    val extension: String,
    val bytes: ByteArray,
)

/**
 * Accepts files dragged from the OS (desktop). [onDrop] receives the dropped files with
 * their bytes already read; [onDragChange] toggles while a drag hovers (for highlighting).
 * Only implemented on desktop (JVM) — a no-op on mobile/web where OS file drops don't apply.
 */
expect fun Modifier.externalFileDropTarget(
    enabled: Boolean = true,
    onDragChange: (Boolean) -> Unit = {},
    onDrop: (List<DroppedFile>) -> Unit,
): Modifier
