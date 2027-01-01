// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.utils

/**
 * Iterates over a list using its index instead of an iterator.
 * Useful if you want to avoid allocating an iterator
 * and do not care about concurrent modifications of the list.
 */
inline fun <T> List<T>.fastForEach(action: (T) -> Unit) {
    var i = 0
    while (i < size) {
        action(get(i))
        i++
    }
}


inline fun <T> List<T>.fastForEachReverse(action: (T) -> Unit) {
    var i = size - 1
    while (i >= 0) {
        action(get(i))
        i--
    }
}
