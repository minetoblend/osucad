// SPDX-License-Identifier: AGPL-3.0-only AND MIT
// SPDX-FileCopyrightText: 2026 Marvin Schürz
// SPDX-FileCopyrightText: 2024-present Johnson Chu
// Ported from alien-signals (github.com/stackblitz/alien-signals, commit 113f581);
// see ALIEN_SIGNALS_LICENSE in this directory

package com.osucad.framework.reactivity

import com.osucad.framework.utils.Disposable
import com.osucad.framework.utils.throwIfDisposed

fun effectScope(block: () -> Unit): EffectScope {
    return EffectScope().also { it.run(block) }
}

class EffectScope : ReactiveNode(flags = Mutable), Disposable {
    init {
        activeSub?.let { parent ->
            link(this, parent, 0)
        }
    }

    inline fun <T> run(block: () -> T): T {
        throwIfDisposed()
        val prevSub = setActiveSub(this)
        return try {
            block()
        } finally {
            setActiveSub(prevSub)
        }
    }

    override fun unwatched() = dispose()

    override var isDisposed = false
        private set

    override fun dispose() {
        if (isDisposed)
            return

        isDisposed = true
        flags = ReactiveFlags.None
        disposeAllDepsInReverse(this)
        val sub = this.subs
        if (sub != null)
            unlink(sub)
    }
}
