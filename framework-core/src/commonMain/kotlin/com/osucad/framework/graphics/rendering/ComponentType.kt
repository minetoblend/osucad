// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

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
