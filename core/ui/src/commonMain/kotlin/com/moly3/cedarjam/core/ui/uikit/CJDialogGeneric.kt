package com.moly3.cedarjam.core.ui.uikit

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.ui.zIndex
import com.moly3.cedarjam.core.domain.dialog.DialogState
import com.moly3.cedarjam.core.domain.dialog.GlobalDialog
import com.moly3.cedarjam.core.domain.dialog.DialogTagToTagService
import com.moly3.cedarjam.core.domain.dialog.getData
import com.moly3.cedarjam.core.ui.compositions.LocalAppTheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun <Input, Result> CJDialogGeneric(
    dialog: GlobalDialog<Input, Result>,
    stackOffset: Int = 0, // Default to 0 (front)
    content: @Composable (Input) -> Unit
) {
//    val scope = rememberCoroutineScope()
//    val dialogState by dialog.inputData.collectAsState()

    val offsetX = (-60 * stackOffset).dp
    val animatedOffset by animateDpAsState(offsetX)

//    val currentData = dialogState.getData()

    // Explicitly determine state
//    val isOpened = dialogState is DialogState.Opened
//    val isClosing = dialogState is DialogState.Closing

//    val state = rememberSlotModalBottomSheetState(
//        data = currentData as Input, // This can now be NULL safely
//        isOpened = isOpened,         // The helper uses this for visibility
//        isClosing = isClosing,
//        onAnimationFinished = {
//            scope.launch { dialog.confirmHidden() }
//        }
//    ) { input ->
//        content(input)
//    }
    val scope = rememberCoroutineScope()
    val dialogState by dialog.inputData.collectAsState()
    val currentData = dialogState.getData()
    val isOpened = dialogState is DialogState.Opened

// keep the last non-null input alive during the close animation
    var lastInput by remember { mutableStateOf<Input?>(null) }
    (currentData as? Input)?.let { lastInput = it }

    if (dialogState !is DialogState.Hidden) {
        if (dialog.isGenericDialog) {
            val maxWidth = if (dialog is DialogTagToTagService) 620.dp else 400.dp
            lastInput?.let { input ->
                CJModalBottomSheet(
                    visible = isOpened,
                    onDismissRequest = { scope.launch { dialog.requestClose(dialog.closeValue) } },
                    onHidden = { scope.launch { dialog.confirmHidden() } },
                    containerColor = LocalAppTheme.current.colors.backgroundSecondary,
                    maxWidth = maxWidth,
                ) {
                    content(input)
                }
            }
        } else {
//                    state.sheetContent.value(this)
//                }
//            }
//        } else {
            Popup(
                properties = PopupProperties(focusable = true),
                onDismissRequest = {
                    scope.launch { dialog.requestClose(dialog.closeValue) }
                }
            ) {
                Column(Modifier.fillMaxSize()) {
                    lastInput?.let { input ->
                        content(input)
                    }

//                    state.sheetContent.value(this)
                }
            }
        }
    }
}