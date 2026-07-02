package com.moly3.cedarjam.core.ui.func

import androidx.compose.ui.Modifier

// Desktop OS file drop doesn't apply on Android; no-op.
actual fun Modifier.externalFileDropTarget(
    enabled: Boolean,
    onDragChange: (Boolean) -> Unit,
    onDrop: (List<DroppedFile>) -> Unit,
): Modifier = this
