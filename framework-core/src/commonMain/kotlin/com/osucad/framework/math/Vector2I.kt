package com.osucad.framework.math

data class Vector2I(
    val x: Int,
    val y: Int
) {
    companion object {
        val Zero = Vector2I(0, 0)
    }

    fun toVector2() = Vector2(x, y)
}