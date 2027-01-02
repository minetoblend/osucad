// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.rendering.textures

import com.osucad.framework.graphics.rendering.NativeBuffer
import com.osucad.framework.math.Color4
import com.osucad.framework.math.RectangleI
import com.osucad.framework.math.Vector2
import com.osucad.framework.math.Vector2I

class Texture(
    val source: TextureSource,
    frame: RectangleI? = null,
    val resolution: Float = 1f,
) {
    private val customFrame = frame

    val frame: RectangleI
        get() = customFrame ?: RectangleI(0, 0, source.width, source.height)

    companion object {
        val EMPTY = Texture(
            TextureSource.Buffer(1, 1, NativeBuffer(4)).apply {
                isDisposable = false
            },
        )

        val WHITE = Texture(
            TextureSource.Buffer(
                1, 1,
                NativeBuffer(4).apply {
                    setUInt(0, Color4.White.toAbgr())
                },
            ).apply {
                isDisposable = false
            },
        )
    }

    init {
        require(resolution > 0) { "Resolution must be greater than 0: $resolution" }
    }

    val displaySize: Vector2
        get() = Vector2(frame.width / resolution, frame.height / resolution)

    val sourceSize: Vector2I
        get() = source.size

    private var lastSourceSize: Vector2I = source.size

    var uvRect = computeUvRect()
        get() {
            if (lastSourceSize != source.size) {
                lastSourceSize = source.size
                field = computeUvRect()
            }

            return field
        }
        private set

    private fun computeUvRect() = frame.toRectangle() / sourceSize
}
