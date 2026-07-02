package com.moly3.cedarjam.features.feature_canvas.ui.internal

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Vector icons used by the canvas tool picker. They are tinted at the call
 * site, so the source color is irrelevant.
 */

/** Classic arrow pointer — the "Select / move" tool. */
val CursorIcon: ImageVector
    get() {
        _cursor?.let { return it }
        return ImageVector.Builder(
            name = "CanvasCursor",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(4.5f, 2.5f)
                lineTo(4.5f, 18.3f)
                lineTo(8.6f, 14.6f)
                lineTo(11.1f, 20.6f)
                lineTo(13.5f, 19.6f)
                lineTo(11.0f, 13.7f)
                lineTo(16.5f, 13.7f)
                close()
            }
        }.build().also { _cursor = it }
    }

/** Pencil — the freehand "Draw" tool. */
val PenIcon: ImageVector
    get() {
        _pen?.let { return it }
        return ImageVector.Builder(
            name = "CanvasPen",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(fill = SolidColor(Color.White)) {
                moveTo(3f, 17.25f)
                verticalLineTo(21f)
                horizontalLineToRelative(3.75f)
                lineTo(17.81f, 9.94f)
                lineTo(14.06f, 6.19f)
                lineTo(3f, 17.25f)
                close()
                moveTo(20.71f, 7.04f)
                curveToRelative(0.39f, -0.39f, 0.39f, -1.02f, 0f, -1.41f)
                lineToRelative(-2.34f, -2.34f)
                curveToRelative(-0.39f, -0.39f, -1.02f, -0.39f, -1.41f, 0f)
                lineToRelative(-1.83f, 1.83f)
                lineToRelative(3.75f, 3.75f)
                lineToRelative(1.83f, -1.83f)
                close()
            }
        }.build().also { _pen = it }
    }

@Suppress("ObjectPropertyName")
private var _cursor: ImageVector? = null

@Suppress("ObjectPropertyName")
private var _pen: ImageVector? = null
