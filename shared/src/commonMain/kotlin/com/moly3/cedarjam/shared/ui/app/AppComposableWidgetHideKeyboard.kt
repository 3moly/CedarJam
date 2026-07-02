package com.moly3.cedarjam.shared.ui.app

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.mandatorySystemGesturesPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.safeGesturesPadding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.moly3.cedarjam.core.domain.func.getPlatform
import com.moly3.cedarjam.core.domain.model.Platform
import com.moly3.cedarjam.core.ui.func.imePaddingCJ
import com.moly3.cedarjam.core.ui.func.keyboardAsState
import com.moly3.cedarjam.core.ui.func.navigationBarsPaddingCJ
import vector.CommonIcHideKeyboard

@Composable
fun BoxScope.AppComposableWidgetHideKeyboard() {
    val keyboard = LocalSoftwareKeyboardController.current
    // Drive BOTH visibility and position from the SAME source.
    val imeBottom = WindowInsets.ime.getBottom(LocalDensity.current)
    if (imeBottom > 0 && getPlatform() == Platform.Ios) {
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .imePadding()
                .padding(end = 24.dp)
                .zIndex(Float.MAX_VALUE)
        ) {
            HideKeyboardCard(modifier = Modifier, onClick = { keyboard?.hide() })
        }
    }
}


@Composable
fun HideKeyboardCard(modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .size(50.dp)
            .background(Color.White)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = rememberVectorPainter(CommonIcHideKeyboard),
            contentDescription = null,
            modifier = Modifier.size(24.dp)
        )
    }
}