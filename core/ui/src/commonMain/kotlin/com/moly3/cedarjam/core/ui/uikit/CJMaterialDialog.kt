package com.moly3.cedarjam.core.ui.uikit

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.moly3.cedarjam.core.ui.compositions.LocalSystemDensity
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Centered Material-style dialog used for the generic dialogs.
 *
 * Fixes over the old bottom sheet:
 *  - Density: Compose's [Dialog] resets [LocalDensity] to the platform window density, so the app's
 *    custom density was lost. We capture and re-provide it (and [LocalSystemDensity]) so dialog
 *    content scales like the rest of the app.
 *  - Keyboard: [imePadding] keeps the card above the soft keyboard.
 *  - Dismiss: tapping the dimmed background closes it (the dialog content fills the window, so the
 *    platform's own outside-tap never fires — we provide a transparent scrim that does).
 *  - Swipe: the card can be dragged up/down to dismiss; the drag is nested-scroll aware so scrollable
 *    dialog content still scrolls and only over-drag at its edges moves the card.
 */
@Composable
fun CJMaterialDialog(
    visible: Boolean,
    onDismissRequest: () -> Unit,
    onHidden: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = Color.White,
    shape: Shape = RoundedCornerShape(16.dp),
    maxWidth: Dp = 400.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val density = LocalDensity.current
    val systemDensity = LocalSystemDensity.current
    val scope = rememberCoroutineScope()

    val transition = remember { Animatable(0f) }
    LaunchedEffect(visible) {
        if (visible) {
            transition.animateTo(1f, animationSpec = tween(180))
        } else {
            transition.animateTo(0f, animationSpec = tween(160))
            onHidden()
        }
    }

    // Live drag translation of the card (0 = centered). Set directly during a gesture, animated back.
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val dismissThresholdPx = with(density) { 110.dp.toPx() }

    suspend fun settle(velocity: Float) {
        if (abs(dragOffset) > dismissThresholdPx || abs(velocity) > 1400f) {
            onDismissRequest()
        } else {
            animate(dragOffset, 0f, animationSpec = tween(200)) { v, _ -> dragOffset = v }
        }
    }

    // Lets scrollable content scroll normally; only edge over-scroll drags the card.
    val nestedScroll = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (source != NestedScrollSource.UserInput || dragOffset == 0f) return Offset.Zero
                // Card is displaced: pull it back toward center before the content scrolls.
                val target = if (dragOffset > 0f) (dragOffset + available.y).coerceAtLeast(0f)
                else (dragOffset + available.y).coerceAtMost(0f)
                val consumed = target - dragOffset
                dragOffset = target
                return Offset(0f, consumed)
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                if (source != NestedScrollSource.UserInput || available.y == 0f) return Offset.Zero
                dragOffset += available.y
                return Offset(0f, available.y)
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (dragOffset == 0f) return Velocity.Zero
                settle(available.y)
                return available
            }
        }
    }

    val dragState = rememberDraggableState { delta -> dragOffset += delta }

    Dialog(
        onDismissRequest = onDismissRequest,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        CompositionLocalProvider(
            LocalDensity provides density,
            LocalSystemDensity provides systemDensity,
        ) {
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .imePadding(),
                contentAlignment = Alignment.Center,
            ) {
                // Transparent scrim that captures background taps (the platform dim shows behind it).
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { onDismissRequest() }
                )

                val maxDialogHeight = maxHeight * 0.94f
                Column(
                    modifier = modifier
                        .padding(24.dp)
                        .widthIn(max = maxWidth)
                        .fillMaxWidth()
                        .heightIn(max = maxDialogHeight)
                        .graphicsLayer {
                            val a = transition.value
                            alpha = a
                            val s = 0.92f + 0.08f * a
                            scaleX = s
                            scaleY = s
                            translationY = dragOffset
                        }
                        .nestedScroll(nestedScroll)
                        .draggable(
                            state = dragState,
                            orientation = Orientation.Vertical,
                            onDragStopped = { velocity -> scope.launch { settle(velocity) } },
                        )
                        .clip(shape)
                        .background(containerColor)
                        // Consume taps on the card so they don't fall through to the scrim.
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { },
                    content = content,
                )
            }
        }
    }
}
