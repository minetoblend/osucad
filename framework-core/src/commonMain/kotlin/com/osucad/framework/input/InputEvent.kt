// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.input

abstract class InputEvent {
    var isConsumed = false
        private set

    fun consume() {
        isConsumed = true
    }

    open val shouldStop: Boolean get() = isConsumed
}