package com.onmyoji.cloner.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.onmyoji.cloner.R
import com.onmyoji.cloner.ui.theme.BrushFont
import com.onmyoji.cloner.ui.theme.Ink
import com.onmyoji.cloner.ui.theme.goldBorder
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

enum class RitualKind { Loading, Add, Clone, Clear, Delete }

data class Ritual(val kind: RitualKind, val done: Boolean = false)

private fun RitualKind.accent(): Color = when (this) {
    RitualKind.Loading -> Ink.Gold
    RitualKind.Add -> Ink.Gold
    RitualKind.Clone -> Ink.Spirit
    RitualKind.Clear -> Ink.Sakura
    RitualKind.Delete -> Ink.Vermilion
}

private fun RitualKind.glyph(): String = when (this) {
    RitualKind.Loading -> "符"
    RitualKind.Add -> "召"
    RitualKind.Clone -> "分"
    RitualKind.Clear -> "浄"
    RitualKind.Delete -> "滅"
}

private fun RitualKind.titleRes(): Int = when (this) {
    RitualKind.Loading -> R.string.ritual_loading_title
    RitualKind.Add -> R.string.ritual_add_title
    RitualKind.Clone -> R.string.ritual_clone_title
    RitualKind.Clear -> R.string.ritual_clear_title
    RitualKind.Delete -> R.string.ritual_delete_title
}

private fun RitualKind.stepsRes(): Int = when (this) {
    RitualKind.Loading -> R.array.ritual_loading_steps
    RitualKind.Add -> R.array.ritual_add_steps
    RitualKind.Clone -> R.array.ritual_clone_steps
    RitualKind.Clear -> R.array.ritual_clear_steps
    RitualKind.Delete -> R.array.ritual_delete_steps
}

private fun polar(c: Offset, r: Float, deg: Float): Offset {
    val a = deg * PI.toFloat() / 180f
    return Offset(c.x + r * cos(a), c.y + r * sin(a))
}

private data class Petal(
    val x0: Float, val y0: Float, val fall: Int, val sway: Int,
    val phase: Float, val size: Float, val spin: Int, val tone: Int
)

/** Falling cherry petals. All cycle counts are whole numbers so the loop has no jump. */
@Composable
fun SakuraRain(modifier: Modifier = Modifier, count: Int = 16) {
    val petals = remember(count) {
        val r = Random(7)
        List(count) {
            Petal(
                r.nextFloat(), r.nextFloat(), 1 + r.nextInt(3), 1 + r.nextInt(2),
                r.nextFloat() * 6.28f, 5f + r.nextFloat() * 6f, 1 + r.nextInt(3), r.nextInt(3)
            )
        }
    }
    val tones = listOf(Ink.Sakura, Color(0xFFFFB6D5), Color(0xFFFF5FA8))
    val t by rememberInfiniteTransition(label = "sakura").animateFloat(
        0f, 1f, infiniteRepeatable(tween(24000, easing = LinearEasing)), label = "t"
    )
    val dens = LocalDensity.current.density
    Canvas(modifier) {
        petals.forEach { p ->
            val yy = (p.y0 + t * p.fall) % 1f
            val y = yy * (size.height + 60f) - 30f
            val x = (p.x0 + 0.05f * sin(2f * PI.toFloat() * t * p.sway + p.phase)) * size.width
            val s = p.size * dens
            rotate(360f * t * p.spin + p.phase * 20f, Offset(x, y)) {
                drawOval(
                    tones[p.tone].copy(alpha = 0.55f),
                    topLeft = Offset(x - s * 0.5f, y - s * 0.8f),
                    size = androidx.compose.ui.geometry.Size(s, s * 1.6f)
                )
            }
        }
    }
}

private data class Wisp(val x0: Float, val y0: Float, val rise: Int, val size: Float, val phase: Float)

/** Blue spirit fire drifting upward. */
@Composable
fun SpiritFlames(modifier: Modifier = Modifier, tint: Color = Ink.Spirit) {
    val wisps = remember {
        val r = Random(11)
        List(6) { Wisp(r.nextFloat(), r.nextFloat(), 1 + r.nextInt(2), 14f + r.nextFloat() * 16f, r.nextFloat() * 6.28f) }
    }
    val t by rememberInfiniteTransition(label = "wisp").animateFloat(
        0f, 1f, infiniteRepeatable(tween(18000, easing = LinearEasing)), label = "t"
    )
    val dens = LocalDensity.current.density
    Canvas(modifier) {
        wisps.forEach { w ->
            val prog = (w.y0 + t * w.rise) % 1f
            val y = size.height * (1f - prog * 0.75f)
            val x = w.x0 * size.width + sin(2f * PI.toFloat() * t * 2f + w.phase) * 18f * dens
            val a = sin(PI.toFloat() * prog) * 0.6f
            val r = w.size * dens
            drawCircle(
                Brush.radialGradient(
                    listOf(tint.copy(a * 0.9f), tint.copy(a * 0.35f), Color.Transparent),
                    Offset(x, y), r * 2.2f
                ),
                r * 2.2f, Offset(x, y)
            )
            drawCircle(Color.White.copy(a * 0.8f), r * 0.28f, Offset(x, y))
        }
    }
}

