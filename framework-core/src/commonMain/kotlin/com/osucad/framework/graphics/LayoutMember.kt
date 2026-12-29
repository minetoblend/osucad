// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics

open class LayoutMember(
    private val mask: Invalidation,
) {
    var isValid = false
        private set

    internal var next: LayoutMember? = null

    internal var parent: Drawable? = null

    fun invalidate(invalidation: Invalidation): Boolean {
        if (!isValid) return false

        if (mask.hasAny(invalidation)) {
            isValid = false
            return true
        }

        return false
    }

    fun validate() {
        isValid = true
    }
}

class LayoutValue<T>(
    mask: Invalidation,
) : LayoutMember(mask) {
    private var _value: T? = null

    var value: T
        get() {
            check(isValid) { "Cannot access the value of an invalid LayoutValue" }

            @Suppress("UNCHECKED_CAST")
            return _value as T
        }
        set(value) {
            _value = value
            validate()
        }
}

inline fun <T> LayoutValue<T>.compute(block: () -> T): T {
    if (!isValid)
        value = block()

    return value

}

inline fun LayoutMember.validate(block: () -> Unit) {
    if (!isValid) {
        block()
        validate()
    }
}

internal inline fun LayoutMember?.forEach(block: (LayoutMember) -> Unit) {
    var current = this
    while (current != null) {
        block(current)
        current = current.next
    }
}