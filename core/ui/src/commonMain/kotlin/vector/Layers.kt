package vector

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

val Layers: ImageVector
    get() {
        if (_Layers != null) {
            return _Layers!!
        }
        _Layers = ImageVector.Builder(
            name = "Layers",
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply {
            path(
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                // top diamond
                moveTo(12f, 3f)
                lineTo(20.5f, 8f)
                lineTo(12f, 13f)
                lineTo(3.5f, 8f)
                close()
                // bottom fold
                moveTo(3.5f, 13f)
                lineTo(12f, 18f)
                lineTo(20.5f, 13f)
            }
        }.build()

        return _Layers!!
    }

@Suppress("ObjectPropertyName")
private var _Layers: ImageVector? = null
