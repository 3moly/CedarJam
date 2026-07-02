package com.moly3.cedarjam.core.ui.uikit

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

val LocalBottomSheetScrollController = staticCompositionLocalOf<((Boolean) -> Unit)?> { null }

@Composable
fun CJModalBottomSheet(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    onHidden: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = Color.White,
    scrimColor: Color = Color.Black.copy(alpha = 0.4f),
    shape: Shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp),
    maxWidth: Dp = 400.dp,
    dragHandle: @Composable (() -> Unit)? = { CJSheetGrabber() },
    content: @Composable ColumnScope.() -> Unit,
) {
    val scope = rememberCoroutineScope()

    // 0f = fully shown, sheetHeight = fully hidden (translated below the screen).
    var sheetOffset by remember { mutableFloatStateOf(0f) }
    var sheetHeight by remember { mutableFloatStateOf(0f) }
    var hasAppeared by remember { mutableStateOf(false) }
    var animJob by remember { mutableStateOf<Job?>(null) }
    var isScrollAtTop by remember { mutableStateOf(true) }

    // Runs inside the gesture coroutine (auto-cancelled if a new gesture starts).
    suspend fun settle(velocity: Float) {
        val dismiss = sheetOffset > sheetHeight * 0.35f || velocity > 1200f
        animate(sheetOffset, if (dismiss) sheetHeight else 0f, animationSpec = tween(220)) { v, _ ->
            sheetOffset = v
        }
        if (dismiss) onDismissRequest()
    }

    // Enter / exit animation, driven by `visible`. Cancelled by drag (animJob).
    LaunchedEffect(visible, sheetHeight) {
        if (sheetHeight == 0f) return@LaunchedEffect
        animJob?.cancel()
        animJob = scope.launch {
            if (visible) {
                if (!hasAppeared) {
                    sheetOffset = sheetHeight; hasAppeared = true
                }
                animate(sheetOffset, 0f, animationSpec = tween(300)) { v, _ -> sheetOffset = v }
            } else {
                animate(
                    sheetOffset,
                    sheetHeight,
                    animationSpec = tween(250)
                ) { v, _ -> sheetOffset = v }
                onHidden()
            }
        }
    }

    val nestedScroll = remember(isScrollAtTop) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (!isScrollAtTop) return Offset.Zero
                val delta = available.y
                // Dragging UP while the sheet is pulled down: pull it back before the list scrolls.
                if (delta < 0 && sheetOffset > 0f && source == NestedScrollSource.UserInput) {
                    animJob?.cancel()
                    val target = (sheetOffset + delta).coerceIn(0f, sheetHeight)
                    val consumed = target - sheetOffset
                    sheetOffset = target
                    return Offset(0f, consumed)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (!isScrollAtTop) return Offset.Zero
                val delta = available.y
                // List is at the top and the user keeps dragging DOWN: move the sheet (toward dismiss).
                if (delta > 0 && source == NestedScrollSource.UserInput) {
                    animJob?.cancel()
                    val target = (sheetOffset + delta).coerceIn(0f, sheetHeight)
                    val taken = target - sheetOffset
                    sheetOffset = target
                    return Offset(0f, taken)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (!isScrollAtTop || sheetOffset <= 0f) return Velocity.Zero
                settle(available.y)
                return available // consume so the list doesn't fling at the same time
            }
        }
    }

    // Lets the user drag via the handle / non-scrollable header without touching the list.
    val dragState = rememberDraggableState { delta ->
        animJob?.cancel()
        sheetOffset = (sheetOffset + delta).coerceIn(0f, sheetHeight)
    }

    Popup(
        properties = PopupProperties(focusable = true),
        onDismissRequest = onDismissRequest, // back button / outside tap
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            val progress =
                if (sheetHeight == 0f) 0f else (1f - sheetOffset / sheetHeight).coerceIn(0f, 1f)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(scrimColor.copy(alpha = scrimColor.alpha * progress))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) { onDismissRequest() }
            )

            Column(
                modifier = modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = maxWidth)
                    .fillMaxWidth()
                    .graphicsLayer {
                        translationY = sheetOffset
                        alpha = if (!hasAppeared || sheetHeight == 0f) 0f else 1f
                    }
                    .onSizeChanged { sheetHeight = it.height.toFloat() }
                    .clip(shape)
                    .background(containerColor)
                    .nestedScroll(nestedScroll),
            ) {
                if (dragHandle != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .draggable(
                                state = dragState,
                                orientation = Orientation.Vertical,
                                onDragStopped = { velocity -> settle(velocity) },
                            ),
                        contentAlignment = Alignment.Center,
                    ) { dragHandle() }
                }
                CompositionLocalProvider(LocalBottomSheetScrollController provides { isScrollAtTop = it }) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun CJSheetGrabber() {
    Box(
        modifier = Modifier
            .padding(vertical = 8.dp)
            .size(width = 32.dp, height = 4.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(Color.White.copy(alpha = 0.4f))
    )
}