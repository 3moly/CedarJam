package com.moly3.cedarjam.core.ui.func

import androidx.compose.ui.Modifier

// No desktop-style OS file drop on web; no-op.
actual fun Modifier.externalFileDropTarget(
    enabled: Boolean,
    onDragChange: (Boolean) -> Unit,
    onDrop: (List<DroppedFile>) -> Unit,
): Modifier = this
