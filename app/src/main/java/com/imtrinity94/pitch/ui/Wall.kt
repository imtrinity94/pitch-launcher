package com.imtrinity94.pitch.ui

import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.imtrinity94.pitch.data.WallName
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max

/** What home is printed on. */
interface Ground {
    fun DrawScope.back()
    /** Parts of the picture that stand in front of the text. */
    fun DrawScope.front() {}
    /** Draws [text] only where the page's own ink would not show: on bright parts of a black page, and dark parts of a white one. */
    fun DrawScope.where(text: DrawScope.() -> Unit)
    /** Draws [text] everywhere else. A drawn wallpaper lets it run on underneath, as the other ink covers it exactly. */
    fun DrawScope.rest(text: DrawScope.() -> Unit) = text()
    /** One of the owner's pictures, where the ground under a word is rarely plain. */
    val photo: Boolean get() = false
}

private sealed interface Mark
private class Shape(val path: Path, val fill: Color?, val line: Color?, val width: Float, val alpha: Float, val round: Boolean, val x: Float, val y: Float) : Mark
private class Inside(val path: Path, val marks: List<Mark>) : Mark

/**
 * One wallpaper, drawn from shapes so it is sharp on any screen. [bright] is the outline of its light part, or of
 * the dark part in a wallpaper for a white page: text over it is printed in the other ink, exactly along the edge.
 */
class Wall private constructor(private val w: Float, private val h: Float, private val bright: Path, private val back: List<Mark>, private val front: List<Mark>) : Ground {
    /** Fills the screen and keeps the lower right corner, where the pictures live. */
    private fun DrawScope.placed(draw: DrawScope.() -> Unit) {
        val s = max(size.width / w, size.height / h)
        withTransform({ translate(size.width - w * s, size.height - h * s); scale(s, s, androidx.compose.ui.geometry.Offset.Zero) }) { draw() }
    }
    private fun DrawScope.put(marks: List<Mark>) {
        for (m in marks) when (m) {
            is Inside -> clipPath(m.path) { put(m.marks) }
            is Shape -> withTransform({ translate(m.x, m.y) }) {
                m.fill?.let { drawPath(m.path, it, m.alpha) }
                m.line?.let { drawPath(m.path, it, m.alpha, Stroke(m.width, cap = if (m.round) StrokeCap.Round else StrokeCap.Butt)) }
            }
        }
    }
    override fun DrawScope.back() = placed { put(back) }
    override fun DrawScope.front() = placed { put(front) }
    override fun DrawScope.where(text: DrawScope.() -> Unit) = clipPath(edge(size.width, size.height)) { text() }
    /** The bright outline in screen pixels. */
    private fun edge(width: Float, height: Float): Path {
        val s = max(width / w, height / h)
        return Path().apply { addPath(bright); transform(androidx.compose.ui.graphics.Matrix().apply { translate(width - w * s, height - h * s); scale(s, s) }) }
    }

    companion object {
        private val ready = HashMap<String, Wall>()
        private fun colour(s: String): Color? {
            if (s == "none") return null
            val hex = s.removePrefix("#")
            val full = if (hex.length == 3) hex.map { "$it$it" }.joinToString("") else hex
            return Color(0xFF000000.toInt() or full.toInt(16))
        }
        private fun path(d: String) = PathParser().parsePathString(d).toPath()

        fun load(c: Context, name: WallName, wide: Boolean): Wall? {
            if (name == WallName.NONE || name == WallName.PAPER) return null
            val file = "walls/${name.name.lowercase()}_${if (wide) "inner" else "cover"}.txt"
            synchronized(ready) { ready[file]?.let { return it } }
            return runCatching {
                var w = 1f; var h = 1f; var bright = Path()
                val back = ArrayList<Mark>(); val front = ArrayList<Mark>()
                var list = back; var outer = back; var clip: Path? = null
                c.assets.open(file).bufferedReader().forEachLine { line ->
                    val p = line.split('|')
                    when (p[0]) {
                        "S" -> { w = p[1].toFloat(); h = p[2].toFloat() }
                        "R" -> bright = path(p[1])
                        "F" -> { list = front; outer = front }
                        "C" -> { clip = path(p[1]); list = ArrayList() }
                        "E" -> { outer.add(Inside(clip!!, list)); list = outer }
                        "P" -> list.add(Shape(path(p[8]), colour(p[1]), colour(p[2]), p[3].toFloat(), p[4].toFloat(), p[5] == "1", p[6].toFloat(), p[7].toFloat()))
                    }
                }
                Wall(w, h, bright, back, front)
            }.getOrNull()?.also { synchronized(ready) { ready[file] = it } }
        }
    }
}