/** Moon glow and a faint torii silhouette for the screen background. */
@Composable
fun MoonTorii(modifier: Modifier = Modifier) {
    val dens = LocalDensity.current.density
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val moonC = Offset(w * 0.78f, h * 0.17f)
        val moonR = min(w, h) * 0.17f
        drawCircle(
            Brush.radialGradient(
                listOf(Ink.Paper.copy(0.22f), Ink.Gold.copy(0.08f), Color.Transparent),
                moonC, moonR * 2.6f
            ),
            moonR * 2.6f, moonC
        )
        drawCircle(Ink.Paper.copy(0.16f), moonR, moonC)

        val tw = min(w * 0.5f, 360f * dens)
        val left = w - tw - w * 0.04f
        val base = h
        val top = h * 0.72f
        val pillarW = tw * 0.07f
        val col = Ink.Vermilion.copy(alpha = 0.2f)
        drawRect(col, Offset(left + tw * 0.16f, top), androidx.compose.ui.geometry.Size(pillarW, base - top))
        drawRect(col, Offset(left + tw * 0.84f - pillarW, top), androidx.compose.ui.geometry.Size(pillarW, base - top))
        val nuki = Path().apply {
            moveTo(left + tw * 0.1f, top + (base - top) * 0.22f)
            lineTo(left + tw * 0.9f, top + (base - top) * 0.22f)
            lineTo(left + tw * 0.9f, top + (base - top) * 0.3f)
            lineTo(left + tw * 0.1f, top + (base - top) * 0.3f)
            close()
        }
        drawPath(nuki, col)
        val kasagi = Path().apply {
            moveTo(left, top - (base - top) * 0.02f)
            quadraticTo(left + tw * 0.5f, top + (base - top) * 0.1f, left + tw, top - (base - top) * 0.02f)
            lineTo(left + tw * 0.96f, top + (base - top) * 0.1f)
            quadraticTo(left + tw * 0.5f, top + (base - top) * 0.2f, left + tw * 0.04f, top + (base - top) * 0.1f)
            close()
        }
        drawPath(kasagi, col)
    }
}

/** Rotating seal: outer rings, tick marks, a five point star and eight trigram marks. */
@Composable
fun MagicCircle(modifier: Modifier = Modifier, accent: Color, reveal: Float = 1f) {
    val inf = rememberInfiniteTransition(label = "circle")
    val a by inf.animateFloat(0f, 360f, infiniteRepeatable(tween(26000, easing = LinearEasing)), label = "a")
    val b by inf.animateFloat(360f, 0f, infiniteRepeatable(tween(16000, easing = LinearEasing)), label = "b")
    val pulse by inf.animateFloat(0.55f, 1f, infiniteRepeatable(tween(1600), RepeatMode.Reverse), label = "p")
    Canvas(modifier) {
        val c = center
        val r = size.minDimension / 2f
        val sw = size.minDimension / 150f
        val al = reveal.coerceIn(0f, 1f)
        scale(0.8f + 0.2f * al, c) {
            drawCircle(
                Brush.radialGradient(listOf(accent.copy(0.30f * pulse * al), Color.Transparent), c, r),
                r, c
            )
            drawCircle(accent.copy(al * 0.95f), r * 0.96f, c, style = Stroke(sw * 1.6f))
            drawCircle(accent.copy(al * 0.55f), r * 0.90f, c, style = Stroke(sw * 0.8f))

            rotate(a, c) {
                for (i in 0 until 48) {
                    val ang = i * 7.5f
                    val len = if (i % 4 == 0) r * 0.07f else r * 0.035f
                    drawLine(accent.copy(al * 0.8f), polar(c, r * 0.88f, ang), polar(c, r * 0.88f - len, ang), sw)
                }
            }
            rotate(b, c) {
                drawCircle(accent.copy(al * 0.6f), r * 0.76f, c, style = Stroke(sw * 0.8f))
                drawStar(accent.copy(al), c, r * 0.76f, sw * 1.3f)
            }
            drawCircle(accent.copy(al * 0.5f), r * 0.44f, c, style = Stroke(sw * 0.8f))
            rotate(-a * 0.6f, c) { trigrams(accent.copy(al * 0.9f), c, r, sw) }
        }
    }
}

