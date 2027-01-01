// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2027 Marvin Schürz

package com.osucad.framework.graphics.text

import com.osucad.framework.graphics.text.SpriteText.PlacedGlyph
import com.osucad.framework.math.Vector2
import com.osucad.framework.math.Vector2.Companion.Zero
import kotlin.text.unicode.CodePoint
import kotlin.text.unicode.asCodePointSequence
import kotlin.text.unicode.forEachCodePoint
import kotlin.text.unicode.toCodePoint

/** The result of laying out a text: where each glyph goes, and how much space they take up together. */
internal class TextLayout(
    val glyphs: List<PlacedGlyph>,
    val size: Vector2,
) {
    companion object {
        val Empty = TextLayout(emptyList(), Zero)

        private val newLine = '\n'.toCodePoint()

        private val notAtLineStart = "、。，．・：；！？）」』】〉》ー々…ぁぃぅぇぉっゃゅょァィゥェォッャュョ,.!?:;)".asCodePointSequence().toList()
        private val notAtLineEnd = "（「『【〈《(".asCodePointSequence().toList()

        fun create(
            fontManager: FontManager,
            spec: FontSpec?,
            fontSize: Float,
            text: String,
            maxWidth: Float,
        ): TextLayout {
            val glyphs = mutableListOf<PlacedGlyph>()

            spec ?: return Empty
            val font = fontManager.getFont(spec) ?: return Empty

            val lineHeight = (font.metrics.descent - font.metrics.ascent) * fontSize

            val lines = mutableListOf<Line>()
            var currentLine = Line()

            fun beginNewLine() {
                lines += currentLine
                currentLine = Line()
            }

            text.forEachCodePoint { codePoint ->
                if (codePoint == newLine) {
                    beginNewLine()
                    return@forEachCodePoint
                }

                val glyph = fontManager.getGlyph(spec, codePoint)

                while (!currentLine.canFit(glyph, fontSize, maxWidth)) {
                    val lastWord = currentLine.removeLastWord(codePoint, fontSize)
                    beginNewLine()
                    for (it in lastWord)
                        currentLine.add(it.codePoint, it.glyph, fontSize)
                }

                currentLine.add(codePoint, glyph, fontSize)
            }

            lines += currentLine

            var baseLine = -font.metrics.ascent * fontSize
            for (line in lines) {
                for ((val glyph, val x: Float) in line.glyphs) {
                    if (glyph.texture == null) continue

                    glyphs += PlacedGlyph(
                        texture = glyph.texture,
                        x = x + glyph.offset.x * fontSize,
                        y = baseLine + glyph.offset.y * fontSize,
                        width = glyph.size.x * fontSize,
                        height = glyph.size.y * fontSize,
                    )
                }

                baseLine += lineHeight
            }

            val width = lines.maxOf { it.nonWhiteSpaceWidth }

            val size = Vector2(width, lineHeight * lines.size)

            return TextLayout(glyphs, size)
        }

        private data class LineGlyph(val x: Float, val codePoint: CodePoint, val glyph: Glyph)

        private class Line {
            var width = 0f
                private set

            var nonWhiteSpaceWidth = 0f
                private set

            val glyphs: List<LineGlyph>
                field = mutableListOf()

            fun add(codePoint: CodePoint, glyph: Glyph, fontSize: Float) {
                glyphs += LineGlyph(width, codePoint, glyph)
                width += glyph.advance * fontSize

                if (glyph.texture != null)
                    nonWhiteSpaceWidth = width
            }

            fun canFit(glyph: Glyph, fontSize: Float, maxWidth: Float): Boolean {
                // whitespace takes up no space at the end of a line
                if (glyph.texture == null || glyphs.isEmpty()) return true

                return width + glyph.advance * fontSize <= maxWidth
            }

            fun removeLastWord(next: CodePoint, fontSize: Float): List<LineGlyph> {
                for (i in glyphs.size - 1 downTo 0) {
                    if (canBreakAfter(i, next)) {
                        val word = glyphs.subList(i + 1, glyphs.size)
                        val result = word.toList()
                        word.clear()

                        width = glyphs[i].rightEdge(fontSize)
                        recalculateNonWhiteSpaceWidth(fontSize)

                        return result
                    }
                }
                return emptyList()
            }


            private fun canBreakAfter(index: Int, next: CodePoint): Boolean {
                val before = glyphs[index]
                if (before.glyph.texture == null)
                    return true

                val after = glyphs.getOrNull(index + 1)?.codePoint ?: next
                return canBreakBetween(before.codePoint, after)
            }

            private fun recalculateNonWhiteSpaceWidth(fontSize: Float) {
                nonWhiteSpaceWidth = 0f

                for (i in glyphs.size - 1 downTo 0) {
                    if (glyphs[i].glyph.texture != null) {
                        nonWhiteSpaceWidth = glyphs[i].rightEdge(fontSize)
                        return
                    }
                }
            }

            private fun canBreakBetween(before: CodePoint, after: CodePoint) =
                (before.isJapanese() || after.isJapanese()) &&
                        after !in notAtLineStart &&
                        before !in notAtLineEnd

            private fun LineGlyph.rightEdge(fontSize: Float) = x + glyph.advance * fontSize

            private fun CodePoint.isJapanese() = when (code) {
                in 0x3000..0x30FF,   // punctuation, hiragana, katakana
                in 0x31F0..0x31FF,   // small katakana
                in 0x3400..0x9FFF,   // kanji
                in 0xF900..0xFAFF,   // compatibility kanji
                in 0xFF00..0xFFEF,   // full-width characters, like ！ and Ａ
                in 0x20000..0x3FFFF, // rare kanji
                    -> true

                else -> false
            }
        }
    }
}
