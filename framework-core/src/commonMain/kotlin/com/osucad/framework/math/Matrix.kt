// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.math

import kotlin.math.cos
import kotlin.math.sin

/**
 * Mutable 2D affine transform. Maps a point `(x, y)` to:
 * ```
 * x' = a·x + c·y + tx
 * y' = b·x + d·y + ty
 * ```
 * Field names follow PixiJS / the canvas API.
 *
 * All mutating methods modify this instance in place and return `this` for chaining,
 * so hot paths (e.g. per-frame world transforms) don't allocate.
 *
 * [translate], [scale], [rotate] and [shear] are applied *after* the existing transform (in parent space).
 *
 * Since fields are mutable, don't use instances as map keys or in sets.
 */
data class Matrix(
    var a: Float = 1f,
    var b: Float = 0f,
    var c: Float = 0f,
    var d: Float = 1f,
    var tx: Float = 0f,
    var ty: Float = 0f,
) {
    companion object {
        /** Returns a **new** identity matrix on every access. */
        val Identity get() = Matrix()
    }

    /** Resets this matrix to an identity matrix. */
    fun identity(): Matrix = apply {
        a = 1f
        b = 0f
        c = 0f
        d = 1f
        tx = 0f
        ty = 0f
    }

    /** Translates by ([dx], [dy]), applied after the existing transform. */
    fun translate(dx: Float, dy: Float): Matrix = apply {
        tx += dx
        ty += dy
    }

    /** Translates by [v], applied after the existing transform. */
    fun translate(v: Vector2): Matrix = translate(v.x, v.y)

    /** Scales uniformly by [scale] around the origin, applied after the existing transform. */
    fun scale(scale: Float): Matrix = apply {
        a *= scale
        b *= scale
        c *= scale
        d *= scale
        tx *= scale
        ty *= scale
    }

    /** Scales by ([x], [y]) around the origin, applied after the existing transform. */
    fun scale(x: Float, y: Float): Matrix = apply {
        a *= x
        b *= y
        c *= x
        d *= y
        tx *= x
        ty *= y
    }

    /** Scales by [v] around the origin, applied after the existing transform. */
    fun scale(v: Vector2): Matrix = scale(v.x, v.y)

    /**
     * Rotates by [angle] around the origin, applied after the existing transform.
     * With y pointing down (screen space), positive angles rotate clockwise.
     */
    fun rotate(angle: Angle): Matrix = apply {
        val cs = angle.cos()
        val sn = angle.sin()

        val a1 = cs * a - sn * b
        val b1 = sn * a + cs * b
        val c1 = cs * c - sn * d
        val d1 = sn * c + cs * d
        val tx1 = cs * tx - sn * ty
        val ty1 = sn * tx + cs * ty

        a = a1
        b = b1
        c = c1
        d = d1
        tx = tx1
        ty = ty1
    }

    /**
     * Shears by factors ([kx], [ky]), applied after the existing transform:
     * `x' = x + kx·y`, `y' = y + ky·x`.
     */
    fun shear(kx: Float, ky: Float): Matrix = apply {
        val a0 = a
        val c0 = c
        val tx0 = tx

        a = a0 + kx * b
        b = ky * a0 + b
        c = c0 + kx * d
        d = ky * c0 + d
        tx = tx0 + kx * ty
        ty = ky * tx0 + ty
    }

    /** Shears by factors [v], applied after the existing transform. See [shear]. */
    fun shear(v: Vector2): Matrix = shear(v.x, v.y)

    /** Shears by angles, equivalent to `shear(tan(angleX), tan(angleY))`. */
    fun shear(angleX: Angle, angleY: Angle): Matrix = shear(angleX.tan(), angleY.tan())

    /**
     * `this = this × m`: [m] is applied *before* this matrix.
     * Use for child transforms: `world.copyFrom(parentWorld).append(local)`.
     */
    fun append(m: Matrix): Matrix = apply {
        // read m first so that `m.append(m)` works
        val ma = m.a
        val mb = m.b
        val mc = m.c
        val md = m.d
        val mtx = m.tx
        val mty = m.ty
        val a0 = a
        val b0 = b
        val c0 = c
        val d0 = d

        a = a0 * ma + c0 * mb
        b = b0 * ma + d0 * mb
        c = a0 * mc + c0 * md
        d = b0 * mc + d0 * md
        tx = a0 * mtx + c0 * mty + tx
        ty = b0 * mtx + d0 * mty + ty
    }

    /**
     * `this = m × this`: [m] is applied *after* this matrix,
     * same convention as [translate], [scale] and [rotate].
     */
    fun prepend(m: Matrix): Matrix = apply {
        val ma = m.a
        val mb = m.b
        val mc = m.c
        val md = m.d
        val mtx = m.tx
        val mty = m.ty
        val a0 = a
        val b0 = b
        val c0 = c
        val d0 = d
        val tx0 = tx
        val ty0 = ty

        a = ma * a0 + mc * b0
        b = mb * a0 + md * b0
        c = ma * c0 + mc * d0
        d = mb * c0 + md * d0
        tx = ma * tx0 + mc * ty0 + mtx
        ty = mb * tx0 + md * ty0 + mty
    }

    /** Determinant of the linear part. 0 means the matrix is not invertible. */
    val determinant: Float get() = a * d - b * c

    fun setTransform(
        x: Float,
        y: Float,
        pivotX: Float,
        pivotY: Float,
        scaleX: Float,
        scaleY: Float,
        rotation: Angle,
        skewX: Float,
        skewY: Float
    ): Matrix = apply {
        a = cos(rotation.inRadians + skewY) * scaleX
        b = sin(rotation.inRadians + skewY) * scaleX
        c = -sin(rotation.inRadians - skewX) * scaleY
        d = cos(rotation.inRadians - skewX) * scaleY

        tx = x - ((pivotX * a) + (pivotY * c))
        ty = y - ((pivotX * b) + (pivotY * d))
    }

    /**
     * Inverts in place. If [determinant] is 0 (e.g. a drawable scaled to 0),
     * the result contains Infinity/NaN, so check it first where that matters.
     */
    fun invert(): Matrix = apply {
        val a0 = a
        val b0 = b
        val c0 = c
        val d0 = d
        val tx0 = tx
        val ty0 = ty
        val invDet = 1f / (a0 * d0 - b0 * c0)

        a = d0 * invDet
        b = -b0 * invDet
        c = -c0 * invDet
        d = a0 * invDet
        tx = (c0 * ty0 - d0 * tx0) * invDet
        ty = (b0 * tx0 - a0 * ty0) * invDet
    }

    /** Transforms the point ([x], [y]) by this matrix. Allocates a new [Vector2]. */
    fun transformPoint(x: Float, y: Float): Vector2 =
        Vector2(a * x + c * y + tx, b * x + d * y + ty)

    /** Transforms [v] by this matrix. Allocates a new [Vector2]. */
    fun transformPoint(v: Vector2): Vector2 = transformPoint(v.x, v.y)

    /** Transforms the point ([x], [y]) by the inverse of this matrix. Allocates a new [Vector2]. */
    fun transformPointInverse(x: Float, y: Float): Vector2 {
        val det = a * d - b * c
        val dx = x - tx
        val dy = y - ty

        return Vector2(
            (d * dx - c * dy) / det,
            (-b * dx + a * dy) / det,
        )
    }

    /** Transforms [v] by the inverse of this matrix. Allocates a new [Vector2]. */
    fun transformPointInverse(v: Vector2): Vector2 = transformPointInverse(v.x, v.y)

    /** Copies all values from [other] into this matrix. Returns `this`. */
    fun copyFrom(other: Matrix): Matrix = apply {
        a = other.a
        b = other.b
        c = other.c
        d = other.d
        tx = other.tx
        ty = other.ty
    }

    /** Copies all values of this matrix into [other]. Returns [other], not `this`. */
    fun copyTo(other: Matrix): Matrix = other.also {
        it.a = a
        it.b = b
        it.c = c
        it.d = d
        it.tx = tx
        it.ty = ty
    }
}
