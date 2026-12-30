// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.math

data class Vector4(
    val x: Float,
    val y: Float,
    val z: Float,
    val w: Float,
) {
    companion object {
        val Zero = Vector4(0f, 0f, 0f, 0f)
    }
}