/** The same drawing as a picture, for the phone's own wallpaper. */
fun wallBitmap(c: Context, name: WallName, black: Boolean, wide: Boolean, w: Int, h: Int): Bitmap {
    val image = ImageBitmap(w, h)
    val wall = Wall.load(c, name, wide)
    CanvasDrawScope().draw(Density(c), LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(image), Size(w.toFloat(), h.toFloat())) {
        drawRect(if (black) Color.Black else Color.White)
        wall?.apply { back(); front() }
    }
    return image.asAndroidBitmap()
}

@Composable
fun rememberWall(name: WallName, wide: Boolean): Wall? {
    val c = LocalContext.current
    val wall by produceState<Wall?>(null, name, wide) { value = withContext(Dispatchers.Default) { Wall.load(c, name, wide) } }
    return wall
}

/** White text becomes black, and a coloured name becomes a deep shade of the same colour. With [top] at 255 it is the reverse, for a white page. */
private fun ink(k: Float, top: Float) = ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(
    0.574f * k, -1.430f * k, -0.144f * k, 0f, top,
    -0.426f * k, -0.430f * k, -0.144f * k, 0f, top,
    -0.426f * k, -1.430f * k, 0.856f * k, 0f, top,
    0f, 0f, 0f, 1f, 0f,
)))

private val DarkInk = ink(0.42f, 255f * 0.42f)
private val LightInk = ink(0.42f, 255f)
/** Photos are rarely as bright as a drawn wallpaper, so names over them are deeper. */
private val PhotoInk = ink(0.34f, 255f * 0.34f)

/** A soft glow in one plain colour, black or white, made stronger than the blur leaves it. */
private fun glow(v: Float) = ColorFilter.colorMatrix(ColorMatrix(floatArrayOf(0f, 0f, 0f, 0f, v, 0f, 0f, 0f, 0f, v, 0f, 0f, 0f, 0f, v, 0f, 0f, 0f, 2f, 0f)))
private val DarkGlow = glow(0f)
private val LightGlow = glow(255f)

/**
 * Prints the content over [wall] in two inks, light on the dark part and dark on the bright part. Over a photo each ink
 * also has a faint glow of the other one behind it, for small bright or dark spots. Android can blur since version 12.
 */
@Composable
fun Modifier.over(wall: Ground?): Modifier {
    if (wall == null) return this
    val black = LocalLook.current.black
    val text = rememberGraphicsLayer()
    val dark = rememberGraphicsLayer()
    val under = rememberGraphicsLayer()
    val halo = rememberGraphicsLayer()
    val soft = wall.photo && Build.VERSION.SDK_INT >= 31
    // The page's colour lies over the top of the picture like a haze, so the phone's own time, signal and battery can be read.
    val page = LocalLook.current.page
    val high = WindowInsets.statusBars.getTop(LocalDensity.current) * 1.8f
    val haze = remember(black, page, high) {
        val most = if (black) 0.6f else 0.75f
        // Eased at both ends, as a straight fade shows where it starts and stops. It runs a little past what is drawn, so no last line shows.
        Brush.verticalGradient(*Array(13) { val t = it / 12f; t to page.copy(alpha = most * (1 - t * t * (3 - 2 * t))) }, startY = 0f, endY = high + 8f)
    }
    return clipToBounds().drawWithContent {
        val all = this
        text.record { all.drawContent() }
        with(wall) { back() }
        drawRect(haze, size = Size(size.width, high))
        if (soft) {
            val blur = BlurEffect(5.dp.toPx(), 5.dp.toPx(), TileMode.Decal)
            under.renderEffect = blur; under.colorFilter = DarkGlow; under.alpha = 0.8f
            halo.renderEffect = blur; halo.colorFilter = LightGlow; halo.alpha = 0.6f
            under.record { drawLayer(text) }
            halo.record { drawLayer(text) }
        }
        with(wall) { rest { if (soft) drawLayer(under); drawLayer(text) } }
        with(wall) { front() }
        dark.colorFilter = if (wall.photo) PhotoInk else if (black) DarkInk else LightInk
        dark.record { drawLayer(text) }
        with(wall) { where { if (soft) drawLayer(halo); drawLayer(dark) } }
    }
}

@Composable
fun WallPicture(name: WallName, modifier: Modifier) {
    val wall = rememberWall(name, false)
    // Kept as a picture while the list moves, or fifty drawings are painted again on every frame.
    Canvas(modifier.clipToBounds().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }) { drawRect(if (name.light) Color.White else Color.Black); wall?.apply { back(); front() } }
}
