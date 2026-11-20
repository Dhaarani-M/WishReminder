package com.wishreminder.app.ui

import android.app.TimePickerDialog
import android.content.Context
import android.text.format.DateFormat
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.wishreminder.app.data.Occasion
import java.io.File
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun Avatar(o: Occasion, size: Dp, modifier: Modifier = Modifier) {
    AvatarImage(o.avatarPath, o.initials, size, modifier)
}

@Composable
fun AvatarImage(path: String?, initials: String, size: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(size)
            .border(if (size > 80.dp) 2.5.dp else 1.5.dp, GoldBrush, CircleShape)
            .padding(if (size > 80.dp) 5.dp else 3.dp)
            .clip(CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        if (path != null) {
            AsyncImage(
                model = File(path),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(GoldBrush),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    initials,
                    fontFamily = FontFamily.Serif,
                    fontSize = (size.value * 0.34f).sp,
                    color = Ink,
                )
            }
        }
    }
}

@Composable
fun SectionHeader(title: String, trailing: String? = null, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.background)
            .padding(start = 24.dp, end = 24.dp, top = 18.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            letterSpacing = 3.sp,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.width(12.dp))
        HorizontalDivider(
            Modifier.weight(1f),
            thickness = 0.5.dp,
            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
        )
        if (trailing != null) {
            Spacer(Modifier.width(12.dp))
            Text(
                trailing,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun FieldLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text.uppercase(),
        style = MaterialTheme.typography.labelMedium,
        letterSpacing = 2.5.sp,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(top = 12.dp),
    )
}

private class Particle(
    val x: Float,
    val y: Float,
    val speed: Int,
    val wobble: Int,
    val size: Float,
    val color: Color,
    val phase: Float,
    val round: Boolean,
)

private val confettiColors = listOf(
    Color(0xFFF1DDB0), Color(0xFFC9A46A), Color(0xFFE3B5AE),
    Color(0xFFFFFFFF), Color(0xFFB98B8F), Color(0xFFEAD7C3),
)

/** Softly falling gold & rose confetti. Loops seamlessly. */
@Composable
fun Confetti(modifier: Modifier = Modifier, count: Int = 60) {
    val particles = remember {
        List(count) {
            Particle(
                x = Random.nextFloat(),
                y = Random.nextFloat(),
                speed = 1 + Random.nextInt(2),
                wobble = 1 + Random.nextInt(3),
                size = 3f + Random.nextFloat() * 5f,
                color = confettiColors.random().copy(alpha = 0.55f + Random.nextFloat() * 0.45f),
                phase = Random.nextFloat() * 2f * PI.toFloat(),
                round = Random.nextBoolean(),
            )
        }
    }
    val transition = rememberInfiniteTransition(label = "confetti")
    val t by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing)),
        label = "t",
    )
    Canvas(modifier) {
        val twoPi = 2f * PI.toFloat()
        particles.forEach { p ->
            val y = ((p.y + t * p.speed) % 1f) * size.height
            val x = p.x * size.width + sin(t * twoPi * p.wobble + p.phase) * 14.dp.toPx()
            val s = p.size.dp.toPx()
            if (p.round) {
                drawCircle(p.color, radius = s / 2f, center = Offset(x, y))
            } else {
                rotate(degrees = (t * 360f * p.wobble + p.phase * 57f) % 360f, pivot = Offset(x, y)) {
                    drawRect(p.color, topLeft = Offset(x - s / 2f, y - s / 4f), size = Size(s, s / 2f))
                }
            }
        }
    }
}

fun pickTime(context: Context, minutes: Int, onPicked: (Int) -> Unit) {
    TimePickerDialog(
        context,
        { _, h, m -> onPicked(h * 60 + m) },
        minutes / 60,
        minutes % 60,
        DateFormat.is24HourFormat(context),
    ).show()
}
