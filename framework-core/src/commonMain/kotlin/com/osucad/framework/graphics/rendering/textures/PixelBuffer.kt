// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2027 Marvin Schürz

package com.osucad.framework.graphics.rendering.textures

class PixelBuffer(
    val width: Int,
    val height: Int,
    val buffer: ByteArray,
) {
    init {
        require(buffer.size == width * height * 4) { "Incorrectly sized pixels array (${buffer.size} vs $width * $height * 4)" }
    }
}
