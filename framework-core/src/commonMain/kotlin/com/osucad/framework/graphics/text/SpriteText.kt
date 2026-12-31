// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.text

import com.osucad.framework.graphics.Drawable
import com.osucad.framework.graphics.layout.Constraints
import com.osucad.framework.graphics.rendering.pipes.SpriteTextPipe
import com.osucad.framework.graphics.rendering.textures.Texture
import com.osucad.framework.math.Rectangle
import com.osucad.framework.math.Rectangle.Companion.transformRect
import com.osucad.framework.math.Vector2
import kotlin.text.unicode.forEachCodePoint

open class SpriteText(
    private val fontManager: FontManager = FontManager.default,
) : Drawable() {
    override val renderPipe get() = SpriteTextPipe

    var text: String = ""
        set(value) {
            if (field == value) return
            field = value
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

    internal val glyphs: List<PlacedGlyph>
        field = mutableListOf<PlacedGlyph>()


    override fun measureContent(constraints: Constraints): Vector2 {
        glyphs.clear()

        val font = font ?: return Zero
        val fontInstance = fontManager.getFont(font) ?: return Zero

        var x = 0f
        val baseLine = -fontInstance.metrics.ascent * fontSize

        text.forEachCodePoint { codePoint ->
            val glyph = fontManager.getGlyph(font, codePoint)

            if (glyph.texture != null) {
                glyphs += PlacedGlyph(
                    texture = glyph.texture,
                    x = x + glyph.offset.x * fontSize,
                    y = baseLine + glyph.offset.y * fontSize,
                    width = glyph.size.x * fontSize,
                    height = glyph.size.y * fontSize,
                )
            }

            x += glyph.advance * fontSize
        }

        return Vector2(x, (fontInstance.metrics.descent - fontInstance.metrics.ascent) * fontSize)
    }

    internal fun glyphDrawQuad(glyph: PlacedGlyph) =
        groupTransform.transformRect(Rectangle(glyph.x, glyph.y, glyph.width, glyph.height))

    internal class PlacedGlyph(val texture: Texture, val x: Float, val y: Float, val width: Float, val height: Float)
}
