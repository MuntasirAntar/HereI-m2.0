package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BrandBlue
import com.example.ui.theme.BrandBlueBright
import com.example.ui.theme.BrandBlueDeep
import com.example.ui.theme.BrandGreen
import com.example.ui.theme.PlusJakartaSans

@Composable
fun BrandWordmark(
    light: Boolean = false,
    fontSize: TextUnit = 24.sp,
    modifier: Modifier = Modifier
) {
    val hereColor = if (light) Color.White else MaterialTheme.colorScheme.onBackground
    val iamColor = if (light) Color.White else MaterialTheme.colorScheme.primary
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Here",
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.ExtraBold,
            fontSize = fontSize,
            letterSpacing = (-0.8).sp,
            color = hereColor
        )
        Text(
            text = "I'am",
            fontFamily = PlusJakartaSans,
            fontWeight = FontWeight.ExtraBold,
            fontSize = fontSize,
            letterSpacing = (-0.8).sp,
            color = iamColor
        )
    }
}

@Composable
fun BrandPinLogo(
    size: Dp = 76.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val sx = this.size.width / 96f
        val sy = this.size.height / 104f

        // Halo rings at pin tip
        drawOval(
            color = BrandBlue.copy(alpha = 0.22f),
            topLeft = Offset(17f * sx, 79.5f * sy),
            size = Size(62f * sx, 17f * sy),
            style = Stroke(width = 2.5f * sx)
        )
        drawOval(
            color = BrandBlue.copy(alpha = 0.14f),
            topLeft = Offset(29f * sx, 83f * sy),
            size = Size(38f * sx, 10f * sy)
        )

        // Pin silhouette
        val pinPath = Path().apply {
            moveTo(48f * sx, 6f * sy)
            cubicTo(28.118f * sx, 6f * sy, 12f * sx, 22.118f * sy, 12f * sx, 42f * sy)
            cubicTo(12f * sx, 66.5f * sy, 43.2f * sx, 86.8f * sy, 46.4f * sx, 88.8f * sy)
            cubicTo(47.4f * sx, 89.4f * sy, 48.6f * sx, 89.4f * sy, 49.6f * sx, 88.8f * sy)
            cubicTo(52.8f * sx, 86.8f * sy, 84f * sx, 66.5f * sy, 84f * sx, 42f * sy)
            cubicTo(84f * sx, 22.118f * sy, 67.882f * sx, 6f * sy, 48f * sx, 6f * sy)
            close()
        }
        drawPath(
            path = pinPath,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF1E8EFF), Color(0xFF085EE6)),
                start = Offset(20f * sx, 6f * sy),
                end = Offset(76f * sx, 86f * sy)
            )
        )

        // Inner white circle
        drawCircle(
            color = Color.White,
            radius = 22f * sx,
            center = Offset(48f * sx, 40f * sy)
        )

        // Left person
        drawCircle(
            color = BrandBlue.copy(alpha = 0.9f),
            radius = 3.2f * sx,
            center = Offset(37.2f * sx, 36.8f * sy)
        )
        drawOval(
            color = BrandBlue.copy(alpha = 0.9f),
            topLeft = Offset(32f * sx, 43.2f * sy),
            size = Size(10.4f * sx, 9f * sy)
        )

        // Right person
        drawCircle(
            color = BrandBlue.copy(alpha = 0.9f),
            radius = 3.2f * sx,
            center = Offset(58.8f * sx, 36.8f * sy)
        )
        drawOval(
            color = BrandBlue.copy(alpha = 0.9f),
            topLeft = Offset(53.6f * sx, 43.2f * sy),
            size = Size(10.4f * sx, 9f * sy)
        )

        // Center person
        drawCircle(
            color = BrandBlue,
            radius = 4.3f * sx,
            center = Offset(48f * sx, 34.5f * sy)
        )
        drawOval(
            color = BrandBlue,
            topLeft = Offset(40.8f * sx, 41.5f * sy),
            size = Size(14.4f * sx, 11f * sy)
        )
        // Clip bottom flat of people inside white circle
        drawRect(
            color = Color.White,
            topLeft = Offset(31f * sx, 50f * sy),
            size = Size(34f * sx, 6f * sy)
        )
    }
}

