package com.larp.tablet.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object LarpColors {
    val Background = Color(0xFF070709)
    val BackgroundMid = Color(0xFF0C0C0F)
    val ObsidianTop = Color(0xFF121215)
    val ObsidianBottom = Color(0xFF0E0E11)
    val SmokedSurface = Color(0xB8121216)

    val Gold = Color(0xFFC9A96E)
    val GoldLight = Color(0xFFD6B981)
    val GoldPale = Color(0xFFE3CBA0)
    val GoldBorder = Color(0x24D4B886)

    val Ivory = Color(0xFFECE8E1)
    val IvoryBright = Color(0xFFF5F1EA)
    val Ash = Color(0xFF8E8980)
    val AshDim = Color(0xFF6F6A62)
    val Hairline = Color(0x12FFFFFF)
    val HairlineStrong = Color(0x1CFFFFFF)

    val Platinum = Color(0xFFA3AAB5)
    val CrimsonBronze = Color(0xFFD47A66)
    val CrimsonText = Color(0xFFEFB0A1)
    val CrimsonBg = Color(0x2EB95C4A)
    val CrimsonBorder = Color(0x6BD67E6A)
}

private val LarpDarkScheme = darkColorScheme(
    primary = LarpColors.Gold,
    onPrimary = Color(0xFF0B0B0D),
    background = LarpColors.Background,
    surface = LarpColors.ObsidianBottom,
    onBackground = LarpColors.Ivory,
    onSurface = LarpColors.Ivory
)

@Composable
fun LarpTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LarpDarkScheme,
        content = content
    )
}

fun Modifier.luxuryCard(smoked: Boolean): Modifier {
    val shape = RoundedCornerShape(18.dp)
    val bgBrush = if (smoked) {
        Brush.verticalGradient(listOf(LarpColors.SmokedSurface, Color(0xA6101014)))
    } else {
        Brush.verticalGradient(listOf(LarpColors.ObsidianTop, LarpColors.ObsidianBottom))
    }
    val borderColor = if (smoked) Color(0x18FFFFFF) else LarpColors.GoldBorder
    return this
        .clip(shape)
        .background(bgBrush)
        .border(1.dp, borderColor, shape)
}
