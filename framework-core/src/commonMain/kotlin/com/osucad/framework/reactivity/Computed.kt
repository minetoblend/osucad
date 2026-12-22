// SPDX-License-Identifier: AGPL-3.0-only AND MIT
// SPDX-FileCopyrightText: 2026 Marvin Schürz
// SPDX-FileCopyrightText: 2024-present Johnson Chu
// Ported from alien-signals (github.com/stackblitz/alien-signals, commit 113f581);
// see ALIEN_SIGNALS_LICENSE in this directory

package com.osucad.framework.reactivity

import com.osucad.framework.reactivity.ReactiveFlags.Companion.Mutable
import kotlin.properties.ReadOnlyProperty
import kotlin.reflect.KProperty

fun <T> computed(getter: () -> T): Computed<T> = Computed { getter() }

fun <T> computedWithPrevious(getter: (T?) -> T): Computed<T> = Computed(getter)

class Computed<T>(
    private val getter: (T?) -> T
) : ReactiveNode(), ReadOnlyProperty<Any?, T> {
    private var _value: T? = null

    val value: T
        get() {
            val flags = this.flags
            val needsUpdate = when {
                Dirty in flags -> true
                Pending in flags -> checkDirty(deps!!, this).also { dirty ->
                    if (!dirty) this.flags = flags - Pending
                }

                else -> false
            }

            if (needsUpdate) {
                if (update()) {
                    val subs = this.subs
                    if (subs != null) {
                        shallowPropagate(subs)
                    }
                }
            } else if (flags == None) {
                this.flags = Mutable + RecursedCheck
                val prevSub = setActiveSub(this)
                try {
                    this._value = this.getter(null)
                } finally {
                    setActiveSub(prevSub)
                    this.flags -= RecursedCheck
                }
            }
            val sub = activeSub
            if (sub != null) {
                link(this, sub, cycle)
            }

            @Suppress("UNCHECKED_CAST")
            return _value as T
        }

    override fun update(): Boolean {
        if (HasChildEffect in flags) {
            var link = depsTail
            while (link != null) {
                val prev = link.prevDep
                val dep = link.dep
                if (dep !is Ref<*> && dep !is Computed<*>)
                    unlink(link, this)
                link = prev
            }
        }
        depsTail = null
        flags = Mutable + RecursedCheck
        val prevSub = setActiveSub(this)
        try {
            ++cycle
            val oldValue = _value
            _value = getter(oldValue)
            return oldValue != _value
        } finally {
            setActiveSub(prevSub)
            flags -= ReactiveFlags.RecursedCheck
            purgeDeps(this)
        }
    }

    override fun unwatched() {
        if (depsTail != null) {
            flags = Mutable + Dirty
            disposeAllDepsInReverse(this)
        }
    }

    override fun getValue(thisRef: Any?, property: KProperty<*>): T = value
}
