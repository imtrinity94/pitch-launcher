package com.imtrinity94.pitch.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity

/** The grey at the very top. White on it is 3.7 to 1 and black 5.7 to 1, so both can be read. */
private val Grey = Color(0xFF858585)
private val Fade = Brush.verticalGradient(0f to Grey, 0.36f to Color(0xFF8B8B8B), 0.54f to Color(0xFFA9A9A9), 0.74f to Color(0xFFD5D5D5), 0.9f to Color(0xFFF4F4F4), 1f to Color.White)

/**
 * A soft grey behind the phone's top bar on the white page. One UI sometimes paints that bar white whatever an app asks for, and
 * no app can stop it. It is multiplied into the page, so black letters under it stay black.
 */
@Composable
fun TopShade() {
    val high = with(LocalDensity.current) { (WindowInsets.statusBars.getTop(this) * 1.75f).toDp() }
    Canvas(Modifier.fillMaxWidth().height(high)) { drawRect(Fade, blendMode = BlendMode.Multiply) }
}
