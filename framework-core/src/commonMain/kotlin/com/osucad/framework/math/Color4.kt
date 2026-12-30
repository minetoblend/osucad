// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.math

import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt


/** An RGBA color with components in the 0–1 range. */
data class Color4(val r: Float, val g: Float, val b: Float, val a: Float) {
    /** Constructs from 0–255 byte components. */
    constructor(r: Int, g: Int, b: Int, a: Int) : this(r / 255f, g / 255f, b / 255f, a / 255f)

    /** A copy with alpha multiplied by [scalar], clamped to 1. */
    fun multiplyAlpha(scalar: Float): Color4 {
        require(scalar >= 0f) { "multiplyAlpha scalar must be non-negative (was $scalar)." }
        return Color4(r, g, b, min(1f, a * scalar))
    }

    /** A copy with [alpha] (0–1, clamped) as the new alpha. */
    fun opacity(alpha: Float): Color4 = Color4(r, g, b, alpha.coerceIn(0f, 1f))

    /** A copy with each component clamped to 0–1. */
    fun clamped(): Color4 = Color4(r.coerceIn(0f, 1f), g.coerceIn(0f, 1f), b.coerceIn(0f, 1f), a.coerceIn(0f, 1f))

    /** A lightened copy (rgb scaled up by [amount]), clamped. */
    fun lighten(amount: Float): Color4 {
        val scalar = max(1f, 1f + amount)
        return Color4(r * scalar, g * scalar, b * scalar, a).clamped()
    }

    /** A darkened copy (rgb scaled down by [amount]), clamped. */
    fun darken(amount: Float): Color4 {
        val scalar = max(1f, 1f + amount)
        return Color4(r / scalar, g / scalar, b / scalar, a).clamped()
    }

    /** Componentwise multiply. */
    operator fun times(other: Color4): Color4 = Color4(r * other.r, g * other.g, b * other.b, a * other.a)

    /** Componentwise add, clamped to 1. */
    operator fun plus(other: Color4): Color4 =
        Color4(min(1f, r + other.r), min(1f, g + other.g), min(1f, b + other.b), min(1f, a + other.a))

    /** Componentwise subtract, clamped to 0. */
    operator fun minus(other: Color4): Color4 =
        Color4(max(0f, r - other.r), max(0f, g - other.g), max(0f, b - other.b), max(0f, a - other.a))

    /** Scale all components by [scalar] (non-negative), clamped to 1. */
    operator fun times(scalar: Float): Color4 {
        require(scalar >= 0f) { "Color4 scalar must be non-negative (was $scalar)." }
        return Color4(min(1f, r * scalar), min(1f, g * scalar), min(1f, b * scalar), min(1f, a * scalar))
    }

    /** Divide all components by [scalar] (positive), clamped to 1. */
    operator fun div(scalar: Float): Color4 {
        require(scalar > 0f) { "Color4 divisor must be positive (was $scalar)." }
        return this * (1f / scalar)
    }

    /** sRGB→linear on the chromatic components; alpha unchanged. */
    fun toLinear(): Color4 = Color4(sRgbToLinear(r), sRgbToLinear(g), sRgbToLinear(b), a)

    /** linear→sRGB on the chromatic components; alpha unchanged. */
    fun toSRGB(): Color4 = Color4(linearToSRgb(r), linearToSRgb(g), linearToSRgb(b), a)

    /** Packs to a 32-bit RGBA integer. */
    fun toRgba(): UInt =
        (byteOf(r) shl 24) or (byteOf(g) shl 16) or (byteOf(b) shl 8) or byteOf(a)

    /** Packs to a 32-bit ARGB integer. */
    fun toArgb(): UInt =
        (byteOf(a) shl 24) or (byteOf(r) shl 16) or (byteOf(g) shl 8) or byteOf(b)

    /** Packs to a 32-bit ABGR integer. */
    fun toAbgr(): UInt =
        (byteOf(a) shl 24) or (byteOf(b) shl 16) or (byteOf(g) shl 8) or byteOf(r)

