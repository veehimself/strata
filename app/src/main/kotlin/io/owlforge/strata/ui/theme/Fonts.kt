package io.owlforge.strata.ui.theme

import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontStyle
import io.owlforge.strata.R

/*
 * Defaults are system fallbacks so the project builds with no font assets.
 * To use the real fonts, drop the .ttf files into app/src/main/res/font
 * (lowercase letters, digits and underscores only) and replace these three
 * definitions with FontFamily(Font(R.font.xxx, FontWeight.Normal), ...).
 *
 *   UiFont   -> Inter Tight (or any tight neo-grotesk)
 *   MonoFont -> JetBrains Mono (labels and the editor)
 *   CodeFont -> Maple Mono NF (code blocks)
 */
val UiFont = FontFamily(
    Font(R.font.inter_tight_regular, FontWeight.Normal),
    Font(R.font.inter_tight_bold, FontWeight.Bold),
)
val MonoFont = FontFamily(
    Font(R.font.jetbrains_mono_regular, FontWeight.Normal),
    Font(R.font.jetbrains_mono_bold, FontWeight.Bold),
)
val CodeFont = FontFamily(
    Font(R.font.maple_mono_nf_regular, FontWeight.Normal),
    Font(R.font.maple_mono_nf_italic, FontWeight.Normal, FontStyle.Italic),
)
/** Ligatures for code. 'calt' and 'liga' are on by default; this makes it explicit. */
const val CodeFontFeatures = "calt, liga"
