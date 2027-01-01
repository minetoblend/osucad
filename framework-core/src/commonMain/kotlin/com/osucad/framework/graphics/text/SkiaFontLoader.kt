// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.text

import com.osucad.framework.graphics.rendering.textures.PixelBuffer
import com.osucad.framework.math.Vector2I
import com.osucad.framework.utils.None
import com.osucad.framework.utils.Option
import com.osucad.framework.utils.Some
import org.jetbrains.skia.*
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.text.unicode.CodePoint

private const val BASE_SIZE = 48f
private const val SDF_RADIUS = 8f
private const val SDF_PADDING = 8
private const val SCALE = 4

internal class SkiaFontLoader : FontLoader {
    override fun loadFont(data: ByteArray): FontInstance {
        val typeFace = FontMgr.default.makeFromData(Data.makeFromBytes(data)) ?: error("Failed to load font")

        val font = Font(typeFace, size = BASE_SIZE * SCALE).apply {
            isSubpixel = true
            hinting = NONE
        }

        return SkiaFontInstance(font)
    }
}

private class SkiaFontInstance(private val font: Font) : FontInstance {
    override fun rasterizeGlyph(codePoint: CodePoint): Option<RasterizedGlyph> {
        val glyph = font.getUTF32Glyph(codePoint.code)
        if (glyph == 0.toShort()) return None

        val [bounds] = font.getBounds([glyph])
        val [width] = font.getWidths([glyph])
        val advance = width / SCALE

        if (bounds.isEmpty) {
            return Some(
                RasterizedGlyph(
                    pixels = null,
                    size = Zero,
                    offset = Zero,
                    advance = advance / BASE_SIZE,
                ),
            )
        }

        val offset = Vector2I(
            floor(bounds.left / SCALE).toInt() - SDF_PADDING,
            floor(bounds.top / SCALE).toInt() - SDF_PADDING,
        )
        val size = Vector2I(
            ceil(bounds.right / SCALE).toInt() - offset.x + SDF_PADDING,
            ceil(bounds.bottom / SCALE).toInt() - offset.y + SDF_PADDING,
        )

        val bitmap = Bitmap()
        bitmap.allocPixels(ImageInfo(size.x * SCALE, size.y * SCALE, ColorType.ALPHA_8, ColorAlphaType.PREMUL))
        val canvas = Canvas(bitmap)

        val paint = Paint().apply { color = 0xFFFFFFFF.toInt() }

        return try {
            canvas.drawString(
                s = codePoint.toString(),
                x = -offset.x.toFloat() * SCALE,
                y = -offset.y.toFloat() * SCALE,
                font = font,
                paint = paint,
            )

            val sdf = generateSdf(
                checkNotNull(value = bitmap.readPixels()),
                size.x * SCALE,
                size.y * SCALE,
                radius = SDF_RADIUS * SCALE,
            )

            val pixels = downsample(
                sdf,
                size.x,
                size.y,
            )

            Some(
                RasterizedGlyph(
                    pixels = PixelBuffer(
                        width = size.x,
                        height = size.y,
                        buffer = ByteArray(pixels.size * 4) { pixels[it / 4] },
                    ),
                    size = size.toVector2() / BASE_SIZE,
                    offset = offset.toVector2() / BASE_SIZE,
                    advance = advance / BASE_SIZE,
                ),
            )
        } finally {
            canvas.close()
            bitmap.close()
            paint.close()
        }
    }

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

    private fun downsample(sdf: ByteArray, width: Int, height: Int): ByteArray {
        val stride = width * SCALE

        return ByteArray(width * height) { i ->
            val x = i % width * SCALE + SCALE / 2
            val y = i / width * SCALE + SCALE / 2

            fun value(x: Int, y: Int) = sdf[y * stride + x].toUByte().toInt()

            val sum = value(x - 1, y - 1) + value(x, y - 1) + value(x - 1, y) + value(x, y)
            (sum / 4f).roundToInt().toByte()
        }
    }
}
