package es.cristcd.taskcompanion.ui.icons

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

@Suppress("CheckReturnValue")
public val format_italic: ImageVector
  get() {
    if (_format_italic != null) {
      return _format_italic!!
    }
    _format_italic =
      ImageVector.Builder(
          name = "format_italic",
          defaultWidth = 24.dp,
          defaultHeight = 24.dp,
          viewportWidth = 24f,
          viewportHeight = 24f,
        )
        .apply {
          path(
            fill = SolidColor(Color.Black),
            fillAlpha = 1f,
            stroke = null,
            strokeAlpha = 1f,
            strokeLineWidth = 1f,
            strokeLineCap = StrokeCap.Butt,
            strokeLineJoin = StrokeJoin.Bevel,
            strokeLineMiter = 1f,
            pathFillType = PathFillType.NonZero,
          ) {
            moveTo(5f, 19f)
            verticalLineTo(16.5f)
            horizontalLineTo(9f)
            lineToRelative(3f, -9f)
            horizontalLineTo(8f)
            verticalLineTo(5f)
            horizontalLineTo(18f)
            verticalLineTo(7.5f)
            horizontalLineTo(14.5f)
            lineToRelative(-3f, 9f)
            horizontalLineTo(15f)
            verticalLineTo(19f)
            horizontalLineTo(5f)
            close()
          }
        }
        .build()
    return _format_italic!!
  }

private var _format_italic: ImageVector? = null
