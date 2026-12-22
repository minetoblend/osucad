// SPDX-License-Identifier: AGPL-3.0-only AND MIT
// SPDX-FileCopyrightText: 2026 Marvin Schürz
// SPDX-FileCopyrightText: 2024-present Johnson Chu
// Ported from alien-signals (github.com/stackblitz/alien-signals, commit 113f581);
// see ALIEN_SIGNALS_LICENSE in this directory

package com.osucad.framework.reactivity

import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

class Ref<T>(
    value: T
) : ReactiveNode(), ReadWriteProperty<Any?, T> {
    var currentValue: T = value
    var pendingValue: T = value

    var value: T
        get() {
            if (ReactiveFlags.Dirty in flags) {
                if (update()) {
                    val subs = this.subs
                    if (subs != null) {
                        shallowPropagate(subs)
                    }
                }
            }
            val sub = activeSub
            if (sub != null)
                link(this, sub, cycle)

            return currentValue
        }
        set(value) {
            val wasEqual = value == pendingValue
            pendingValue = value
            if (!wasEqual) {
                flags = ReactiveFlags.Mutable + ReactiveFlags.Dirty
                val subs = this.subs
                if (subs != null) {
                    propagate(subs, runDepth != 0)
                    if (batchDepth == 0)
                        flush()
                }
            }
        }

    override fun getValue(thisRef: Any?, property: KProperty<*>): T {
        return value
    }

    override fun setValue(thisRef: Any?, property: KProperty<*>, value: T) {
        this.value = value
    }

    override fun update(): Boolean {
        flags = ReactiveFlags.Mutable

        val didEqual = currentValue == pendingValue
        currentValue = pendingValue
        return !didEqual
    }
}