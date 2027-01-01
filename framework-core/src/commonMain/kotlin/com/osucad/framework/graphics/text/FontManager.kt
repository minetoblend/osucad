// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.text

import com.osucad.framework.graphics.rendering.textures.TextureAtlas
import com.osucad.framework.utils.None
import com.osucad.framework.utils.Option
import com.osucad.framework.utils.ifSome
import com.osucad.framework.utils.map
import kotlin.text.unicode.CodePoint
import kotlin.text.unicode.forEachCodePoint
import kotlin.text.unicode.toCodePoint

open class FontManager(private val loader: FontLoader) {
    companion object Default : FontManager(SkiaFontLoader())

    private val textureAtlas = TextureAtlas()

    private val fonts = HashMap<FontSpec, FontInstance>()
    private val fallBacks = mutableListOf<FontSpec>()
    private val rawGlyphCache = HashMap<GlyphKey, Option<Glyph>>()
    private val resolvedGlyphCache = HashMap<GlyphKey, Glyph>()

    // not the entire ascii range, but let's just ignore that :)
    private val ascii = (' '..'~').joinToString("")

    fun getFont(spec: FontSpec): FontInstance? = fonts[spec]

    fun loadFont(spec: FontSpec, bytes: ByteArray, preloadAscii: Boolean = false): FontInstance {
        val existing = fonts[spec]
        if (existing != null) return existing

        val font = loader.loadFont(bytes, spec.weight)
        fonts[spec] = font

        resolvedGlyphCache.clear()
        if (preloadAscii)
            preload(spec, ascii)

        return font
    }

    fun getGlyph(spec: FontSpec, codePoint: CodePoint): Glyph {
        val key = GlyphKey(spec, codePoint)
        return resolvedGlyphCache.getOrPut(key) {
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
        loadGlyph(spec, codePoint).ifSome { return it }

        for (fallback in fallBacks)
            loadGlyph(fallback, codePoint).ifSome { return it }

        return null
    }

    private fun loadGlyph(spec: FontSpec, codePoint: CodePoint): Option<Glyph> {
        val font = fonts[spec] ?: return None

        return rawGlyphCache.getOrPut(GlyphKey(spec, codePoint)) {
            font.rasterizeGlyph(codePoint)
                .map { (val pixels, val size, val offset, val advance) ->
                    Glyph(
                        texture = pixels?.let { textureAtlas.add(it) },
                        size = size,
                        offset = offset,
                        advance = advance,
                    )
                }
        }
    }

    fun addFallback(spec: FontSpec) {
        resolvedGlyphCache.clear()
        if (spec !in fallBacks)
            fallBacks += spec
    }

    private data class GlyphKey(val font: FontSpec, val codePoint: CodePoint)

    fun preload(spec: FontSpec, characters: String) {
        characters.forEachCodePoint {
            loadGlyph(spec, it)
        }
    }
}
