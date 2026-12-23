package com.imtrinity94.pitch.ui

import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix

/** The picture tones of The Hinge Times. Null leaves the picture as it is. */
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
