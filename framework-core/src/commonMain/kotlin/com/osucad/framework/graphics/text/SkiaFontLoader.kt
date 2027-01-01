// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.text

import com.osucad.framework.graphics.rendering.textures.PixelBuffer
import com.osucad.framework.math.Vector2
import com.osucad.framework.math.Vector2I
import com.osucad.framework.utils.None
import com.osucad.framework.utils.Option
import com.osucad.framework.utils.Some
import org.jetbrains.skia.*
import org.jetbrains.skia.impl.use
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.text.unicode.CodePoint
import kotlin.time.measureTimedValue

private const val BASE_SIZE = 48f
private const val SDF_RADIUS = 8f
private const val SDF_PADDING = 8
private const val SCALE = 4

internal class SkiaFontLoader : FontLoader {
    override fun loadFont(data: ByteArray, weight: FontWeight): FontInstance {
        val typeFace = FontMgr.default.makeFromData(Data.makeFromBytes(data)) ?: error("Failed to load font")

        val hasWeightAxis = typeFace.variationAxes?.any { it.tag == "wght" } == true

        val weighted = if (hasWeightAxis)
            typeFace.makeClone(FontVariation("wght", weight.value.toFloat()))
        else
            typeFace

        val font = Font(weighted, size = BASE_SIZE * SCALE).apply {
            isSubpixel = true
            hinting = NONE
        }

        return SkiaFontInstance(font)
    }
}

private class SkiaFontInstance(private val font: Font) : FontInstance {
    private val kerning by lazy { KerningTable.load(font) }

    override val metrics: FontMetrics = run {
        val metrics = font.metrics

        FontMetrics(
            top = metrics.top / BASE_SIZE / SCALE,
            ascent = metrics.ascent / BASE_SIZE / SCALE,
            descent = metrics.descent / BASE_SIZE / SCALE,
            bottom = metrics.bottom / BASE_SIZE / SCALE,
            leading = metrics.leading / BASE_SIZE / SCALE,
        )
    }

    override fun rasterizeGlyph(codePoint: CodePoint): Option<RasterizedGlyph> {
        val glyph = font.getUTF32Glyph(codePoint.code)
        if (glyph == 0.toShort()) return None

        val [bounds] = font.getBounds([glyph])
        val [width] = font.getWidths([glyph])
        val advance = width / SCALE

        if (bounds.isEmpty)
            return emptyGlyph(advance)

        val path = font.getPath(glyph) ?: return emptyGlyph(advance)

        val offset = Vector2I(
            floor(bounds.left / SCALE).toInt() - SDF_PADDING,
            floor(bounds.top / SCALE).toInt() - SDF_PADDING,
        )
        val size = Vector2I(
            ceil(bounds.right / SCALE).toInt() - offset.x + SDF_PADDING,
            ceil(bounds.bottom / SCALE).toInt() - offset.y + SDF_PADDING,
        )

        val contours = path.use { original ->
            val combined = Path.makeCombining(original, original, UNION)
            combined?.use { it.toContours(offset) } ?: original.toContours(offset)
        }

        val sdf = generateMsdf(contours, size.x, size.y, SDF_RADIUS)

        return Some(
            RasterizedGlyph(
                pixels = PixelBuffer(
                    width = size.x,
                    height = size.y,
                    buffer = sdf,
                ),
                size = size.toVector2() / BASE_SIZE,
                offset = offset.toVector2() / BASE_SIZE,
                advance = advance / BASE_SIZE,
            ),
        )
    }

    override fun getKerning(left: CodePoint, right: CodePoint): Float = kerning[left, right]

    private fun emptyGlyph(advance: Float) = Some(RasterizedGlyph(null, Zero, Zero, advance / BASE_SIZE))
}


private fun Path.toContours(offset: Vector2I): List<Contour> {
    val contours = mutableListOf<Contour>()

    val currentContour = mutableListOf<Edge>()

    fun Point.toVector2() = Vector2(x / SCALE - offset.x, y / SCALE - offset.y)

    fun endCurrentContour() {
        if (currentContour.isNotEmpty())
            contours += Contour(currentContour.toList())
        currentContour.clear()
    }

    for (segment in iterator(forceClose = true)) {
        segment ?: continue

        when (segment.verb) {
            MOVE -> endCurrentContour()

            LINE -> currentContour += Edge.Line(
                segment.p0!!.toVector2(),
                segment.p1!!.toVector2(),
            )

            QUAD -> currentContour += Edge.Quadratic(
                segment.p0!!.toVector2(),
                segment.p1!!.toVector2(),
                segment.p2!!.toVector2(),
            )

            CUBIC -> currentContour += Edge.Cubic(
                segment.p0!!.toVector2(),
                segment.p1!!.toVector2(),
                segment.p2!!.toVector2(),
                segment.p3!!.toVector2(),
            )

            CLOSE -> endCurrentContour()

            CONIC -> error("CONIC is not supported")

            DONE -> break
        }
    }

    endCurrentContour()

    return contours
}
