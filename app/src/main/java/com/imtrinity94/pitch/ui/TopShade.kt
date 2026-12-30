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

/** Light, a little shadow and no more, yet white text on it still shows: about 2.6 to 1, and black about 8 to 1. */
private val Fade = Brush.verticalGradient(0f to Color(0xFF9C9C9C), 0.3f to Color(0xFFA2A2A2), 0.5f to Color(0xFFBCBCBC), 0.7f to Color(0xFFDADADA), 0.86f to Color(0xFFF0F0F0), 1f to Color.White)

/**
 * A soft shadow behind the phone's top bar on the white page. One UI sometimes paints that bar white whatever an app asks for, and
 * no app can stop it. It is multiplied into the page, so black letters under it stay black.
 */
@Composable
fun TopShade() {
    val high = with(LocalDensity.current) { (WindowInsets.statusBars.getTop(this) * 2.1f).toDp() }
    Canvas(Modifier.fillMaxWidth().height(high)) { drawRect(Fade, blendMode = BlendMode.Multiply) }
}
