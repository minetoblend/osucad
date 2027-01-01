// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2027 Marvin Schürz

package com.osucad.framework.graphics.rendering.batching

import com.osucad.framework.math.Matrix

data class MaskingInfo(
    val matrix: Matrix,
    val width: Float,
    val height: Float,
    val radius: Float,
    val borderWidth: Float,
)
