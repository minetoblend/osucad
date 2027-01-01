// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2027 Marvin Schürz

package com.osucad.framework.graphics.text

import com.osucad.framework.graphics.layout.Alignment
import com.osucad.framework.graphics.rendering.textures.PixelBuffer
import com.osucad.framework.math.Color4
import com.osucad.framework.math.Vector2
import com.osucad.framework.utils.Option
import com.osucad.framework.utils.Some
import kotlin.math.roundToInt
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.text.unicode.CodePoint

class TextLayoutTest {
    private val spec = FontSpec("Test", FontWeight.Regular)
    private val boldSpec = FontSpec("Test", FontWeight.Bold)
    private val fontManager = FontManager(MonospaceFontLoader()).apply {
        loadFont(spec, ByteArray(0))
        loadFont(boldSpec, ByteArray(0))
    }

    @Test
    fun testSingleLine() {
        assertLines("Hello", maxWidth = 99f, "Hello")
        assertLines("Hello world", maxWidth = Float.POSITIVE_INFINITY, "Hello world")
    }

    @Test
    fun testEmptyTextHasOneLine() {
        assertLines("", maxWidth = 5f, "")
    }

    @Test
    fun testNewLineCharacters() {
        assertLines("a\nbc", maxWidth = 9f, "a", "bc")
        assertLines("a\n\nb", maxWidth = 9f, "a", "", "b")
        assertLines("a\n", maxWidth = 9f, "a", "")
    }

    @Test
    fun testWrapsAtSpaces() {
        assertLines("Hello world", maxWidth = 7f, "Hello", "world")
        assertLines("aa bb cc", maxWidth = 5f, "aa bb", "cc")
    }

    @Test
    fun testSpacesAtLineEndTakeNoSpace() {
        assertLines("Hello world", maxWidth = 5f, "Hello", "world")
        assertLines("a   b", maxWidth = 2f, "a", "b")
        assertEquals(Vector2(5f, 1f), layout("Hello  ", maxWidth = 9f).size)
    }

    @Test
    fun testBreaksInsideOfLongWords() {
        assertLines("abcdefgh", maxWidth = 3f, "abc", "def", "gh")
        assertLines(" longword", maxWidth = 4f, "", "long", "word")
    }

    @Test
    fun testWordThatFillsNextLineIsBrokenAgain() {
        // moving the word down only makes room for 2 characters, which isn't enough for the wide one
        assertLines("I abcdeW", maxWidth = 7f, "I", "abcde", "W")
    }

    @Test
    fun testAlwaysHasOneGlyphPerLine() {
        assertLines("abc", maxWidth = 0f, "a", "b", "c")
        assertLines("世界。", maxWidth = 1f, "世", "界", "。")
    }

    @Test
    fun testWrapsBetweenJapaneseCharacters() {
        assertLines("こんにちは世界", maxWidth = 5f, "こんにちは", "世界")
        assertLines("Hello世界", maxWidth = 6f, "Hello世", "界")
        assertLines("Hello世界", maxWidth = 5f, "Hello", "世界")
    }

    @Test
    fun testJapanesePunctuationStaysWithItsText() {
        assertLines("こん世界。", maxWidth = 4f, "こん世", "界。")
        assertLines("こんにちは、世界。", maxWidth = 5f, "こんにち", "は、世界。")
        assertLines("あい「世界」", maxWidth = 3f, "あい", "「世", "界」")
    }

    @Test
    fun testGlyphsScaleWithFontSize() {
        val layout = layout("ab cd", maxWidth = 40f, fontSize = 20f)

        assertEquals(Vector2(40f, 40f), layout.size)
        assertEquals(listOf(0f, 20f, 0f, 20f), layout.glyphs.map { it.x })
        assertEquals(listOf(0f, 0f, 20f, 20f), layout.glyphs.map { it.y })
    }

    @Test
    fun testEmptyLinesScaleWithFontSize() {
        assertEquals(Vector2(20f, 60f), layout("a\n\nb", maxWidth = 100f, fontSize = 20f).size)
        assertEquals(Vector2(0f, 20f), layout("", maxWidth = 100f, fontSize = 20f).size)
    }

