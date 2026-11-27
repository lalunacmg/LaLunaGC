package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.LunaFlameYellow
import com.example.ui.theme.LunaGold
import com.example.ui.theme.LunaGoldLight
import com.example.ui.theme.LunaOrangeDeep
import com.example.ui.theme.LunaOrangeLight

@Composable
fun LaLunaMoonFlameEmblem(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    val infiniteTransition = rememberInfiniteTransition(label = "flame_flicker")
    val flameScaleY by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "flameScaleY"
    )
    val flameScaleX by infiniteTransition.animateFloat(
        initialValue = 1.03f,
        targetValue = 0.97f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "flameScaleX"
    )
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.22f,
        targetValue = 0.42f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowAlpha"
    )

    val cd = stringResource(R.string.cd_brand_logo)

    Canvas(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = cd }
    ) {
        val sx = this.size.width / 76f
        val sy = this.size.height / 76f

        // Subtle warm golden aura behind emblem
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(LunaGold.copy(alpha = glowAlpha), Color.Transparent),
                center = Offset(38f * sx, 38f * sy),
                radius = 36f * sx
            ),
            radius = 36f * sx,
            center = Offset(38f * sx, 38f * sy)
        )

        // Crescent moon outer outline
        val moonPath = Path().apply {
            moveTo(38f * sx, 11f * sy)
            cubicTo(21f * sx, 11f * sy, 9f * sx, 24f * sy, 9f * sx, 40f * sy)
            cubicTo(9f * sx, 56f * sy, 22f * sx, 68f * sy, 38f * sx, 68f * sy)
            cubicTo(52f * sx, 68f * sy, 63f * sx, 59f * sy, 66f * sx, 46f * sy)
            cubicTo(60f * sx, 54f * sy, 51f * sx, 58f * sy, 41f * sx, 58f * sy)
            cubicTo(28f * sx, 58f * sy, 19f * sx, 48f * sy, 19f * sx, 36f * sy)
            cubicTo(19f * sx, 25f * sy, 27f * sx, 16f * sy, 38f * sx, 11f * sy)
            close()
        }
        drawPath(
            path = moonPath,
            brush = Brush.linearGradient(
                colors = listOf(LunaGoldLight, LunaGold, Color(0xFFD97706), LunaGoldLight),
                start = Offset(10f * sx, 8f * sy),
                end = Offset(62f * sx, 68f * sy)
            ),
            style = Stroke(
                width = 2.8f * sx,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )

        // Inner moon sheen highlight
        val sheenPath = Path().apply {
            moveTo(31f * sx, 18f * sy)
            cubicTo(19f * sx, 22f * sy, 13f * sx, 33f * sy, 15f * sx, 45f * sy)
            cubicTo(17f * sx, 55f * sy, 26f * sx, 62f * sy, 37f * sx, 63f * sy)
        }
        drawPath(
            path = sheenPath,
            color = Color(0xFFFEF3C7).copy(alpha = 0.85f),
            style = Stroke(width = 1.3f * sx, cap = StrokeCap.Round)
        )

        // Flickering Ember Flame
        withTransform({
            scale(
                scaleX = flameScaleX,
                scaleY = flameScaleY,
                pivot = Offset(44f * sx, 48f * sy)
            )
        }) {
            val outerFlame = Path().apply {
                moveTo(44f * sx, 10f * sy)
                cubicTo(46f * sx, 18f * sy, 52f * sx, 21f * sy, 51f * sx, 29f * sy)
                cubicTo(54f * sx, 27f * sy, 55f * sx, 24f * sy, 55f * sx, 24f * sy)
                cubicTo(58f * sx, 30f * sy, 59f * sx, 37f * sy, 56f * sx, 43f * sy)
                cubicTo(53f * sx, 49f * sy, 46f * sx, 52f * sy, 40f * sx, 50f * sy)
                cubicTo(33f * sx, 48f * sy, 29f * sx, 41f * sy, 31f * sx, 33f * sy)
                cubicTo(32f * sx, 29f * sy, 34f * sx, 26f * sy, 35f * sx, 24f * sy)
                cubicTo(35f * sx, 28f * sy, 37f * sx, 30f * sy, 38f * sx, 30f * sy)
                cubicTo(37f * sx, 22f * sy, 41f * sx, 16f * sy, 44f * sx, 10f * sy)
                close()
            }
            drawPath(
                path = outerFlame,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFFBBF24), LunaOrangeLight, LunaOrangeDeep),
                    startY = 10f * sy,
                    endY = 50f * sy
                )
            )

            val innerFlame = Path().apply {
                moveTo(44f * sx, 22f * sy)
                cubicTo(45f * sx, 27f * sy, 49f * sx, 31f * sy, 48f * sx, 37f * sy)
                cubicTo(47f * sx, 41f * sy, 44f * sx, 43f * sy, 41f * sx, 42f * sy)
                cubicTo(38f * sx, 41f * sy, 37f * sx, 37f * sy, 39f * sx, 33f * sy)
                cubicTo(40f * sx, 35f * sy, 41f * sx, 35f * sy, 41f * sx, 35f * sy)
                cubicTo(41f * sx, 30f * sy, 42f * sx, 26f * sy, 44f * sx, 22f * sy)
                close()
            }
            drawPath(
                path = innerFlame,
                color = LunaFlameYellow.copy(alpha = 0.8f)
            )
        }
    }
}

@Composable
fun LaLunaHorizontalLogo(
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    Image(
        painter = painterResource(id = R.drawable.laluna_logo_horizontal),
        contentDescription = stringResource(R.string.cd_brand_logo),
        contentScale = ContentScale.Fit,
        modifier = modifier.height(if (compact) 38.dp else 42.dp)
    )
}
