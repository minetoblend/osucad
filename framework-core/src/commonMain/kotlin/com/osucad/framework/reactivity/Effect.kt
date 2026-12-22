// SPDX-License-Identifier: AGPL-3.0-only AND MIT
// SPDX-FileCopyrightText: 2026 Marvin Schürz
// SPDX-FileCopyrightText: 2024-present Johnson Chu
// Ported from alien-signals (github.com/stackblitz/alien-signals, commit 113f581);
// see ALIEN_SIGNALS_LICENSE in this directory

package com.osucad.framework.reactivity

import com.osucad.framework.reactivity.ReactiveFlags.Companion.Watching
import com.osucad.framework.utils.Disposable

typealias CleanupFn = () -> Unit

fun effect(fn: () -> Unit) = Effect { fn(); null }

fun effectWithCleanup(fn: () -> CleanupFn) = Effect(fn)

class Effect(
    val fn: () -> CleanupFn?
) : ReactiveNode(
    flags = Watching + RecursedCheck
), Disposable {
    private var cleanup: CleanupFn? = null

    init {
        val prevSub = setActiveSub(this)
        if (prevSub != null) {
            link(this, prevSub, 0)
            prevSub.flags += HasChildEffect
        }
        try {
            runDepth++
            cleanup = fn()
        } finally {
            --runDepth
            setActiveSub(prevSub)
            flags -= RecursedCheck
        }
    }

    override fun schedule() {
        val insertIndex = queued.size
        val firstInsertedIndex = insertIndex

        var effect = this as Effect?

        while (effect != null) {
            queued += effect
            effect.flags -= Watching
            effect = effect.subs?.sub as? Effect
            if (effect == null || Watching !in effect.flags)
                break
        }

        queued.subList(firstInsertedIndex, queued.size).reverse()
    }

    override fun unwatched() = dispose()

    fun run() {
        val flags = flags
        if (
            ReactiveFlags.Dirty in flags ||
            (ReactiveFlags.Pending in flags && checkDirty(deps!!, this))
        ) {
            if (HasChildEffect in flags) {
                var link = this.depsTail
                while (link != null) {
                    val prev = link.prevDep
                    val dep = link.dep
                    if (dep !is Ref<*> && dep !is Computed<*>)
                        unlink(link, this)

                    link = prev
                }
            }
            if (this.cleanup != null) {
                runCleanup()
                if (this.flags == None)
                    return
            }
            this.depsTail = null
            this.flags = Watching + RecursedCheck
            val prevSub = setActiveSub(this)
            try {
                ++cycle
                ++runDepth
                this.cleanup = this.fn()
            } finally {
                --runDepth
                setActiveSub(prevSub)
                this.flags -= RecursedCheck
                purgeDeps(this)
            }
        } else if (this.deps != null) {
            this.flags = Watching + (flags and HasChildEffect)
        }
    }

    override var isDisposed = false
        private set

    override fun dispose() {
        if (isDisposed)
            return

        isDisposed = true
        flags = None
        disposeAllDepsInReverse(this)
        if (cleanup != null)
            runCleanup()
        subs?.let { unlink(it) }
    }

    private fun runCleanup() {
        val cleanup = cleanup!!
        this.cleanup = null
        val prevSub = activeSub
        setActiveSub(null)
        try {
            cleanup()
        } finally {
            setActiveSub(prevSub)
        }
    }
}