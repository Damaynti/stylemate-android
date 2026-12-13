package app.stylemate.presentation.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Палитра StyleMate: тёплый белый фон, кремовые поверхности, лавандовый акцент. */
object Palette {
    val Bg = Color(0xFFF7F4EF)
    val Surface = Color(0xFFFFFFFF)
    val SurfaceSoft = Color(0xFFF1ECE4)
    val SurfaceCream = Color(0xFFFBF8F3)
    val Ink = Color(0xFF2A2724)
    val InkSecondary = Color(0xFF6B6560)
    val InkTertiary = Color(0xFF9C958E)
    val Line = Color(0xFFE7E1D7)
    val LineStrong = Color(0xFFD6CFC3)
    val Accent = Color(0xFFB9AEDC)
    val AccentSoft = Color(0xFFEFEBF8)
    val AccentInk = Color(0xFF6F63A0)
    val Danger = Color(0xFFB4462F)
}

private val StyleMateColors = lightColorScheme(
    primary = Palette.Ink,
    onPrimary = Color(0xFFFBF9F5),
    primaryContainer = Palette.AccentSoft,
    onPrimaryContainer = Palette.AccentInk,
    secondary = Palette.AccentInk,
    onSecondary = Color.White,
    secondaryContainer = Palette.AccentSoft,
    onSecondaryContainer = Palette.AccentInk,
    background = Palette.Bg,
    onBackground = Palette.Ink,
    surface = Palette.Surface,
    onSurface = Palette.Ink,
    surfaceVariant = Palette.SurfaceSoft,
    onSurfaceVariant = Palette.InkSecondary,
    outline = Palette.LineStrong,
    error = Palette.Danger,
    onError = Color.White
)

private val AppTypography = androidx.compose.material3.Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.ExtraBold,
        fontSize = 26.sp, lineHeight = 32.sp, letterSpacing = (-0.4).sp
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold,
        fontSize = 20.sp, lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold,
        fontSize = 15.sp, lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal,
        fontSize = 15.sp, lineHeight = 21.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal,
        fontSize = 13.sp, lineHeight = 19.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp, lineHeight = 15.sp, letterSpacing = 0.3.sp
    )
)

/** Общие отступы и радиусы, чтобы экраны не расходились по стилю. */
object Dimens {
    val ScreenPadding = 20.dp
    val CardRadius = 22.dp
    val CardRadiusSmall = 16.dp
    val Gap = 12.dp
    val SectionGap = 26.dp
    val BottomBarHeight = 64.dp
}

@Composable
fun StyleMateTheme(content: @Composable () -> Unit) {
    // Тёмную тему не делаем: по заданию палитра одна, светлая и тёплая
    MaterialTheme(
        colorScheme = StyleMateColors,
        typography = AppTypography,
        content = content
    )
}
