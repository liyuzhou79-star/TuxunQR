package com.tuxunqr.android.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tuxunqr.android.data.ThemeChoice

// Material 3 Expressive flavour built from official pieces: oversized
// corner shapes, pill buttons (Full shape comes from the components),
// springy motion at the call sites, and bold display type.

private val ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

private val ExpressiveTypography = Typography(
    displaySmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 36.sp, lineHeight = 44.sp),
    headlineLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 38.sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 32.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 21.sp, lineHeight = 28.sp)
)

private fun purpleScheme(dark: Boolean) = if (dark) darkColorScheme(
    primary = Color(0xFFD0BCFF),
    onPrimary = Color(0xFF381E72),
    primaryContainer = Color(0xFF4F378B),
    onPrimaryContainer = Color(0xFFEADDFF),
    secondaryContainer = Color(0xFF4A4458),
    tertiary = Color(0xFFEFB8C8)
) else lightColorScheme(
    primary = Color(0xFF6C4CE0),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE7DEFF),
    onPrimaryContainer = Color(0xFF21005D),
    secondaryContainer = Color(0xFFE8DEF8),
    tertiary = Color(0xFF984061)
)

private fun monoScheme(dark: Boolean) = if (dark) darkColorScheme(
    primary = Color(0xFFE6E6E6),
    onPrimary = Color(0xFF1B1B1B),
    primaryContainer = Color(0xFF3A3A3A),
    onPrimaryContainer = Color(0xFFE6E6E6),
    secondaryContainer = Color(0xFF2C2C2C),
    tertiary = Color(0xFFBDBDBD)
) else lightColorScheme(
    primary = Color(0xFF1B1B1B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE2E2E2),
    onPrimaryContainer = Color(0xFF1B1B1B),
    secondaryContainer = Color(0xFFEEEEEE),
    tertiary = Color(0xFF5A5A5A)
)

private fun pinkScheme(dark: Boolean) = if (dark) darkColorScheme(
    primary = Color(0xFFFFB1C8),
    onPrimary = Color(0xFF5F0F2C),
    primaryContainer = Color(0xFF7E2749),
    onPrimaryContainer = Color(0xFFFFD9E3),
    secondaryContainer = Color(0xFF5D3F47),
    tertiary = Color(0xFFF2B8C6)
) else lightColorScheme(
    primary = Color(0xFFC2185B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFD9E3),
    onPrimaryContainer = Color(0xFF5F0F2C),
    secondaryContainer = Color(0xFFF9DEE7),
    tertiary = Color(0xFF8E4585)
)

private fun blueScheme(dark: Boolean) = if (dark) darkColorScheme(
    primary = Color(0xFFA8C7FF),
    onPrimary = Color(0xFF0A305F),
    primaryContainer = Color(0xFF00468C),
    onPrimaryContainer = Color(0xFFD3E4FF),
    secondaryContainer = Color(0xFF38485D),
    tertiary = Color(0xFF7DD3FC)
) else lightColorScheme(
    primary = Color(0xFF1565C0),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD3E4FF),
    onPrimaryContainer = Color(0xFF001D36),
    secondaryContainer = Color(0xFFDCE9F7),
    tertiary = Color(0xFF00696D)
)

@Composable
fun TuxunQRTheme(
    choice: ThemeChoice,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = when (choice) {
        ThemeChoice.PURPLE -> purpleScheme(darkTheme)
        ThemeChoice.MONO -> monoScheme(darkTheme)
        ThemeChoice.PINK -> pinkScheme(darkTheme)
        ThemeChoice.BLUE -> blueScheme(darkTheme)
    }
    MaterialTheme(
        colorScheme = colorScheme,
        shapes = ExpressiveShapes,
        typography = ExpressiveTypography,
        content = content
    )
}
