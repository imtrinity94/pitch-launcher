package com.imtrinity94.pitch.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import com.imtrinity94.pitch.R
import com.imtrinity94.pitch.data.Print

private fun family(regular: Int, bold: Int, italic: Int) = FontFamily(Font(regular, FontWeight.Normal), Font(bold, FontWeight.Bold), Font(italic, FontWeight.Normal, FontStyle.Italic))
private val Times = family(R.font.tinos_regular, R.font.tinos_bold, R.font.tinos_italic)
private val PtSerif = family(R.font.ptserif_regular, R.font.ptserif_bold, R.font.ptserif_italic)
private val Crimson = family(R.font.crimson_regular, R.font.crimson_bold, R.font.crimson_italic)
private val PtSans = family(R.font.ptsans_regular, R.font.ptsans_bold, R.font.ptsans_italic)

/** The same papers, typefaces and picture tones as The Hinge Times uses. */
fun Print.look(home: Look): Look = when (theme) {
    "SEPIA" -> Look(false, Color(0xFFF4ECD8), Color(0xFF3B2F22), Color(0xFF6B5A45), Color(0xFFD9CAAA))
    // Beside a pure black home, night paper is pure black too.
    "NIGHT" -> Look(true, if (home.black) Color.Black else Color(0xFF141414), Color(0xFFE6E1D6), Color(0xFFA6A196), Color(0xFF3A3835))
    else -> Look(false, Color.White, Color(0xFF111111), Color(0xFF4A4A4A), Color(0xFFD6D3CC))
}

fun Print.family(): FontFamily = when (font) { "PT_SERIF" -> PtSerif; "CRIMSON" -> Crimson; "PT_SANS" -> PtSans; else -> Times }

/** Crimson has small letters for its size, so it is set a little larger. */
fun Print.size(): Float = scale * if (font == "CRIMSON") 1.1f else 1f

/** Null leaves the picture as it is. */
fun toneFilter(tone: String, theme: String): ColorFilter? {
    val dim = if (theme == "NIGHT") 0.82f else 1f
    if (tone != "SOFT" && tone != "BW") return if (dim == 1f) null else ColorFilter.colorMatrix(ColorMatrix().apply { setToScale(dim, dim, dim, 1f) })
    val (contrast, lift) = if (tone == "BW") 1.5f to 0.05f else 0.92f to 0.04f
    val (tr, tg, tb) = if (theme == "SEPIA" && tone == "SOFT") Triple(1.06f, 0.97f, 0.82f) else Triple(1f, 1f, 1f)
    val k = contrast * dim
    val offset = ((1f - contrast) * 128f + lift * 255f) * dim
    fun row(t: Float) = floatArrayOf(0.2126f * k * t, 0.7152f * k * t, 0.0722f * k * t, 0f, offset * t)
    return ColorFilter.colorMatrix(ColorMatrix(row(tr) + row(tg) + row(tb) + floatArrayOf(0f, 0f, 0f, 1f, 0f)))
}
