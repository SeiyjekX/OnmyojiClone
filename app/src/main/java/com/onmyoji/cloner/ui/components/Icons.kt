package com.onmyoji.cloner.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.cos
import kotlin.math.sin

enum class OIcon { Plus, Close, Back, Search, Trash, Copy, Purify, Pin, Seal, Log }

/** Line icons drawn in code on a 24 unit grid, so no icon font or emoji is involved. */
@Composable
fun OIconView(icon: OIcon, tint: Color, modifier: Modifier = Modifier, strokeWidth: Float = 2f) {
    Canvas(modifier) {
        val s = size.minDimension / 24f
        val stroke = Stroke(width = strokeWidth * s, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun p(x: Float, y: Float) = Offset(x * s, y * s)
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) =
            drawLine(tint, p(x1, y1), p(x2, y2), strokeWidth * s, StrokeCap.Round)

        when (icon) {
            OIcon.Plus -> {
                line(12f, 5f, 12f, 19f)
                line(5f, 12f, 19f, 12f)
            }
            OIcon.Close -> {
                line(6f, 6f, 18f, 18f)
                line(18f, 6f, 6f, 18f)
            }
            OIcon.Back -> {
                val path = Path().apply {
                    moveTo(15f * s, 5f * s); lineTo(8f * s, 12f * s); lineTo(15f * s, 19f * s)
                }
                drawPath(path, tint, style = stroke)
            }
            OIcon.Search -> {
                drawCircle(tint, 6.5f * s, p(10.5f, 10.5f), style = stroke)
                line(15.5f, 15.5f, 20f, 20f)
            }
            OIcon.Trash -> {
                line(4f, 7f, 20f, 7f)
                val handle = Path().apply {
                    moveTo(9f * s, 7f * s); lineTo(9f * s, 4f * s); lineTo(15f * s, 4f * s); lineTo(15f * s, 7f * s)
                }
                drawPath(handle, tint, style = stroke)
                val body = Path().apply {
                    moveTo(6f * s, 7f * s); lineTo(7f * s, 20f * s); lineTo(17f * s, 20f * s); lineTo(18f * s, 7f * s)
                }
                drawPath(body, tint, style = stroke)
                line(10f, 11f, 10f, 16f)
                line(14f, 11f, 14f, 16f)
            }
            OIcon.Copy -> {
                drawRoundRect(tint, p(9f, 9f), Size(11f * s, 11f * s), CornerRadius(2f * s), style = stroke)
                val back = Path().apply {
                    moveTo(9f * s, 15f * s); lineTo(5f * s, 15f * s); lineTo(5f * s, 5f * s)
                    lineTo(15f * s, 5f * s); lineTo(15f * s, 9f * s)
                }
                drawPath(back, tint, style = stroke)
            }
            OIcon.Purify -> {
                val star = Path().apply {
                    moveTo(12f * s, 3f * s)
                    quadraticTo(12.8f * s, 11.2f * s, 21f * s, 12f * s)
                    quadraticTo(12.8f * s, 12.8f * s, 12f * s, 21f * s)
                    quadraticTo(11.2f * s, 12.8f * s, 3f * s, 12f * s)
                    quadraticTo(11.2f * s, 11.2f * s, 12f * s, 3f * s)
                    close()
                }
                drawPath(star, tint, style = stroke)
                drawCircle(tint, 1.1f * s, p(19f, 5f), style = Fill)
                drawCircle(tint, 0.9f * s, p(5f, 19f), style = Fill)
            }
            OIcon.Pin -> {
                val drop = Path().apply {
                    moveTo(12f * s, 21f * s)
                    cubicTo(12f * s, 21f * s, 5f * s, 14.5f * s, 5f * s, 10f * s)
                    cubicTo(5f * s, 6.1f * s, 8.1f * s, 3f * s, 12f * s, 3f * s)
                    cubicTo(15.9f * s, 3f * s, 19f * s, 6.1f * s, 19f * s, 10f * s)
                    cubicTo(19f * s, 14.5f * s, 12f * s, 21f * s, 12f * s, 21f * s)
                    close()
                }
                drawPath(drop, tint, style = stroke)
                drawCircle(tint, 2.5f * s, p(12f, 10f), style = stroke)
            }
            OIcon.Log -> {
                drawRoundRect(tint, p(5f, 3f), Size(14f * s, 18f * s), CornerRadius(2.5f * s), style = stroke)
                line(9f, 8f, 15f, 8f)
                line(9f, 12f, 15f, 12f)
                line(9f, 16f, 13f, 16f)
            }
            OIcon.Seal -> {
                drawCircle(tint, 10f * s, p(12f, 12f), style = stroke)
                drawStar(tint, p(12f, 12f), 7.5f * s, strokeWidth * s * 0.8f)
            }
        }
    }
}

fun DrawScope.drawStar(color: Color, c: Offset, r: Float, width: Float) {
    val pts = List(5) { i ->
        val a = Math.toRadians((-90 + i * 144).toDouble())
        Offset(c.x + r * cos(a).toFloat(), c.y + r * sin(a).toFloat())
    }
    val path = Path().apply {
        moveTo(pts[0].x, pts[0].y)
        for (i in 1..4) lineTo(pts[i].x, pts[i].y)
        close()
    }
    drawPath(path, color, style = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round))
}
