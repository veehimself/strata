package io.owlforge.strata.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
class StrataColors(
    val bg: Color,
    val panel: Color,
    val rule: Color,
    val hairline: Color,
    val text: Color,
    val textDim: Color,
    val textFaint: Color,
    val signal: Color,
    val onSignal: Color,
    val ok: Color,
    val warn: Color,
    val danger: Color,
    val synString: Color,
    val synNumber: Color,
    val synType: Color,
    val synComment: Color,
)

/** Trimmed Catppuccin Mocha. Mauve is deliberately unused. */
val MochaColors = StrataColors(
    bg = Color(0xFF11111B),        // crust
    panel = Color(0xFF181825),     // mantle
    rule = Color(0xFFCDD6F4),
    hairline = Color(0xFF313244),  // surface0
    text = Color(0xFFCDD6F4),
    textDim = Color(0xFFA6ADC8),   // subtext0
    textFaint = Color(0xFF6C7086), // overlay0
    signal = Color(0xFF89B4FA),    // blue
    onSignal = Color(0xFF11111B),
    ok = Color(0xFFA6E3A1),        // green
    warn = Color(0xFFFAB387),      // peach
    danger = Color(0xFFF38BA8),    // red
    synString = Color(0xFFA6E3A1),
    synNumber = Color(0xFFFAB387),
    synType = Color(0xFFF9E2AF),   // yellow
    synComment = Color(0xFF6C7086),
)

val LocalColors = staticCompositionLocalOf { MochaColors }
