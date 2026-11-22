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
public val format_underlined: ImageVector
  get() {
    if (_format_underlined != null) {
      return _format_underlined!!
    }
    _format_underlined =
      ImageVector.Builder(
          name = "format_underlined",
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
            moveTo(5f, 21f)
            verticalLineTo(19f)
            horizontalLineTo(19f)
            verticalLineToRelative(2f)
            horizontalLineTo(5f)
            close()
            moveTo(8.08f, 15.43f)
            quadTo(6.68f, 13.85f, 6.68f, 11.25f)
            verticalLineTo(3f)
            horizontalLineTo(9.25f)
            verticalLineToRelative(8.4f)
            quadToRelative(0f, 1.4f, 0.7f, 2.28f)
            reflectiveQuadTo(12f, 14.55f)
            reflectiveQuadToRelative(2.05f, -0.88f)
            reflectiveQuadToRelative(0.7f, -2.28f)
            verticalLineTo(3f)
            horizontalLineToRelative(2.57f)
            verticalLineToRelative(8.25f)
            quadToRelative(0f, 2.6f, -1.4f, 4.17f)
            reflectiveQuadTo(12f, 17f)
            reflectiveQuadTo(8.08f, 15.43f)
            close()
          }
        }
        .build()
    return _format_underlined!!
  }

private var _format_underlined: ImageVector? = null
