// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2027 Marvin Schürz

package com.osucad.framework.graphics.text

import org.jetbrains.skia.Font
import org.jetbrains.skia.FontFeature
import org.jetbrains.skia.impl.use
import org.jetbrains.skia.shaper.Shaper
import org.jetbrains.skia.shaper.ShapingOptions
import kotlin.math.abs
import kotlin.text.unicode.CodePoint

private const val FIRST = '!'
private const val LAST = '~'
private const val COUNT = LAST - FIRST + 1

/** How much closer together (negative) or further apart each pair of ascii characters is, in em units. */
internal class KerningTable private constructor(private val values: FloatArray?) {
    operator fun get(left: CodePoint, right: CodePoint): Float {
        if (values == null || left.code !in FIRST.code..LAST.code || right.code !in FIRST.code..LAST.code)
            return 0f

        return values[indexOf(left.code.toChar(), right.code.toChar())]
    }

    companion object {
        private val Empty = KerningTable(null)

        /**
         * Skia can only tell us the kerning by shaping a text, which takes several milliseconds no matter how short
         * it is. So this shapes a single text that contains all pairs.
         */
        fun load(font: Font): KerningTable {
            val characters = (FIRST..LAST).filter { font.getUTF32Glyph(it.code) != 0.toShort() }
            if (characters.isEmpty())
                return Empty

            // the space keeps the pairs from affecting each other
            val text = buildString {
                for (left in characters) {
                    for (right in characters)
                        append(left).append(right).append(' ')
                }
            }

            val positions = Shaper.makeShapeDontWrapOrReorder().use { shaper ->
                shaper.shapeLine(text, font, shapingOptions).use { line ->
                    // characters were combined or split up, so we can't tell which position belongs to which one
                    if (line.glyphs.size != text.length)
                        return Empty

                    line.positions
                }
            }

            val advances = font.getWidths(font.getStringGlyphs(characters.joinToString("")))
            val values = FloatArray(COUNT * COUNT)
            var glyph = 0

            for ([i, left] in characters.withIndex()) {
                for (right in characters) {
                    // positions consist of x and y
                    val distance = positions[(glyph + 1) * 2] - positions[glyph * 2]
                    val kerning = (distance - advances[i]) / font.size

                    if (abs(kerning) > ROUNDING_ERROR)
                        values[indexOf(left, right)] = kerning

                    glyph += 3
                }
            }

            return KerningTable(values)
        }

        private fun indexOf(left: Char, right: Char) = (left - FIRST) * COUNT + (right - FIRST)
    }
}

/** The text is very long, so the positions at its end aren't exact anymore. */
private const val ROUNDING_ERROR = 0.002f

private val shapingOptions = ShapingOptions.DEFAULT.withFeatures(
    arrayOf(FontFeature("liga", false), FontFeature("clig", false), FontFeature("calt", false)),
)