@Composable
fun WelcomeMapIllustration(
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(176.dp)
    ) {
        val sx = size.width / 360f
        val sy = size.height / 210f

        // Soft skyline backdrop
        val skylineColor = Color(0xFFBDDAFF).copy(alpha = 0.45f)
        val buildings = listOf(
            listOf(26f, 74f, 18f, 62f),
            listOf(48f, 54f, 22f, 82f),
            listOf(74f, 68f, 16f, 68f),
            listOf(96f, 42f, 24f, 94f),
            listOf(128f, 64f, 20f, 72f),
            listOf(212f, 58f, 22f, 78f),
            listOf(240f, 38f, 26f, 98f),
            listOf(272f, 62f, 18f, 74f),
            listOf(296f, 48f, 22f, 88f),
            listOf(322f, 72f, 16f, 64f)
        )
        buildings.forEach { (x, y, w, h) ->
            drawRoundRect(
                color = skylineColor,
                topLeft = Offset(x * sx, y * sy),
                size = Size(w * sx, h * sy),
                cornerRadius = CornerRadius(2f * sx, 2f * sy)
            )
        }

        // Folded 3D paper map panels
        val panel1 = Path().apply {
            moveTo(32f * sx, 126f * sy); lineTo(106f * sx, 104f * sy)
            lineTo(106f * sx, 178f * sy); lineTo(32f * sx, 196f * sy); close()
        }
        val panel2 = Path().apply {
            moveTo(106f * sx, 104f * sy); lineTo(180f * sx, 122f * sy)
            lineTo(180f * sx, 196f * sy); lineTo(106f * sx, 178f * sy); close()
        }
        val panel3 = Path().apply {
            moveTo(180f * sx, 122f * sy); lineTo(254f * sx, 104f * sy)
            lineTo(254f * sx, 178f * sy); lineTo(180f * sx, 196f * sy); close()
        }
        val panel4 = Path().apply {
            moveTo(254f * sx, 104f * sy); lineTo(328f * sx, 126f * sy)
            lineTo(328f * sx, 196f * sy); lineTo(254f * sx, 178f * sy); close()
        }
        drawPath(panel1, Color(0xFFEDF4FF))
        drawPath(panel2, Color(0xFFDCEBFF))
        drawPath(panel3, Color(0xFFF4F8FF))
        drawPath(panel4, Color(0xFFE1EEFF))

        // Parks
        val park1 = Path().apply {
            moveTo(116f * sx, 120f * sy); lineTo(156f * sx, 128f * sy)
            lineTo(152f * sx, 146f * sy); lineTo(112f * sx, 138f * sy); close()
        }
        val park2 = Path().apply {
            moveTo(200f * sx, 124f * sy); lineTo(238f * sx, 116f * sy)
            lineTo(244f * sx, 136f * sy); lineTo(204f * sx, 144f * sy); close()
        }
        drawPath(park1, Color(0xFFC7E8D8).copy(alpha = 0.8f))
        drawPath(park2, Color(0xFFC7E8D8).copy(alpha = 0.75f))

        // Road grid
        val mainRoad = Path().apply {
            moveTo(44f * sx, 156f * sy); lineTo(106f * sx, 138f * sy)
            lineTo(180f * sx, 156f * sy); lineTo(254f * sx, 138f * sy)
            lineTo(314f * sx, 156f * sy)
        }
        drawPath(mainRoad, Color.White, style = Stroke(width = 5.5f * sx, cap = StrokeCap.Round))
        listOf(
            Offset(74f, 118f) to Offset(74f, 182f),
            Offset(142f, 114f) to Offset(142f, 184f),
            Offset(218f, 114f) to Offset(218f, 184f),
            Offset(286f, 118f) to Offset(286f, 182f)
        ).forEach { (start, end) ->
            drawLine(
                color = Color.White,
                start = Offset(start.x * sx, start.y * sy),
                end = Offset(end.x * sx, end.y * sy),
                strokeWidth = 4f * sx,
                cap = StrokeCap.Round
            )
        }

        // Dashed connection curve
        val dashedRoute = Path().apply {
            moveTo(84f * sx, 134f * sy)
            cubicTo(118f * sx, 170f * sy, 146f * sx, 164f * sy, 180f * sx, 132f * sy)
            cubicTo(212f * sx, 104f * sy, 244f * sx, 166f * sy, 278f * sx, 142f * sy)
        }
        drawPath(
            path = dashedRoute,
            color = BrandBlue,
            style = Stroke(
                width = 2.5f * sx,
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f * sx, 8f * sx), 0f)
            )
        )

        // Central blue pin
        drawOval(
            color = BrandBlue.copy(alpha = 0.22f),
            topLeft = Offset(166f * sx, 129.5f * sy),
            size = Size(28f * sx, 9f * sy)
        )
        val centerPin = Path().apply {
            moveTo(180f * sx, 56f * sy)
            cubicTo(163.43f * sx, 56f * sy, 150f * sx, 69.43f * sy, 150f * sx, 86f * sy)
            cubicTo(150f * sx, 106.4f * sy, 176f * sx, 128.6f * sy, 178.6f * sx, 130.6f * sy)
            cubicTo(179.4f * sx, 131.2f * sy, 180.6f * sx, 131.2f * sy, 181.4f * sx, 130.6f * sy)
            cubicTo(184f * sx, 128.6f * sy, 210f * sx, 106.4f * sy, 210f * sx, 86f * sy)
            cubicTo(210f * sx, 69.43f * sy, 196.57f * sx, 56f * sx, 180f * sx, 56f * sy)
            close()
        }
        drawPath(centerPin, BrandBlue)
        drawCircle(Color.White, radius = 11f * sx, center = Offset(180f * sx, 85f * sy))

        // Contact node badges
        fun drawNodeBadge(cx: Float, cy: Float, r: Float, accent: Color, dotOffset: Offset, dotR: Float) {
            val center = Offset(cx * sx, cy * sy)
            drawCircle(Color.White, radius = r * sx, center = center)
            drawCircle(BrandBlue, radius = r * sx, center = center, style = Stroke(width = 2.5f * sx))
            drawCircle(accent.copy(alpha = 0.85f), radius = (r * 0.28f) * sx, center = Offset(cx * sx, (cy - r * 0.24f) * sy))
            drawArc(
                color = accent.copy(alpha = 0.25f),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset((cx - r * 0.5f) * sx, (cy + r * 0.05f) * sy),
                size = Size(r * sx, (r * 0.65f) * sy)
            )
            val dotCenter = Offset(dotOffset.x * sx, dotOffset.y * sy)
            drawCircle(BrandGreen, radius = dotR * sx, center = dotCenter)
            drawCircle(Color.White, radius = dotR * sx, center = dotCenter, style = Stroke(width = 2f * sx))
        }

        drawNodeBadge(84f, 120f, 21f, BrandBlue, Offset(99f, 133f), 5f)
        drawNodeBadge(226f, 144f, 20f, BrandBlueDeep, Offset(240f, 156f), 4.5f)
        drawNodeBadge(284f, 128f, 19f, BrandBlueBright, Offset(297f, 140f), 4.5f)
    }
}

