// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.text

import kotlin.text.unicode.CodePoint

// TODO: kerning
interface FontLoader {
    fun loadFont(data: ByteArray): FontInstance
}

interface FontInstance {
    fun rasterizeGlyph(codePoint: CodePoint): Glyph?

    val metrics: FontMetrics
}
