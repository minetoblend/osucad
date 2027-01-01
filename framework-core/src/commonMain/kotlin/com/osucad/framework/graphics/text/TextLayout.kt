// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2027 Marvin Schürz

package com.osucad.framework.graphics.text

import com.osucad.framework.graphics.layout.Alignment
import com.osucad.framework.graphics.text.SpriteText.PlacedGlyph
import com.osucad.framework.math.Color4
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

        private val notAtLineStart =
            "、。，．・：；！？）」』】〉》ー々…ぁぃぅぇぉっゃゅょァィゥェォッャュョ,.!?:;)".asCodePointSequence().toList()
        private val notAtLineEnd = "（「『【〈《(".asCodePointSequence().toList()

        fun create(
            fontManager: FontManager,
            spec: FontSpec?,
            fontSize: Float,
            text: CharSequence,
            alignment: Alignment,
            minWidth: Float,
            maxWidth: Float,
        ): TextLayout {
            val glyphs = mutableListOf<PlacedGlyph>()

            val lines = mutableListOf<Line>()
            var currentLine = Line()

            fun beginNewLine() {
                lines += currentLine
                currentLine = Line()
            }

            val spans = (text as? AnnotatedString)?.spans ?: emptyList()
            var spanIndex = 0
            var position = 0

            val defaultSpec = spec ?: spans.firstNotNullOfOrNull { it.style.font } ?: return Empty
            val defaultFont = fontManager.getFont(defaultSpec) ?: return Empty
            val defaultStyle = ResolvedStyle(defaultSpec, defaultFont, fontSize, Color4.White)

            text.forEachCodePoint { codePoint ->
                val start = position
                position += codePoint.size

                while (spanIndex < spans.size && spans[spanIndex].end <= start)
                    spanIndex++

                val spanStyle = spans.getOrNull(spanIndex)?.takeIf { start >= it.start }?.style

                val spanSpec = spanStyle?.font?.takeIf { fontManager.getFont(it) != null }
                val resolvedSpec = spanSpec ?: defaultSpec
                val font = fontManager.getFont(resolvedSpec) ?: defaultFont

                val style = ResolvedStyle(
                    spec = resolvedSpec,
                    font = font,
                    size = spanStyle?.size ?: fontSize,
                    color = spanStyle?.color ?: Color4.White,
                )

                if (codePoint == newLine) {
                    beginNewLine()
                    return@forEachCodePoint
                }

                val glyph = fontManager.getGlyph(resolvedSpec, codePoint)

                while (!currentLine.canFit(glyph, codePoint, style, maxWidth)) {
                    val lastWord = currentLine.removeLastWord(codePoint)
                    beginNewLine()
                    for (it in lastWord)
                        currentLine.add(it.codePoint, it.glyph, it.style)
                }

                currentLine.add(codePoint, glyph, style)
            }

            lines += currentLine

            val totalWidth = maxOf(lines.maxOf { it.nonWhiteSpaceWidth }, minWidth)

            var y = 0f
            for (line in lines) {
                if (line.isEmpty()) {
                    y += defaultStyle.lineHeight
                    continue
                }

                val baseLine = y - line.ascent

                val offset = alignment.offset((totalWidth - line.nonWhiteSpaceWidth))

                for ((val glyph, val x: Float, val style) in line.glyphs) {
                    if (glyph.texture == null) continue

                    glyphs += PlacedGlyph(
                        texture = glyph.texture,
                        x = offset + x + glyph.offset.x * style.size,
                        y = baseLine + glyph.offset.y * style.size,
                        width = glyph.size.x * style.size,
                        height = glyph.size.y * style.size,
                        color = style.color,
                    )
                }

                y += line.descent - line.ascent
            }

            val width = lines.maxOf { it.nonWhiteSpaceWidth }

            val size = Vector2(width, y)

            return TextLayout(glyphs, size)
        }

        private data class LineGlyph(
            val x: Float,
            val codePoint: CodePoint,
            val glyph: Glyph,
            val style: ResolvedStyle,
            val advance: Float,
            val ascent: Float,
            val descent: Float,
        ) {
            val rightEdge: Float get() = x + advance
        }

        private class Line {
            var width = 0f
                private set

            var nonWhiteSpaceWidth = 0f
                private set

            val glyphs: List<LineGlyph>
                field = mutableListOf()

            fun isEmpty() = glyphs.isEmpty() || glyphs.all { it.glyph.texture == null }

            val ascent: Float get() = if (glyphs.isEmpty()) 0f else glyphs.minOf { it.ascent }
            val descent: Float get() = if (glyphs.isEmpty()) 0f else glyphs.maxOf { it.descent }

            fun add(codePoint: CodePoint, glyph: Glyph, style: ResolvedStyle) {
                val kerning = kerningBefore(codePoint, style)

                glyphs += LineGlyph(
                    x = width + kerning,
                    codePoint = codePoint,
                    glyph = glyph,
                    style = style,
                    advance = glyph.advance * style.size,
                    ascent = style.ascent,
                    descent = style.descent,
                ).also {
                    width = it.rightEdge
                }

                if (glyph.texture != null)
                    nonWhiteSpaceWidth = width
            }

            fun canFit(glyph: Glyph, codePoint: CodePoint, style: ResolvedStyle, maxWidth: Float): Boolean {
                // whitespace takes up no space at the end of a line
                if (glyph.texture == null || glyphs.isEmpty()) return true

                val kerning = kerningBefore(codePoint, style)

                return width + kerning + glyph.advance * style.size <= maxWidth
            }

            fun removeLastWord(next: CodePoint): List<LineGlyph> {
                for (i in glyphs.size - 1 downTo 0) {
                    if (canBreakAfter(i, next)) {
                        val word = glyphs.subList(i + 1, glyphs.size)
                        val result = word.toList()
                        word.clear()

                        width = glyphs[i].rightEdge
                        recalculateNonWhiteSpaceWidth()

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

            private fun kerningBefore(codePoint: CodePoint, style: ResolvedStyle): Float {
                val previous = glyphs.lastOrNull() ?: return 0f
                if (previous.style.spec != style.spec || previous.style.size != style.size)
                    return 0f

                return style.font.getKerning(previous.codePoint, codePoint) * style.size
            }

            private fun recalculateNonWhiteSpaceWidth() {
                nonWhiteSpaceWidth = 0f

                for (i in glyphs.size - 1 downTo 0) {
                    if (glyphs[i].glyph.texture != null) {
                        nonWhiteSpaceWidth = glyphs[i].rightEdge
                        return
                    }
                }
            }

            private fun canBreakBetween(before: CodePoint, after: CodePoint) =
                (before.isJapanese() || after.isJapanese()) &&
                        after !in notAtLineStart &&
                        before !in notAtLineEnd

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

        private class ResolvedStyle(val spec: FontSpec, val font: FontInstance, val size: Float, val color: Color4) {
            val ascent get() = font.metrics.ascent * size
            val descent get() = font.metrics.descent * size

            val lineHeight get() = descent - ascent
        }
    }
}
