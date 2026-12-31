// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.text

import com.osucad.framework.graphics.rendering.NativeBuffer
import com.osucad.framework.graphics.rendering.textures.Texture
import com.osucad.framework.graphics.rendering.textures.TextureSource
import com.osucad.framework.math.Vector2I
import org.jetbrains.skia.*
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.text.unicode.CodePoint

private const val BASE_SIZE = 100f

internal class SkiaFontLoader : FontLoader {
    override fun loadFont(data: ByteArray): FontInstance {
        val typeFace = FontMgr.default.makeFromData(Data.makeFromBytes(data)) ?: error("Failed to load font")

        val font = Font(typeFace, size = BASE_SIZE).apply {
            isSubpixel = true
        }

        return SkiaFontInstance(font)
    }
}

private class SkiaFontInstance(private val font: Font) : FontInstance {
    override fun rasterizeGlyph(codePoint: CodePoint): Glyph? {
        val glyph = font.getUTF32Glyph(codePoint.code)
        if (glyph == 0.toShort()) return null

        val [bounds] = font.getBounds([glyph])
        val [advance] = font.getWidths([glyph])

        if (bounds.isEmpty) {
            return Glyph(
                texture = null,
                size = Zero,
                offset = Zero,
                advance = advance / BASE_SIZE,
            )
        }

        val offset = Vector2I(
            floor(bounds.left).toInt() - 1,
            floor(bounds.top).toInt() - 1,
        )
        val size = Vector2I(
            ceil(bounds.right).toInt() + 1 - offset.x,
            ceil(bounds.bottom).toInt() + 1 - offset.y,
        )

        val bitmap = Bitmap()
        bitmap.allocPixels(ImageInfo(size.x, size.y, ColorType.RGBA_8888, ColorAlphaType.PREMUL))
        val canvas = Canvas(bitmap)

        canvas.drawString(
            s = codePoint.toString(),
            x = -offset.x.toFloat(),
            y = -offset.y.toFloat(),
            font = font,
            paint = Paint().apply {
                color = 0xFFFFFFFF.toInt()
            },
        )

        val pixels = checkNotNull(bitmap.readPixels())
        val buffer = NativeBuffer(pixels.size)
        for (i in pixels.indices)
            buffer.setByte(i, pixels[i])

        val texture = Texture(TextureSource.Buffer(size.x, size.y, buffer))

        return Glyph(
            texture = texture,
            size = size.toVector2() / BASE_SIZE,
            offset = offset.toVector2() / BASE_SIZE,
            advance = advance / BASE_SIZE,
        )
    }

    override val metrics: FontMetrics = run {
        val metrics = font.metrics

        FontMetrics(
            top = metrics.top / BASE_SIZE,
            ascent = metrics.ascent / BASE_SIZE,
            descent = metrics.descent / BASE_SIZE,
            bottom = metrics.bottom / BASE_SIZE,
            leading = metrics.leading / BASE_SIZE,
        )
    }
}
