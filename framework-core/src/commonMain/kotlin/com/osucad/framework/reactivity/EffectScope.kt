// SPDX-License-Identifier: AGPL-3.0-only AND MIT
// SPDX-FileCopyrightText: 2026 Marvin Schürz
// SPDX-FileCopyrightText: 2024-present Johnson Chu
// Ported from alien-signals (github.com/stackblitz/alien-signals, commit 113f581);
// see ALIEN_SIGNALS_LICENSE in this directory

package com.osucad.framework.reactivity

import com.osucad.framework.utils.Disposable
import com.osucad.framework.utils.throwIfDisposed
import kotlin.coroutines.AbstractCoroutineContextElement
import kotlin.coroutines.Continuation
import kotlin.coroutines.ContinuationInterceptor
import kotlin.coroutines.CoroutineContext

fun effectScope(block: () -> Unit): EffectScope {
    return EffectScope().also { it.run(block) }
}

class EffectScope(
    detached: Boolean = false
) : ReactiveNode(flags = Mutable), Disposable, CoroutineContext.Element {
    companion object Key : CoroutineContext.Key<EffectScope>

    override val key: CoroutineContext.Key<*>
        get() = Key

    init {
        if (!detached) {
            activeSub?.let { parent ->
                link(this, parent, 0)
            }
        }
    }

    inline fun <T> run(crossinline block: () -> T): T {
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
        flags = None
        disposeAllDepsInReverse(this)
        val sub = this.subs
        if (sub != null)
            unlink(sub)
    }
}

fun onScopeDispose(block: CleanupFn) {
    effectWithCleanup { block }
}

inline fun <T> untracked(crossinline block: () -> T): T {
    val sub = setActiveSub(null)
    return try {
        block()
    } finally {
        setActiveSub(sub)
    }
}

internal class EffectScopeInterceptor(
    private val delegate: ContinuationInterceptor?,
) : AbstractCoroutineContextElement(ContinuationInterceptor), ContinuationInterceptor {
    override fun <T> interceptContinuation(continuation: Continuation<T>): Continuation<T> {
        val scoped = Continuation(continuation.context) { result ->
            val scope = continuation.context[EffectScope]
            if (scope == null || scope.isDisposed)
                continuation.resumeWith(result)
            else
                scope.run { continuation.resumeWith(result) }
        }
        return delegate?.interceptContinuation(scoped) ?: scoped
    }

    override fun releaseInterceptedContinuation(continuation: Continuation<*>) {
        delegate?.releaseInterceptedContinuation(continuation)
    }
}
