package com.moly3.cedarjam.shared.ui.dialog

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.zIndex
import com.moly3.cedarjam.core.domain.dialog.DialogColorPickerService
import com.moly3.cedarjam.core.domain.dialog.DialogDeleteService
import com.moly3.cedarjam.core.domain.dialog.DialogFullViewMediaService
import com.moly3.cedarjam.core.domain.dialog.GlobalDialog
import com.moly3.cedarjam.core.ui.dialog.DialogRegistry
import com.moly3.cedarjam.core.ui.func.flatClickable
import com.moly3.cedarjam.core.ui.uikit.AppThemePreview
import com.moly3.cedarjam.core.ui.uikit.CJButton
import com.moly3.cedarjam.core.ui.uikit.CJText
import io.ktor.utils.io.core.Input
import kotlinx.coroutines.launch

@Composable
fun DialogFullViewMediaUI(
    dialog: DialogFullViewMediaService,
    input: DialogFullViewMediaService.Input
) {
    val scope = rememberCoroutineScope()
    Box(
        Modifier.fillMaxSize().background(Color.Black.copy(0.2f))
            .flatClickable {
                scope.launch {
                    dialog.setResult(Unit)
                }
            }) {
        when (input) {
            is DialogFullViewMediaService.Input.Image -> {
                Image(
                    bitmap = input.value,
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

    }
}