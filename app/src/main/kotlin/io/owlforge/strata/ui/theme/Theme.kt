package io.owlforge.strata.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

@Immutable
class StrataTypography(
    val numeral: TextStyle,
    val headerLabel: TextStyle,
    val label: TextStyle,
    val title: TextStyle,
    val body: TextStyle,
    val mono: TextStyle,
    val searchInput: TextStyle,
    val editorTitle: TextStyle,
    val editorBody: TextStyle,
    val code: TextStyle,
)

fun strataTypography(c: StrataColors) = StrataTypography(
    numeral = TextStyle(
        fontFamily = UiFont, fontWeight = FontWeight.Bold, fontSize = 64.sp,
        lineHeight = 60.sp, letterSpacing = (-2).sp, color = c.text,
    ),
    headerLabel = TextStyle(
        fontFamily = MonoFont, fontWeight = FontWeight.Medium, fontSize = 15.sp,
        lineHeight = 20.sp, letterSpacing = 1.sp, color = c.text,
    ),
    label = TextStyle(
        fontFamily = MonoFont, fontSize = 12.sp, lineHeight = 16.sp,
        letterSpacing = 0.8.sp, color = c.textDim,
    ),
    title = TextStyle(
        fontFamily = UiFont, fontWeight = FontWeight.Bold, fontSize = 20.sp,
        lineHeight = 24.sp, letterSpacing = (-0.2).sp, color = c.text,
    ),
    body = TextStyle(fontFamily = UiFont, fontSize = 14.sp, lineHeight = 20.sp, color = c.text),
    mono = TextStyle(fontFamily = MonoFont, fontSize = 14.sp, lineHeight = 20.sp, color = c.text),
    searchInput = TextStyle(fontFamily = MonoFont, fontSize = 18.sp, lineHeight = 24.sp, color = c.text),
    editorTitle = TextStyle(
        fontFamily = MonoFont, fontWeight = FontWeight.Bold, fontSize = 30.sp,
        lineHeight = 38.sp, color = c.text,
    ),
    editorBody = TextStyle(fontFamily = MonoFont, fontSize = 16.sp, lineHeight = 26.sp, color = c.text),
    code = TextStyle(
        fontFamily = CodeFont, fontSize = 13.sp, lineHeight = 19.sp,
        fontFeatureSettings = CodeFontFeatures, color = c.text,
    ),
)

val LocalType = staticCompositionLocalOf { strataTypography(MochaColors) }

object Strata {
    val colors: StrataColors
        @Composable @ReadOnlyComposable get() = LocalColors.current

    val type: StrataTypography
        @Composable @ReadOnlyComposable get() = LocalType.current
}

@Composable
fun StrataTheme(content: @Composable () -> Unit) {
    val type = remember { strataTypography(MochaColors) }
    CompositionLocalProvider(
        LocalColors provides MochaColors,
        LocalType provides type,
        content = content,
    )
}
