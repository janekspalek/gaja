package com.gaja.app.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.gaja.app.R

/*
 * Bundled variable fonts (res/font, SIL Open Font License):
 *  - Inter: every piece of UI text, as in the reference designs
 *  - Space Grotesk: only the "gaja" wordmark
 * Korean falls back to the system Noto Sans CJK KR, the same typeface as Noto Sans KR.
 *
 * Sizes are measured from the 2x reference PNGs (cap height ÷ 0.727 = Inter font size).
 */
@OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)
private fun variable(res: Int, vararg weights: Int) = FontFamily(
    weights.map { w ->
        Font(res, FontWeight(w), variationSettings = FontVariation.Settings(FontVariation.weight(w)))
    },
)

/** Wordmark only. */
val DisplayFamily = variable(R.font.space_grotesk, 500, 600, 700)
val BodyFamily = variable(R.font.inter, 400, 500, 600, 700, 800, 900)

private val Tight = (-0.02).em
private val Tighter = (-0.03).em

val Typography = Typography(
    // Station name ("Gangnam")
    displayLarge = TextStyle(fontFamily = BodyFamily, fontWeight = FontWeight.ExtraBold, fontSize = 32.sp, lineHeight = 38.sp, letterSpacing = Tighter),
    // "Arrive 09:00"
    headlineLarge = TextStyle(fontFamily = BodyFamily, fontWeight = FontWeight.ExtraBold, fontSize = 29.sp, lineHeight = 34.sp, letterSpacing = Tighter),
    // "Nearby", "Get off at Samseong"
    headlineMedium = TextStyle(fontFamily = BodyFamily, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, lineHeight = 27.sp, letterSpacing = Tight),
    // Screen titles: "Plan trip", "Saved"
    titleLarge = TextStyle(fontFamily = BodyFamily, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, lineHeight = 25.sp, letterSpacing = Tight),
    // Row titles: "Gyodae · Seocho", "Current location"
    titleMedium = TextStyle(fontFamily = BodyFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 20.sp, letterSpacing = (-0.01).em),
    titleSmall = TextStyle(fontFamily = BodyFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = BodyFamily, fontWeight = FontWeight.Medium, fontSize = 15.sp, lineHeight = 21.sp),
    // Meta lines: "Gangnam Station · 2 min walk", "08:42 – 09:00"
    bodyMedium = TextStyle(fontFamily = BodyFamily, fontWeight = FontWeight.Medium, fontSize = 13.sp, lineHeight = 18.sp),
    // Secondary meta: "Line 2 outer circle · Platform 2"
    bodySmall = TextStyle(fontFamily = BodyFamily, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    // Pills and buttons
    labelLarge = TextStyle(fontFamily = BodyFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 18.sp),
    labelMedium = TextStyle(fontFamily = BodyFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 17.sp),
    // Tags, tab labels
    labelSmall = TextStyle(fontFamily = BodyFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, lineHeight = 15.sp),
)

/** Big minute counts: "18 min" on route cards, "2 min" in departure lists. */
object Numbers {
    val Card = TextStyle(fontFamily = BodyFamily, fontWeight = FontWeight.ExtraBold, fontSize = 25.sp, letterSpacing = Tighter)
    val CardUnit = TextStyle(fontFamily = BodyFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp)
    val List = TextStyle(fontFamily = BodyFamily, fontWeight = FontWeight.ExtraBold, fontSize = 21.sp, letterSpacing = Tight)
    val ListUnit = TextStyle(fontFamily = BodyFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
}