private fun DrawScope.trigrams(color: Color, c: Offset, r: Float, sw: Float) {
    for (i in 0 until 8) {
        val ang = i * 45f
        for (k in 0 until 3) {
            val solid = (i shr k) and 1 == 1
            val rad = r * (0.50f + 0.045f * k)
            val mid = polar(c, rad, ang)
            val rr = Math.toRadians(ang.toDouble())
            val dir = Offset(-sin(rr).toFloat(), cos(rr).toFloat())
            val half = r * 0.085f
            val gap = r * 0.02f
            if (solid) {
                drawLine(color, mid - dir * half, mid + dir * half, sw, StrokeCap.Round)
            } else {
                drawLine(color, mid - dir * half, mid - dir * gap, sw, StrokeCap.Round)
                drawLine(color, mid + dir * gap, mid + dir * half, sw, StrokeCap.Round)
            }
        }
    }
}

/** Full screen rite shown for loading, add, clone, clear data and delete. */
@Composable
fun RitualOverlay(ritual: Ritual) {
    val kind = ritual.kind
    val accent = kind.accent()
    val progress = remember(kind) { Animatable(0f) }
    LaunchedEffect(kind) { progress.animateTo(0.88f, tween(1700, easing = FastOutSlowInEasing)) }
    LaunchedEffect(ritual.done) { if (ritual.done) progress.animateTo(1f, tween(320)) }

    val title = stringResource(kind.titleRes())
    val steps = stringArrayResource(kind.stepsRes())
    val idx = (progress.value * steps.size).toInt().coerceIn(0, steps.lastIndex)

    Box(
        Modifier
            .fillMaxSize()
            .background(Ink.Night.copy(alpha = 0.95f))
            .pointerInput(Unit) { detectTapGestures { } },
        contentAlignment = Alignment.Center
    ) {
        SpiritFlames(Modifier.fillMaxSize(), tint = accent)
        SakuraRain(Modifier.fillMaxSize(), count = 10)
        BoxWithConstraints(Modifier.fillMaxSize()) {
            val side = minOf(maxWidth * 0.86f, maxHeight * 0.48f, 360.dp)
            Column(
                Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(Modifier.size(side), contentAlignment = Alignment.Center) {
                    MagicCircle(Modifier.fillMaxSize(), accent, reveal = min(1f, progress.value * 3f))
                    Text(
                        kind.glyph(),
                        color = accent.copy(alpha = min(1f, progress.value * 4f)),
                        fontSize = (side.value * 0.26f).sp,
                        fontFamily = BrushFont,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(24.dp))
                Text(
                    title, color = Ink.Paper, fontSize = 22.sp, fontFamily = BrushFont,
                    fontWeight = FontWeight.Bold, letterSpacing = 3.sp, textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Box(Modifier.height(26.dp), contentAlignment = Alignment.Center) {
                    Crossfade(idx, animationSpec = tween(260), label = "step") {
                        Text(steps[it], color = Ink.Mist, fontSize = 15.sp, textAlign = TextAlign.Center)
                    }
                }
                Spacer(Modifier.height(16.dp))
                SealProgress(progress.value, accent, Modifier.width(side * 0.8f))
            }
        }
    }
}

@Composable
private fun SealProgress(value: Float, color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier.height(6.dp)) {
        val h = size.height
        drawLine(Ink.Mist.copy(0.2f), Offset(0f, h / 2), Offset(size.width, h / 2), h * 0.4f, StrokeCap.Round)
        val end = size.width * value.coerceIn(0f, 1f)
        if (end > 0f) {
            drawLine(color.copy(0.35f), Offset(0f, h / 2), Offset(end, h / 2), h, StrokeCap.Round)
            drawLine(color, Offset(0f, h / 2), Offset(end, h / 2), h * 0.4f, StrokeCap.Round)
        }
    }
}

/** Small message bubble styled like a paper talisman. */
@Composable
fun ToastBubble(text: String, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier
            .background(Brush.verticalGradient(listOf(Ink.Indigo2, Ink.Indigo)), shape)
            .goldBorder(shape, alpha = 0.8f)
            .padding(horizontal = 18.dp, vertical = 12.dp)
    ) {
        Text(text, color = Ink.Paper, fontSize = 14.sp, textAlign = TextAlign.Center)
    }
}
