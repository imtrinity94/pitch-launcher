package com.imtrinity94.pitch.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.invalidateDraw
import kotlinx.coroutines.launch

/** What you touch fades a little. Compose's own mark is a see-through black box, which shows on the white page and on wallpapers. */
object Press : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = PressNode(interactionSource)
    override fun equals(other: Any?) = other === this
    override fun hashCode() = 1
}

private class PressNode(private val source: InteractionSource) : Modifier.Node(), DrawModifierNode {
    private val seen = Animatable(1f)

    override fun onAttach() {
        coroutineScope.launch {
            val on = HashSet<Interaction>()
            source.interactions.collect { i ->
                when (i) {
                    is PressInteraction.Press -> on.add(i)
                    is PressInteraction.Release -> on.remove(i.press)
                    is PressInteraction.Cancel -> on.remove(i.press)
                    // With a keyboard, the fade shows where you are.
                    is FocusInteraction.Focus -> on.add(i)
                    is FocusInteraction.Unfocus -> on.remove(i.focus)
                }
                val to = if (on.isEmpty()) 1f else 0.45f
                launch { seen.animateTo(to, tween(if (on.isEmpty()) 160 else 60)) { invalidateDraw() } }
            }
        }
    }

    override fun ContentDrawScope.draw() {
        val a = seen.value
        if (a >= 1f) { drawContent(); return }
        // Italics can lean a little out of their box.
        val room = 24f
        drawContext.canvas.saveLayer(Rect(-room, -room, size.width + room, size.height + room), Paint().apply { alpha = a })
        drawContent()
        drawContext.canvas.restore()
    }
}
