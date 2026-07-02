package com.moly3.cedarjam.core.ui.func

import androidx.compose.foundation.draganddrop.dragAndDropTarget
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draganddrop.DragAndDropEvent
import androidx.compose.ui.draganddrop.DragAndDropTarget
import androidx.compose.ui.draganddrop.awtTransferable
import co.touchlab.kermit.Logger
import java.awt.datatransfer.DataFlavor
import java.io.File

@OptIn(ExperimentalComposeUiApi::class)
actual fun Modifier.externalFileDropTarget(
    enabled: Boolean,
    onDragChange: (Boolean) -> Unit,
    onDrop: (List<DroppedFile>) -> Unit,
): Modifier = composed {
    if (!enabled) return@composed this@externalFileDropTarget

    val target = remember(onDrop, onDragChange) {
        object : DragAndDropTarget {
            override fun onEntered(event: DragAndDropEvent) = onDragChange(true)
            override fun onExited(event: DragAndDropEvent) = onDragChange(false)
            override fun onEnded(event: DragAndDropEvent) = onDragChange(false)

            override fun onDrop(event: DragAndDropEvent): Boolean {
                onDragChange(false)
                val transferable = try {
                    event.awtTransferable
                } catch (e: Exception) {
                    return false
                }
                if (!transferable.isDataFlavorSupported(DataFlavor.javaFileListFlavor)) return false
                @Suppress("UNCHECKED_CAST")
                val files = try {
                    transferable.getTransferData(DataFlavor.javaFileListFlavor) as? List<File>
                } catch (e: Exception) {
                    Logger.e(e) { "external drop: failed to read file list" }
                    null
                } ?: return false

                val dropped = files.filter { it.isFile }.mapNotNull { f ->
                    try {
                        DroppedFile(
                            name = f.nameWithoutExtension,
                            extension = f.extension,
                            bytes = f.readBytes(),
                        )
                    } catch (e: Exception) {
                        Logger.e(e) { "external drop: failed to read ${f.name}" }
                        null
                    }
                }
                if (dropped.isEmpty()) return false
                onDrop(dropped)
                return true
            }
        }
    }

    this@externalFileDropTarget.dragAndDropTarget(
        shouldStartDragAndDrop = { true },
        target = target,
    )
}
