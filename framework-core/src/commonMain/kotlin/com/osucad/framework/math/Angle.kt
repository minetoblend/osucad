// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.math

import kotlin.jvm.JvmInline
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

private const val radiansToDegrees: Float = (180 / PI).toFloat()
private const val degreesToRadians: Float = (PI / 180).toFloat()

@JvmInline
value class Angle(
    private val radians: Float
) {
    val inRadians get() = radians
    val inDegrees get() = degreesToRadians

    fun cos(): Float = cos(radians)
    fun sin(): Float = sin(radians)
    fun tan(): Float = tan(radians)

    operator fun plus(angle: Angle): Angle = Angle(radians + angle.radians)
    operator fun minus(angle: Angle): Angle = Angle(radians - angle.radians)


    companion object {
        val Zero = Angle(0f)

        fun fromRadians(radians: Float): Angle = Angle(radians)
        fun fromDegrees(degrees: Float): Angle = Angle(degrees * degreesToRadians)
    }

    val degrees get() = radians * radiansToDegrees
}

val Float.radians get() = Angle.fromRadians(this)
val Float.degrees get() = Angle.fromDegrees(this)
val Int.radians get() = Angle.fromRadians(this.toFloat())
val Int.degrees get() = Angle.fromDegrees(this.toFloat())