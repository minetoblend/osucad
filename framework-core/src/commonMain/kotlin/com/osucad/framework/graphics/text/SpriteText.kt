// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.text

import com.osucad.framework.graphics.Drawable
import com.osucad.framework.graphics.layout.Alignment
import com.osucad.framework.graphics.layout.Constraints
import com.osucad.framework.graphics.rendering.pipes.SpriteTextPipe
import com.osucad.framework.graphics.rendering.textures.Texture
import com.osucad.framework.math.Color4
import com.osucad.framework.math.Rectangle
import com.osucad.framework.math.Rectangle.Companion.transformRect
import com.osucad.framework.math.Vector2

open class SpriteText(
    private val fontManager: FontManager = FontManager,
) : Drawable() {
    override val renderPipe get() = SpriteTextPipe

    var text: CharSequence = ""
        set(value) {
            val newText = value as? AnnotatedString ?: value.toString()
            if (field == newText) return
            field = newText
            requestLayout()
            invalidate(RenderPipe)
        }


    var font: FontSpec? = null
        set(value) {
            if (field == value) return
            field = value
            requestLayout()
            invalidate(RenderPipe)
        }

    var fontSize: Float = 16f
        set(value) {
            if (field == value) return
            field = value
            requestLayout()
            invalidate(RenderPipe)
        }

    var textAlign: Alignment = Alignment.Start
        set(value) {
            if (field == value) return
            field = value
            requestLayout()
            invalidate(RenderPipe)
        }

    internal var layout: TextLayout = Empty
        private set


    override fun measureContent(constraints: Constraints): Vector2 {
        layout =
            TextLayout.create(fontManager, font, fontSize, text, textAlign, constraints.minWidth, constraints.maxWidth)

        return layout.size
    }

    internal fun glyphDrawQuad(glyph: PlacedGlyph) =
        groupTransform.transformRect(Rectangle(glyph.x, glyph.y, glyph.width, glyph.height))

    internal class PlacedGlyph(
        val texture: Texture,
        val x: Float,
        val y: Float,
        val width: Float,
        val height: Float,
        val color: Color4
    )

    companion object {
        inline operator fun invoke(init: SpriteText.() -> Unit) = SpriteText().apply(init)
    }
}