@Composable
fun SkylineSilhouette(
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(84.dp)
    ) {
        val sx = size.width / 400f
        val sy = size.height / 110f

        val backPath = Path().apply {
            moveTo(0f, 110f * sy); lineTo(0f, 76f * sy); lineTo(22f * sx, 76f * sy)
            lineTo(22f * sx, 52f * sy); lineTo(44f * sx, 52f * sy); lineTo(44f * sx, 70f * sy)
            lineTo(62f * sx, 70f * sy); lineTo(62f * sx, 44f * sy); lineTo(88f * sx, 44f * sy)
            lineTo(88f * sx, 66f * sy); lineTo(108f * sx, 66f * sy); lineTo(108f * sx, 36f * sy)
            lineTo(134f * sx, 36f * sy); lineTo(134f * sx, 62f * sy); lineTo(152f * sx, 62f * sy)
            lineTo(152f * sx, 76f * sy); lineTo(170f * sx, 76f * sy); lineTo(200f * sx, 18f * sy)
            lineTo(230f * sx, 76f * sy); lineTo(248f * sx, 76f * sy); lineTo(248f * sx, 48f * sy)
            lineTo(274f * sx, 48f * sy); lineTo(274f * sx, 68f * sy); lineTo(296f * sx, 68f * sy)
            lineTo(296f * sx, 40f * sy); lineTo(322f * sx, 40f * sy); lineTo(322f * sx, 62f * sy)
            lineTo(346f * sx, 62f * sy); lineTo(346f * sx, 50f * sy); lineTo(372f * sx, 50f * sy)
            lineTo(372f * sx, 74f * sy); lineTo(400f * sx, 74f * sy); lineTo(400f * sx, 110f * sy)
            close()
        }
        drawPath(backPath, Color(0xFF7DB8FF).copy(alpha = 0.28f))

        val frontPath = Path().apply {
            moveTo(0f, 110f * sy); lineTo(0f, 88f * sy); lineTo(34f * sx, 88f * sy)
            lineTo(34f * sx, 68f * sy); lineTo(56f * sx, 68f * sy); lineTo(56f * sx, 84f * sy)
            lineTo(84f * sx, 84f * sy); lineTo(84f * sx, 60f * sy); lineTo(108f * sx, 60f * sy)
            lineTo(108f * sx, 82f * sy); lineTo(142f * sx, 82f * sy); lineTo(142f * sx, 72f * sy)
            lineTo(178f * sx, 72f * sy); lineTo(200f * sx, 32f * sy); lineTo(222f * sx, 72f * sy)
            lineTo(258f * sx, 72f * sy); lineTo(258f * sx, 66f * sy); lineTo(286f * sx, 66f * sy)
            lineTo(286f * sx, 84f * sy); lineTo(316f * sx, 84f * sy); lineTo(316f * sx, 58f * sy)
            lineTo(342f * sx, 58f * sy); lineTo(342f * sx, 82f * sy); lineTo(374f * sx, 82f * sy)
            lineTo(374f * sx, 68f * sy); lineTo(400f * sx, 68f * sy); lineTo(400f * sx, 110f * sy)
            close()
        }
        drawPath(frontPath, Color(0xFF1676F3).copy(alpha = 0.42f))
    }
}

@Composable
fun GoogleMark(size: Dp = 20.dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val stroke = w * 0.19f
        val inset = stroke / 2f
        val arcSize = Size(w - stroke, h - stroke)
        val topLeft = Offset(inset, inset)

        drawArc(
            color = Color(0xFFEA4335),
            startAngle = -150f,
            sweepAngle = 110f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = 140f,
            sweepAngle = 70f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 45f,
            sweepAngle = 95f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        drawArc(
            color = Color(0xFF4285F4),
            startAngle = -10f,
            sweepAngle = 55f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = stroke, cap = StrokeCap.Butt)
        )
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(w * 0.50f, h * 0.50f),
            end = Offset(w * 0.94f, h * 0.50f),
            strokeWidth = stroke,
            cap = StrokeCap.Butt
        )
    }
}
