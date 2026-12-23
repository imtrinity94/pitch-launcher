package com.imtrinity94.pitch.ui

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.imtrinity94.pitch.PitchModel
import com.imtrinity94.pitch.core.Pic
import com.imtrinity94.pitch.data.Pictures
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Over a photo the softer ink has to be stronger, because the ground is rarely plain. */
val OverPhoto = Look(true, Color.Black, Color.White, Color(0xFFDADADA), Color(0xFF666666))

/** Draws [text] through [mask], stretched over the whole page, or with [rest] only outside it. */
private fun DrawScope.through(mask: ImageBitmap, rest: Boolean, text: DrawScope.() -> Unit) {
    val canvas = drawContext.canvas
    canvas.saveLayer(Rect(0f, 0f, size.width, size.height), Paint())
    text()
    drawImage(mask, dstSize = IntSize(size.width.toInt(), size.height.toInt()), blendMode = if (rest) BlendMode.DstOut else BlendMode.DstIn, filterQuality = FilterQuality.Low)
    canvas.restore()
}

/** One of the owner's pictures, cut to this screen. */
class Photo(private val shown: ImageBitmap, private val mask: ImageBitmap) : Ground {
    override fun DrawScope.back() = drawImage(shown, dstSize = IntSize(size.width.toInt(), size.height.toInt()))
    override val photo get() = true
    override fun DrawScope.where(text: DrawScope.() -> Unit) = through(mask, false, text)
    override fun DrawScope.rest(text: DrawScope.() -> Unit) = through(mask, true, text)
}

/** The last ones shown, one for each screen, so home never starts empty after the app list. */
private val ready = LinkedHashMap<String, Photo>()

@Composable
fun rememberPhoto(pic: Pic?, wide: Boolean, size: IntSize): Photo? {
    val c = LocalContext.current
    val key = if (pic == null || size.width == 0 || size.height == 0) null else "${pic.line()} $wide $size"
    val photo by produceState(key?.let { ready[it] }, key) {
        value = key?.let { ready[it] } ?: if (pic == null || key == null) null else withContext(Dispatchers.Default) {
            runCatching {
                Pictures.read(c, pic.id)?.let { whole ->
                    val b = Pictures.cut(whole, pic, wide, size.width, size.height)
                    Photo(b.asImageBitmap(), Pictures.ink(b).asImageBitmap())
                }
            }.getOrNull()
        }?.also { ready[key] = it; while (ready.size > 2) ready.remove(ready.keys.first()) }
    }
    return photo
}

/** Drag and pinch a picture into place, with the clock and some words over it as they will look on home. */
@Composable
fun AdjustScreen(m: PitchModel, wide: Boolean) {
    val start = m.placing ?: return
    val c = LocalContext.current
    var pic by remember(start.id) { mutableStateOf(start) }
    var size by remember { mutableStateOf(IntSize.Zero) }
    // null while it loads, false when the file can't be read
    val whole by produceState<Any?>(null, start.id) { value = withContext(Dispatchers.IO) { Pictures.read(c, start.id) } ?: false }
    val b = whole as? Bitmap
    // The ink follows a moment after the finger rests.
    val mask by produceState<ImageBitmap?>(null, b, pic, size, wide) {
        if (b == null || size.width == 0 || size.height == 0) return@produceState
        delay(80)
        value = withContext(Dispatchers.Default) { runCatching { Pictures.ink(Pictures.cut(b, pic, wide, size.width / 3, size.height / 3)).asImageBitmap() }.getOrNull() }
    }
    val ground = remember(b) {
        val image = b?.asImageBitmap()
        object : Ground {
            override fun DrawScope.back() {
                if (image == null || b == null) return
                val f = pic.frame(wide).part(b.width.toFloat(), b.height.toFloat(), this.size.width, this.size.height)
                withTransform({ scale(this@back.size.width / f[2], this@back.size.height / f[3], androidx.compose.ui.geometry.Offset.Zero); translate(-f[0], -f[1]) }) { drawImage(image) }
                drawRect(Color.Black, size = Size(this.size.width, this.size.height), alpha = Pic.SHADES[pic.shade])
            }
            override val photo get() = true
            override fun DrawScope.where(text: DrawScope.() -> Unit) { mask?.let { through(it, false, text) } }
            override fun DrawScope.rest(text: DrawScope.() -> Unit) { mask?.let { through(it, true, text) } ?: text() }
        }
    }
    CompositionLocalProvider(LocalLook provides OverPhoto) {
        Box(
            Modifier.fillMaxSize().background(Color.Black).onSizeChanged { size = it }.pointerInput(b, wide) {
                if (b != null) detectTransformGestures { _, pan, zoom, _ ->
                    val s = this.size
                    pic = pic.with(wide, pic.frame(wide).moved(b.width.toFloat(), b.height.toFloat(), s.width.toFloat(), s.height.toFloat(), pan.x, pan.y, zoom))
                }
            },
        ) {
            Column(Modifier.fillMaxSize().topBar(true).over(ground).windowInsetsPadding(WindowInsets.safeDrawing).padding(start = 28.dp, end = 28.dp, top = 14.dp)) {
                Column(Modifier.fillMaxWidth(if (wide) 0.5f else 1f)) {
                    HomeClock(m)
                    Say(if (whole == false) "This picture can't be opened. Remove it and add it again." else "Drag to move, pinch to zoom", 17.sp, Modifier.padding(top = 18.dp), color = OverPhoto.sub, lines = 3)
                    m.recent.take(4).forEach { Say(it.label, 24.sp, Modifier.padding(top = 14.dp), FontWeight.Light) }
                }
            }
            Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().background(Color.Black).navigationBarsPadding().padding(horizontal = 28.dp, vertical = 8.dp)) {
                Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(24.dp), Alignment.CenterVertically) {
                    Say("Shade", 15.sp, color = Color(0xFF9A9A9A))
                    listOf("None", "Soft", "Strong").forEachIndexed { i, n -> Tap(n, color = if (i == pic.shade) Color.White else Color(0xFF9A9A9A)) { pic = pic.copy(shade = i) } }
                }
                Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
                    Tap("Cancel", color = Color(0xFF9A9A9A)) { m.stopPlacing() }
                    if (m.pics.any { it.id == pic.id }) Tap("Remove", color = Color(0xFF9A9A9A)) { m.removePic(pic) }
                    if (b != null) Tap("Use picture") { m.usePic(pic) }
                }
            }
        }
    }
}
