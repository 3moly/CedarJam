package com.moly3.cedarjam.core.ui.func

import androidx.compose.ui.Modifier

// OS file drag & drop is a desktop concept; no-op on iOS.
actual fun Modifier.externalFileDropTarget(
    enabled: Boolean,
    onDragChange: (Boolean) -> Unit,
    onDrop: (List<DroppedFile>) -> Unit,
): Modifier = this
