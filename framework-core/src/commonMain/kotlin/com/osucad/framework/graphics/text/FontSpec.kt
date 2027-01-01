// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.text

import kotlin.jvm.JvmInline

data class FontSpec(
    val family: String,
    val weight: FontWeight,
)

@JvmInline
value class FontWeight(val value: Int) {
    companion object {
        val Light = FontWeight(300)
        val Regular = FontWeight(400)
        val Medium = FontWeight(500)
        val SemiBold = FontWeight(600)
        val Bold = FontWeight(700)
    }
}
