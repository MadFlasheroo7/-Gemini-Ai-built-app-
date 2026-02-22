package com.example.aicustomtheme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Shape

// --- Colors ---
data class CustomColors(
    val primary: Color,
    val background: Color,
    val surface: Color,
    val textPrimary: Color,
    val textSecondary: Color
)

val LocalCustomColors = staticCompositionLocalOf {
    CustomColors(
        primary = Color.Unspecified,
        background = Color.Unspecified,
        surface = Color.Unspecified,
        textPrimary = Color.Unspecified,
        textSecondary = Color.Unspecified
    )
}

// --- Typography ---
data class CustomTypography(
    val title: TextStyle,
    val body: TextStyle,
    val label: TextStyle
)

val LocalCustomTypography = staticCompositionLocalOf {
    CustomTypography(
        title = TextStyle.Default,
        body = TextStyle.Default,
        label = TextStyle.Default
    )
}

// --- Shapes ---
data class CustomShapes(
    val small: Shape,
    val medium: Shape,
    val large: Shape
)

val LocalCustomShapes = staticCompositionLocalOf {
    CustomShapes(
        small = RoundedCornerShape(0.dp),
        medium = RoundedCornerShape(0.dp),
        large = RoundedCornerShape(0.dp)
    )
}

// --- Theme Wrapper ---
@Composable
fun CustomTheme(
    content: @Composable () -> Unit
) {
    val colors = CustomColors(
        primary = Color(0xFF6200EE),
        background = Color(0xFF121212),
        surface = Color(0xFF1E1E1E),
        textPrimary = Color(0xFFFFFFFF),
        textSecondary = Color(0xFFAAAAAA)
    )

    val typography = CustomTypography(
        title = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold),
        body = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.Normal),
        label = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.Medium)
    )

    val shapes = CustomShapes(
        small = RoundedCornerShape(4.dp),
        medium = RoundedCornerShape(8.dp),
        large = RoundedCornerShape(16.dp)
    )

    CompositionLocalProvider(
        LocalCustomColors provides colors,
        LocalCustomTypography provides typography,
        LocalCustomShapes provides shapes,
        content = content
    )
}

object AppTheme {
    val colors: CustomColors
        @Composable get() = LocalCustomColors.current
    val typography: CustomTypography
        @Composable get() = LocalCustomTypography.current
    val shapes: CustomShapes
        @Composable get() = LocalCustomShapes.current
}