    /** A hex string (`#RRGGBB`, or `#RRGGBBAA` when translucent or [alwaysOutputAlpha]). */
    fun toHex(alwaysOutputAlpha: Boolean = false): String {
        val rh = hex2(r)
        val gh = hex2(g)
        val bh = hex2(b)
        val ah = hex2(a)
        return if (!alwaysOutputAlpha && byteOf(a) == 255u) "#$rh$gh$bh" else "#$rh$gh$bh$ah"
    }

    fun toVector4(): Vector4 = Vector4(r, g, b, a)

    fun premultiplied() = Color4(r * a, g * a, b * a, a)

    companion object {
        /** All components are in the 0–1 range; [hue] wraps and the rest are clamped. */
        fun fromHsv(hue: Float, saturation: Float, value: Float, alpha: Float = 1f): Color4 {
            val h = hue.mod(1f)
            val s = saturation.coerceIn(0f, 1f)
            val v = value.coerceIn(0f, 1f)

            val sector = (h * 6f).toInt()
            val offset = h * 6f - sector
            val p = v * (1f - s)
            val q = v * (1f - offset * s)
            val t = v * (1f - (1f - offset) * s)

            return when (sector) {
                1 -> Color4(q, v, p, alpha)
                2 -> Color4(p, v, t, alpha)
                3 -> Color4(p, q, v, alpha)
                4 -> Color4(t, p, v, alpha)
                5 -> Color4(v, p, q, alpha)
                else -> Color4(v, t, p, alpha)
            }
        }

        private const val GAMMA = 2.4

        private fun sRgbToLinear(c: Float): Float = srgbToLinear(c)

        private fun linearToSRgb(c: Float): Float =
            if (c == 1f) 1f else if (c < 0.0031308f) 12.92f * c else (1.055f * c.toDouble().pow(1.0 / GAMMA)
                .toFloat() - 0.055f)

        private fun byteOf(component: Float): UInt = (min(1f, component) * 255f).roundToInt().toUInt()

        private fun hex2(component: Float): String =
            byteOf(component).toString(16).padStart(2, '0').uppercase()

        /** A [Color4] from a 32-bit RGBA integer. */
        fun fromRgba(rgba: UInt): Color4 = Color4(
            ((rgba shr 24) and 0xFFu).toInt(),
            ((rgba shr 16) and 0xFFu).toInt(),
            ((rgba shr 8) and 0xFFu).toInt(),
            (rgba and 0xFFu).toInt(),
        )

        /** A [Color4] from a 32-bit ARGB integer. */
        fun fromArgb(argb: UInt): Color4 = Color4(
            ((argb shr 16) and 0xFFu).toInt(),
            ((argb shr 8) and 0xFFu).toInt(),
            (argb and 0xFFu).toInt(),
            ((argb shr 24) and 0xFFu).toInt(),
        )

        /** A [Color4] from a 24-bit RGB hex integer (e.g. `0xFF8800`), fully opaque. */
        fun fromRgb(rgb: Int): Color4 = Color4((rgb shr 16) and 0xFF, (rgb shr 8) and 0xFF, rgb and 0xFF, 255)

        /** A [Color4] from a 24-bit RGB hex integer with the given [alpha] (0–1, clamped). */
        fun fromRgb(rgb: Int, alpha: Float): Color4 = fromRgb(rgb).opacity(alpha)

        /**
         * Parses a hex color (`RGB`/`RGBA`/`RRGGBB`/`RRGGBBAA`, optional leading `#`), or null if invalid.
         */
        fun tryParseHex(hex: String): Color4? {
            val s = if (hex.startsWith("#")) hex.substring(1) else hex
            return try {
                when (s.length) {
                    3 -> Color4(nibble(s, 0) * 17, nibble(s, 1) * 17, nibble(s, 2) * 17, 255)
                    4 -> Color4(nibble(s, 0) * 17, nibble(s, 1) * 17, nibble(s, 2) * 17, nibble(s, 3) * 17)
                    6 -> Color4(byteAt(s, 0), byteAt(s, 2), byteAt(s, 4), 255)
                    8 -> Color4(byteAt(s, 0), byteAt(s, 2), byteAt(s, 4), byteAt(s, 6))
                    else -> null
                }
            } catch (e: NumberFormatException) {
                null
            }
        }

        /** Parses a hex color; throws [IllegalArgumentException] if invalid. */
        fun fromHex(hex: String): Color4 =
            tryParseHex(hex) ?: throw IllegalArgumentException("$hex is not a valid color hex string.")

        private fun nibble(s: String, i: Int): Int = s.substring(i, i + 1).toInt(16)
        private fun byteAt(s: String, i: Int): Int = s.substring(i, i + 2).toInt(16)

        val Transparent: Color4 = Color4(255, 255, 255, 0)
        val White: Color4 = Color4(255, 255, 255, 255)
        val Black: Color4 = Color4(0, 0, 0, 255)
        val Red: Color4 = Color4(255, 0, 0, 255)

        val AliceBlue: Color4 = Color4(240, 248, 255, 255)
        val AntiqueWhite: Color4 = Color4(250, 235, 215, 255)
        val Aqua: Color4 = Color4(0, 255, 255, 255)
        val Aquamarine: Color4 = Color4(127, 255, 212, 255)
        val Azure: Color4 = Color4(240, 255, 255, 255)
        val Beige: Color4 = Color4(245, 245, 220, 255)
        val Bisque: Color4 = Color4(255, 228, 196, 255)
        val BlanchedAlmond: Color4 = Color4(255, 235, 205, 255)
        val Blue: Color4 = Color4(0, 0, 255, 255)
        val BlueViolet: Color4 = Color4(138, 43, 226, 255)
        val Brown: Color4 = Color4(165, 42, 42, 255)
        val BurlyWood: Color4 = Color4(222, 184, 135, 255)
        val CadetBlue: Color4 = Color4(95, 158, 160, 255)
        val Chartreuse: Color4 = Color4(127, 255, 0, 255)
        val Chocolate: Color4 = Color4(210, 105, 30, 255)
        val Coral: Color4 = Color4(255, 127, 80, 255)
        val CornflowerBlue: Color4 = Color4(100, 149, 237, 255)
        val Cornsilk: Color4 = Color4(255, 248, 220, 255)
        val Crimson: Color4 = Color4(220, 20, 60, 255)
        val Cyan: Color4 = Color4(0, 255, 255, 255)
        val DarkBlue: Color4 = Color4(0, 0, 139, 255)
        val DarkCyan: Color4 = Color4(0, 139, 139, 255)
        val DarkGoldenrod: Color4 = Color4(184, 134, 11, 255)
        val DarkGray: Color4 = Color4(169, 169, 169, 255)
        val DarkGreen: Color4 = Color4(0, 100, 0, 255)
        val DarkKhaki: Color4 = Color4(189, 183, 107, 255)
        val DarkMagenta: Color4 = Color4(139, 0, 139, 255)
        val DarkOliveGreen: Color4 = Color4(85, 107, 47, 255)
        val DarkOrange: Color4 = Color4(255, 140, 0, 255)
        val DarkOrchid: Color4 = Color4(153, 50, 204, 255)
        val DarkRed: Color4 = Color4(139, 0, 0, 255)
        val DarkSalmon: Color4 = Color4(233, 150, 122, 255)
        val DarkSeaGreen: Color4 = Color4(143, 188, 139, 255)
        val DarkSlateBlue: Color4 = Color4(72, 61, 139, 255)
        val DarkSlateGray: Color4 = Color4(47, 79, 79, 255)
        val DarkTurquoise: Color4 = Color4(0, 206, 209, 255)
        val DarkViolet: Color4 = Color4(148, 0, 211, 255)
        val DeepPink: Color4 = Color4(255, 20, 147, 255)
        val DeepSkyBlue: Color4 = Color4(0, 191, 255, 255)
        val DimGray: Color4 = Color4(105, 105, 105, 255)
        val DodgerBlue: Color4 = Color4(30, 144, 255, 255)
        val Firebrick: Color4 = Color4(178, 34, 34, 255)
        val FloralWhite: Color4 = Color4(255, 250, 240, 255)
        val ForestGreen: Color4 = Color4(34, 139, 34, 255)
        val Fuchsia: Color4 = Color4(255, 0, 255, 255)
        val Gainsboro: Color4 = Color4(220, 220, 220, 255)
        val GhostWhite: Color4 = Color4(248, 248, 255, 255)
        val Gold: Color4 = Color4(255, 215, 0, 255)
        val Goldenrod: Color4 = Color4(218, 165, 32, 255)
        val Gray: Color4 = Color4(128, 128, 128, 255)
        val Green: Color4 = Color4(0, 128, 0, 255)
        val GreenYellow: Color4 = Color4(173, 255, 47, 255)
        val Honeydew: Color4 = Color4(240, 255, 240, 255)
        val HotPink: Color4 = Color4(255, 105, 180, 255)
        val IndianRed: Color4 = Color4(205, 92, 92, 255)
        val Indigo: Color4 = Color4(75, 0, 130, 255)
        val Ivory: Color4 = Color4(255, 255, 240, 255)
        val Khaki: Color4 = Color4(240, 230, 140, 255)
        val Lavender: Color4 = Color4(230, 230, 250, 255)
        val LavenderBlush: Color4 = Color4(255, 240, 245, 255)
        val LawnGreen: Color4 = Color4(124, 252, 0, 255)
        val LemonChiffon: Color4 = Color4(255, 250, 205, 255)
        val LightBlue: Color4 = Color4(173, 216, 230, 255)
        val LightCoral: Color4 = Color4(240, 128, 128, 255)
        val LightCyan: Color4 = Color4(224, 255, 255, 255)
        val LightGoldenrodYellow: Color4 = Color4(250, 250, 210, 255)
        val LightGreen: Color4 = Color4(144, 238, 144, 255)
        val LightGray: Color4 = Color4(211, 211, 211, 255)
        val LightPink: Color4 = Color4(255, 182, 193, 255)
        val LightSalmon: Color4 = Color4(255, 160, 122, 255)
        val LightSeaGreen: Color4 = Color4(32, 178, 170, 255)
        val LightSkyBlue: Color4 = Color4(135, 206, 250, 255)
        val LightSlateGray: Color4 = Color4(119, 136, 153, 255)
        val LightSteelBlue: Color4 = Color4(176, 196, 222, 255)
        val LightYellow: Color4 = Color4(255, 255, 224, 255)
        val Lime: Color4 = Color4(0, 255, 0, 255)
        val LimeGreen: Color4 = Color4(50, 205, 50, 255)
        val Linen: Color4 = Color4(250, 240, 230, 255)
        val Magenta: Color4 = Color4(255, 0, 255, 255)
        val Maroon: Color4 = Color4(128, 0, 0, 255)
        val MediumAquamarine: Color4 = Color4(102, 205, 170, 255)
        val MediumBlue: Color4 = Color4(0, 0, 205, 255)
        val MediumOrchid: Color4 = Color4(186, 85, 211, 255)
        val MediumPurple: Color4 = Color4(147, 112, 219, 255)
        val MediumSeaGreen: Color4 = Color4(60, 179, 113, 255)
        val MediumSlateBlue: Color4 = Color4(123, 104, 238, 255)
        val MediumSpringGreen: Color4 = Color4(0, 250, 154, 255)
        val MediumTurquoise: Color4 = Color4(72, 209, 204, 255)
        val MediumVioletRed: Color4 = Color4(199, 21, 133, 255)
        val MidnightBlue: Color4 = Color4(25, 25, 112, 255)
        val MintCream: Color4 = Color4(245, 255, 250, 255)
        val MistyRose: Color4 = Color4(255, 228, 225, 255)
        val Moccasin: Color4 = Color4(255, 228, 181, 255)
        val NavajoWhite: Color4 = Color4(255, 222, 173, 255)
        val Navy: Color4 = Color4(0, 0, 128, 255)
        val OldLace: Color4 = Color4(253, 245, 230, 255)
        val Olive: Color4 = Color4(128, 128, 0, 255)
        val OliveDrab: Color4 = Color4(107, 142, 35, 255)
        val Orange: Color4 = Color4(255, 165, 0, 255)
        val OrangeRed: Color4 = Color4(255, 69, 0, 255)
        val Orchid: Color4 = Color4(218, 112, 214, 255)
        val PaleGoldenrod: Color4 = Color4(238, 232, 170, 255)
        val PaleGreen: Color4 = Color4(152, 251, 152, 255)
        val PaleTurquoise: Color4 = Color4(175, 238, 238, 255)
        val PaleVioletRed: Color4 = Color4(219, 112, 147, 255)
        val PapayaWhip: Color4 = Color4(255, 239, 213, 255)
        val PeachPuff: Color4 = Color4(255, 218, 185, 255)
        val Peru: Color4 = Color4(205, 133, 63, 255)
        val Pink: Color4 = Color4(255, 192, 203, 255)
        val Plum: Color4 = Color4(221, 160, 221, 255)
        val PowderBlue: Color4 = Color4(176, 224, 230, 255)
        val Purple: Color4 = Color4(128, 0, 128, 255)
        val RosyBrown: Color4 = Color4(188, 143, 143, 255)
        val RoyalBlue: Color4 = Color4(65, 105, 225, 255)
        val SaddleBrown: Color4 = Color4(139, 69, 19, 255)
        val Salmon: Color4 = Color4(250, 128, 114, 255)
        val SandyBrown: Color4 = Color4(244, 164, 96, 255)
        val SeaGreen: Color4 = Color4(46, 139, 87, 255)
        val SeaShell: Color4 = Color4(255, 245, 238, 255)
        val Sienna: Color4 = Color4(160, 82, 45, 255)
        val Silver: Color4 = Color4(192, 192, 192, 255)
        val SkyBlue: Color4 = Color4(135, 206, 235, 255)
        val SlateBlue: Color4 = Color4(106, 90, 205, 255)
        val SlateGray: Color4 = Color4(112, 128, 144, 255)
        val Snow: Color4 = Color4(255, 250, 250, 255)
        val SpringGreen: Color4 = Color4(0, 255, 127, 255)
        val SteelBlue: Color4 = Color4(70, 130, 180, 255)
        val Tan: Color4 = Color4(210, 180, 140, 255)
        val Teal: Color4 = Color4(0, 128, 128, 255)
        val Thistle: Color4 = Color4(216, 191, 216, 255)
        val Tomato: Color4 = Color4(255, 99, 71, 255)
        val Turquoise: Color4 = Color4(64, 224, 208, 255)
        val Violet: Color4 = Color4(238, 130, 238, 255)
        val Wheat: Color4 = Color4(245, 222, 179, 255)
        val WhiteSmoke: Color4 = Color4(245, 245, 245, 255)
        val Yellow: Color4 = Color4(255, 255, 0, 255)
        val YellowGreen: Color4 = Color4(154, 205, 50, 255)

        /**
         * Interpolates two sRGB [Color4]s in linear (gamma-correct) RGB space.
         * See https://blog.johnnovak.net/2016/09/21/what-every-coder-should-know-about-gamma/#gradients.
         */
        fun interpolate(a: Color4, b: Color4, t: Float): Color4 {
            val aLinear = a.toLinear()
            val bLinear = b.toLinear()

            return Color4(
                aLinear.r + t * (bLinear.r - aLinear.r),
                aLinear.g + t * (bLinear.g - aLinear.g),
                aLinear.b + t * (bLinear.b - aLinear.b),
                aLinear.a + t * (bLinear.a - aLinear.a),
            ).toSRGB()
        }
    }
}

/**
 * The gamma segment is served from an interpolated lookup table: this runs per color component per
 * vertex, and `pow` is a slow software implementation on wasm.
 */
fun srgbToLinear(c: Float): Float {
    if (c <= 0.04045f) return c / 12.92f
    if (c >= 1f) {
        return if (c == 1f) 1f else srgbGammaToLinear(c)
    }
    val scaled = c * SRGB_LUT_SIZE
    val i = scaled.toInt()
    val fraction = scaled - i
    return srgbToLinearLut[i] + (srgbToLinearLut[i + 1] - srgbToLinearLut[i]) * fraction
}

private fun srgbGammaToLinear(c: Float): Float = ((c + 0.055f) / 1.055f).toDouble().pow(2.4).toFloat()

private const val SRGB_LUT_SIZE = 1024

private val srgbToLinearLut = FloatArray(SRGB_LUT_SIZE + 1) { i ->
    val c = i / SRGB_LUT_SIZE.toFloat()
    if (c <= 0.04045f) c / 12.92f else srgbGammaToLinear(c)
}