    @Test
    fun testSpanOnlyAffectsItsOwnCharacters() {
        val text = annotatedString {
            append("ab")
            withStyle(SpanStyle(size = 2f)) { append("cd") }
            append("ef")
        }
        val layout = layout(text, maxWidth = 99f)

        assertEquals(listOf(1f, 1f, 2f, 2f, 1f, 1f), layout.glyphs.map { it.width })
        assertEquals(listOf(0f, 1f, 2f, 4f, 6f, 7f), layout.glyphs.map { it.x })
    }

    @Test
    fun testSpanAfterNewLineAndSurrogatePair() {
        val text = annotatedString {
            append("\n𠮟")
            withStyle(SpanStyle(size = 2f)) { append("b") }
        }

        assertEquals(listOf(1f, 2f), layout(text, maxWidth = 99f).glyphs.map { it.width })
    }

    @Test
    fun testMixedSizesShareBaseline() {
        val text = annotatedString {
            append("a")
            withStyle(SpanStyle(size = 3f)) { append("b") }
            append("\nc")
        }
        val layout = layout(text, maxWidth = 99f)

        // the test font has no descent, so the baseline is at the bottom of the glyphs
        assertEquals(listOf(3f, 3f, 4f), layout.glyphs.map { it.y + it.height })
        assertEquals(Vector2(4f, 4f), layout.size)
    }

    @Test
    fun testWrappedWordKeepsItsStyle() {
        val text = annotatedString {
            append("aa ")
            withStyle(SpanStyle(size = 2f)) { append("bbb") }
        }
        val layout = layout(text, maxWidth = 7f)

        assertEquals(listOf(1f, 1f, 2f, 2f, 2f), layout.glyphs.map { it.width })
        assertEquals(listOf(0f, 1f, 0f, 2f, 4f), layout.glyphs.map { it.x })
        assertEquals(Vector2(6f, 3f), layout.size)
    }

    @Test
    fun testFontOnlySetBySpan() {
        val text = annotatedString {
            withStyle(SpanStyle(font = spec)) { append("ab") }
            append("c")
        }

        assertEquals(3, layout(text, maxWidth = 99f, font = null).glyphs.size)
        assertEquals(0, layout("abc", maxWidth = 99f, font = null).glyphs.size)
    }

    @Test
    fun testSpanWithFontThatIsNotLoaded() {
        val text = annotatedString {
            append("a")
            withStyle(SpanStyle(font = FontSpec("Missing", FontWeight.Regular))) { append("b") }
        }

        assertEquals(2, layout(text, maxWidth = 99f).glyphs.size)
    }

    @Test
    fun testFontThatIsNotLoaded() {
        val layout = layout("Hello", maxWidth = 10f, font = FontSpec("Missing", FontWeight.Regular))

        assertEquals(Vector2.Zero, layout.size)
        assertEquals(0, layout.glyphs.size)
    }

    @Test
    fun testAlignsToWidestLine() {
        // the space after aaaa is at the end of its line, so it doesn't count
        fun positions(alignment: Alignment) =
            layout("aaaa bb", maxWidth = 5f, alignment = alignment).glyphs.map { it.x }

        assertEquals(listOf(0f, 1f, 2f, 3f, 0f, 1f), positions(Alignment.Start))
        assertEquals(listOf(0f, 1f, 2f, 3f, 1f, 2f), positions(Alignment.Center))
        assertEquals(listOf(0f, 1f, 2f, 3f, 2f, 3f), positions(Alignment.End))
    }

    @Test
    fun testAlignsToMinWidth() {
        fun positions(alignment: Alignment) =
            layout("aa", minWidth = 10f, maxWidth = 10f, alignment = alignment).glyphs.map { it.x }

        assertEquals(listOf(0f, 1f), positions(Alignment.Start))
        assertEquals(listOf(4f, 5f), positions(Alignment.Center))
        assertEquals(listOf(8f, 9f), positions(Alignment.End))
    }

    @Test
    fun testSpacesPastMinWidthDoNotAffectAlignment() {
        val layout = layout("aaaaa bb", minWidth = 5f, maxWidth = 5f, alignment = Alignment.End)

        assertEquals(listOf(0f, 1f, 2f, 3f, 4f, 3f, 4f), layout.glyphs.map { it.x })
    }

    @Test
    fun testKerningMovesGlyphsCloser() {
        val layout = layout("AVAb", maxWidth = 99f)

        assertEquals(listOf(0f, 0.5f, 1.5f, 2.5f), layout.glyphs.map { it.x })
        assertEquals(3.5f, layout.size.x)
    }

