// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.math

data class Matrix4(
    var m00: Float = 1f,
    var m01: Float = 0f,
    var m02: Float = 0f,
    var m03: Float = 0f,
    var m10: Float = 0f,
    var m11: Float = 1f,
    var m12: Float = 0f,
    var m13: Float = 0f,
    var m20: Float = 0f,
    var m21: Float = 0f,
    var m22: Float = 1f,
    var m23: Float = 0f,
    var m30: Float = 0f,
    var m31: Float = 0f,
    var m32: Float = 0f,
    var m33: Float = 1f,
) {
    companion object {
        val Identity: Matrix4 get() = Matrix4()
    }
}
