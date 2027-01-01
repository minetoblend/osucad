// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.text

import com.osucad.framework.graphics.rendering.textures.PixelBuffer
import com.osucad.framework.math.Vector2
import com.osucad.framework.utils.Option
import kotlin.text.unicode.CodePoint

interface FontLoader {
    fun loadFont(data: ByteArray, weight: FontWeight): FontInstance
}

interface FontInstance {
    val metrics: FontMetrics

    fun rasterizeGlyph(codePoint: CodePoint): Option<RasterizedGlyph>

    fun getKerning(left: CodePoint, right: CodePoint): Float
}

data class RasterizedGlyph(
    val pixels: PixelBuffer?,
    val size: Vector2,
    val offset: Vector2,
    val advance: Float,
)

