package com.onmyoji.cloner.ui.theme

import androidx.compose.foundation.border
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object Ink {
    val Night = Color(0xFF07060F)
    val Indigo = Color(0xFF14122B)
    val Indigo2 = Color(0xFF211C45)
    val Gold = Color(0xFFE6BC5C)
    val GoldDeep = Color(0xFFA8782A)
    val Vermilion = Color(0xFFD2312F)
    val Sakura = Color(0xFFFF86BE)
    val Spirit = Color(0xFF74CBFF)
    val Paper = Color(0xFFF4EAD3)
    val Mist = Color(0xFFB9B3D6)
}

val BrushFont = FontFamily.Serif

val GoldBrush: Brush
    get() = Brush.linearGradient(listOf(Ink.Gold, Ink.GoldDeep, Ink.Gold))

fun Modifier.goldBorder(shape: Shape, width: Dp = 1.dp, alpha: Float = 1f): Modifier =
    this.border(
        width,
        Brush.linearGradient(listOf(Ink.Gold.copy(alpha), Ink.GoldDeep.copy(alpha * 0.5f), Ink.Gold.copy(alpha))),
        shape
    )

@Composable
fun OnmyojiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Ink.Gold,
            onPrimary = Ink.Night,
            background = Ink.Night,
            onBackground = Ink.Paper,
            surface = Ink.Indigo,
            onSurface = Ink.Paper
        ),
        content = content
    )
}
