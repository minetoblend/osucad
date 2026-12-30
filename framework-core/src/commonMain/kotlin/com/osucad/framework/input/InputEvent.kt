// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.input

abstract class InputEvent {
    var isConsumed = false
        private set

    protected var propagationStopped = false
        private set

    open fun consume() {
        isConsumed = true
        propagationStopped = true
    }

    fun stopPropagation() {
        propagationStopped = true
    }

    open val shouldStopPropagation: Boolean get() = propagationStopped

    internal fun copyFlags(other: InputEvent) {
        if (other.isConsumed) isConsumed = true
        if (other.propagationStopped) propagationStopped = true
    }
}
