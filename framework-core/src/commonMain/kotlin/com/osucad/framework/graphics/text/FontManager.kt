// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.text

import kotlin.text.unicode.CodePoint
import kotlin.text.unicode.toCodePoint

class FontManager(private val loader: FontLoader) {
    companion object {
        val default by lazy { FontManager(SkiaFontLoader()) }
    }

    private val fonts = HashMap<FontSpec, FontInstance>()
    private val fallBacks = mutableListOf<FontSpec>()
    private val glyphCache = HashMap<GlyphKey, Glyph>()

    fun getFont(spec: FontSpec): FontInstance? = fonts[spec]

    fun loadFont(spec: FontSpec, bytes: ByteArray): FontInstance {
        return fonts.getOrPut(spec) {
            loader.loadFont(bytes).also {
                glyphCache.clear()
            }
        }
    }

    fun getGlyph(spec: FontSpec, codePoint: CodePoint): Glyph {
        val key = GlyphKey(spec, codePoint)
        return glyphCache.getOrPut(key) {
            resolveGlyph(spec, codePoint)
        }
    }

    private fun resolveGlyph(spec: FontSpec, codePoint: CodePoint): Glyph {
        return findGlyph(spec, codePoint)
            ?: findGlyph(spec, '□'.toCodePoint())
            ?: findGlyph(spec, '?'.toCodePoint())
            ?: Empty
    }

    private fun findGlyph(spec: FontSpec, codePoint: CodePoint): Glyph? {
        var glyph = fonts[spec]?.rasterizeGlyph(codePoint)
        if (glyph != null) return glyph

        for (fallback in fallBacks) {
            glyph = fonts[fallback]?.rasterizeGlyph(codePoint)
            if (glyph != null)
                return glyph
        }

        return null
    }

    fun addFallback(spec: FontSpec) {
        glyphCache.clear()
        if (spec !in fallBacks)
            fallBacks += spec
    }

    private data class GlyphKey(val font: FontSpec, val codePoint: CodePoint)
}
