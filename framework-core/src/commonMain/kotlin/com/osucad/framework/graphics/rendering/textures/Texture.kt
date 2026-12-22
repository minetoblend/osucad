package com.osucad.framework.graphics.rendering.textures

import com.osucad.framework.math.RectangleI
import com.osucad.framework.math.Vector2
import com.osucad.framework.math.Vector2I

class Texture(
    val source: TextureSource,
    val frame: RectangleI = RectangleI(0, 0, source.width, source.height),
    val resolution: Float = 1f,
) {
    companion object;

    init {
        require(resolution > 0) { "Resolution must be greater than 0: $resolution" }
    }

    val displaySize = Vector2(frame.width / resolution, frame.height / resolution)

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