    @Test
    fun testKerningScalesWithFontSize() {
        val layout = layout("AV", maxWidth = 99f, fontSize = 20f)

        assertEquals(listOf(0f, 10f), layout.glyphs.map { it.x })
        assertEquals(30f, layout.size.x)
    }

    @Test
    fun testKerningIsIncludedWhenWrapping() {
        // only fits because the kerning makes it narrower
        assertEquals(Vector2(2.5f, 1f), layout("AVb", maxWidth = 2.5f).size)
        assertEquals(Vector2(1.5f, 2f), layout("AVb", maxWidth = 2.4f).size)
    }

    @Test
    fun testKerningAtLineBreaks() {
        // the word is added again on the next line
        assertEquals(listOf(0f, 0f, 0.5f), layout("a AV", maxWidth = 2f).glyphs.map { it.x })
        // the first glyph of a line has nothing to be moved closer to
        assertEquals(listOf(0f, 0f), layout("AV", maxWidth = 1f).glyphs.map { it.x })
        assertEquals(listOf(0f, 0f), layout("A\nV", maxWidth = 99f).glyphs.map { it.x })
    }

    @Test
    fun testNoKerningBetweenDifferentStyles() {
        for (style in listOf(SpanStyle(size = 2f), SpanStyle(font = boldSpec))) {
            val text = annotatedString {
                append("A")
                withStyle(style) { append("V") }
            }
            assertEquals(listOf(0f, 1f), layout(text, maxWidth = 99f).glyphs.map { it.x }, "$style")
        }
    }

    @Test
    fun testKerningBetweenDifferentColors() {
        val text = annotatedString {
            append("A")
            withStyle(SpanStyle(color = Color4.Black)) { append("V") }
        }

        assertEquals(listOf(0f, 0.5f), layout(text, maxWidth = 99f).glyphs.map { it.x })
    }

    private fun layout(
        text: CharSequence,
        maxWidth: Float,
        fontSize: Float = 1f,
        font: FontSpec? = spec,
        alignment: Alignment = Alignment.Start,
        minWidth: Float = 0f,
    ) = TextLayout.create(fontManager, font, fontSize, text, alignment, minWidth, maxWidth)

    private fun assertLines(text: String, maxWidth: Float, vararg expected: String) {
        val layout = layout(text, maxWidth)
        val visibleCharacters = text.filter { it != ' ' && it != '\n' }
        assertEquals(visibleCharacters.length, layout.glyphs.size, "amount of glyphs")

        val lines = List(layout.size.y.roundToInt()) { StringBuilder() }
        for ([i, glyph] in layout.glyphs.withIndex()) {
            val line = lines[glyph.y.roundToInt()]
            // spaces don't have a glyph, but they leave a gap
            while (line.sumOf { widthOf(it.code) } < glyph.x.roundToInt())
                line.append(' ')
            line.append(visibleCharacters[i])
        }

        assertEquals(expected.toList(), lines.map { it.toString() })
        assertEquals(expected.maxOf { line -> line.sumOf { widthOf(it.code) } }, layout.size.x.roundToInt(), "width")
    }

    /** Every character takes up 1em, except for W with 3em. Lines are 1em high. V is moved closer to an A before it. */
    private class MonospaceFontLoader : FontLoader {
        override fun loadFont(data: ByteArray, weight: FontWeight) = object : FontInstance {
            override val metrics = FontMetrics(top = -1f, ascent = -1f, descent = 0f, bottom = 0f, leading = 0f)

            override fun rasterizeGlyph(codePoint: CodePoint): Option<RasterizedGlyph> = Some(
                RasterizedGlyph(
                    pixels = if (codePoint.code == ' '.code) null else PixelBuffer(1, 1, ByteArray(4)),
                    size = Vector2(1f, 1f),
                    offset = Vector2(0f, -1f),
                    advance = widthOf(codePoint.code).toFloat(),
                ),
            )

            override fun getKerning(left: CodePoint, right: CodePoint) =
                if (left.code == 'A'.code && right.code == 'V'.code) -0.5f else 0f
        }
    }
}

private fun widthOf(codePoint: Int) = if (codePoint == 'W'.code) 3 else 1
