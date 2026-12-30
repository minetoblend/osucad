// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.utils

import com.osucad.framework.events.Event
import com.osucad.framework.events.EventSource

interface DisposableScope : Disposable {
    val onDispose: EventSource<Unit>
}

fun disposableScope(): DisposableScope = DisposableScopeImpl()

private class DisposableScopeImpl : DisposableScope {
    override var isDisposed = false
        private set

    override val onDispose: EventSource<Unit>
        field = Event()

    override fun dispose() {
        if (isDisposed) return

        isDisposed = true
        onDispose(Unit)
        onDispose.removeAllListeners()
    }
}
