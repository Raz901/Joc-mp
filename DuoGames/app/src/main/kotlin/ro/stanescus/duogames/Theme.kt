package ro.stanescus.duogames

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** Paleta aplicației: verde salvie + crem, colțuri rotunjite. */
object Cx {
    val Sage = Color(0xFF6E9A76)
    val SageDeep = Color(0xFF4A7556)
    val SageSoft = Color(0xFFCADBC8)
    val Cream = Color(0xFFF6F0E1)
    val CreamHi = Color(0xFFFCF8EE)
    val Sand = Color(0xFFE8DFC9)
    val Ink = Color(0xFF26302A)
    val Terra = Color(0xFFC0623A)
    val Gold = Color(0xFFD9B04A)
    val Sky = Color(0xFF5B8DB8)
    val Plum = Color(0xFF8A6A9E)
    val Rose = Color(0xFFC9707E)
    val Teal = Color(0xFF2F7F7A)
    fun category(cat: String): Color = when (cat) {
        Registry.C_STRAT -> Sage
        Registry.C_TABLE -> Gold
        Registry.C_CARD -> Terra
        Registry.C_DICE -> Sky
        Registry.C_SPORT -> Teal
        Registry.C_SKILL -> Plum
        else -> Rose
    }
}

private val LightScheme = lightColorScheme(
    primary = Cx.SageDeep, onPrimary = Color.White,
    primaryContainer = Cx.SageSoft, onPrimaryContainer = Cx.Ink,
    secondary = Cx.Terra, onSecondary = Color.White,
    secondaryContainer = Color(0xFFF3D9CB), onSecondaryContainer = Cx.Ink,
    tertiary = Cx.Gold, onTertiary = Cx.Ink,
    background = Cx.Cream, onBackground = Cx.Ink,
    surface = Cx.CreamHi, onSurface = Cx.Ink,
    surfaceVariant = Cx.Sand, onSurfaceVariant = Color(0xFF4A5249),
    outline = Color(0xFF9AA394), outlineVariant = Color(0xFFD7D0BB),
    error = Color(0xFFB3392E), onError = Color.White
)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFF9CC6A4), onPrimary = Color(0xFF12301B),
    primaryContainer = Color(0xFF2F4F39), onPrimaryContainer = Color(0xFFDDEFDD),
    secondary = Color(0xFFE59A78), onSecondary = Color(0xFF3B1608),
    secondaryContainer = Color(0xFF5A2E1B), onSecondaryContainer = Color(0xFFFFDBCB),
    tertiary = Color(0xFFE6C569), onTertiary = Color(0xFF3A2C00),
    background = Color(0xFF171C18), onBackground = Color(0xFFE6E8E0),
    surface = Color(0xFF1E241F), onSurface = Color(0xFFE6E8E0),
    surfaceVariant = Color(0xFF2B332D), onSurfaceVariant = Color(0xFFC3CBC0),
    outline = Color(0xFF8A9486), outlineVariant = Color(0xFF3C463E),
    error = Color(0xFFFFB4A9), onError = Color(0xFF690005)
)

@Composable
fun DuoTheme(dark: Boolean, content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (dark) DarkScheme else LightScheme,
        shapes = Shapes(
            extraSmall = RoundedCornerShape(8.dp), small = RoundedCornerShape(14.dp),
            medium = RoundedCornerShape(20.dp), large = RoundedCornerShape(28.dp), extraLarge = RoundedCornerShape(36.dp)
        ),
        content = content
    )
}
