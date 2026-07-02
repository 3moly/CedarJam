package com.moly3.cedarjam.shared.ui.dialog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.moly3.cedarjam.core.domain.dialog.DialogColorPickerService
import com.moly3.cedarjam.core.domain.dialog.DialogDeleteService
import com.moly3.cedarjam.core.domain.dialog.GlobalDialog
import com.moly3.cedarjam.core.ui.dialog.DialogRegistry
import com.moly3.cedarjam.core.ui.uikit.AppThemePreview
import com.moly3.cedarjam.core.ui.uikit.CJButton
import com.moly3.cedarjam.core.ui.uikit.CJText
import com.moly3.cedarjam.ui.Res
import com.moly3.cedarjam.ui.cancel
import com.moly3.cedarjam.ui.delete
import com.moly3.cedarjam.ui.delete_this_item
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@Composable
fun DialogDeleteUI(
    dialog: DialogDeleteService,
) {
    val scope = rememberCoroutineScope()
    val leftButton = remember { FocusRequester() }
    val rightButton = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        rightButton.requestFocus()
    }
    Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        CJText(text = stringResource(Res.string.delete_this_item), fontSize = 24.sp)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            CJButton(
                modifier = Modifier
                    .height(32.dp)
                    .focusRequester(leftButton)
                    .focusProperties {
                        right = rightButton
                    },
                text = stringResource(Res.string.delete),
                backColor = Color(0xFFFE4345),
                onClick = {
                    scope.launch {
                        dialog.setResult(true)
                    }
                })
            CJButton(
                modifier = Modifier
                    .height(32.dp)
                    .focusRequester(rightButton)
                    .focusProperties {
                        left = leftButton
                    },
                text = stringResource(Res.string.cancel),
                onClick = {
                    scope.launch {
                        dialog.requestClose(false)
                    }
                })
        }
    }
}

@Preview
@Composable
fun DialogDeleteUIPreview() {
    AppThemePreview {
        val dialog = DialogDeleteService(DialogRegistry())

        dialog.openImmediate(Unit)

//        DialogDeleteUI(dialog = dialog)
    }
}