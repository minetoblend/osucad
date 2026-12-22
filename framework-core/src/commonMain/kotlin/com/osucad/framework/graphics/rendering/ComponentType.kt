package com.osucad.framework.graphics.rendering

enum class ComponentType(
    val normalized: Boolean = false,
    /** whether a shader treats this as an integer */
    val isInteger: Boolean = false,
) {
    Float,
    Unorm(normalized = true),
    Snorm(normalized = true),
    Uint(isInteger = true),
    Sint(isInteger = true),
}