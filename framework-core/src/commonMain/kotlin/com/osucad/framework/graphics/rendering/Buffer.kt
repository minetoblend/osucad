// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

@file:OptIn(ExperimentalContracts::class)

package com.osucad.framework.graphics.rendering

import com.osucad.framework.events.Event
import com.osucad.framework.events.EventSource
import com.osucad.framework.utils.Disposable
import com.osucad.framework.utils.throwIfDisposed
import kotlin.contracts.ExperimentalContracts
import kotlin.contracts.InvocationKind
import kotlin.contracts.contract

enum class BufferUsage {
    Vertex,
    Index,
    Uniform,
}

class Buffer(
    val data: NativeBuffer,
    val usage: BufferUsage,
    val isStatic: Boolean = false,
) : Disposable {
    val byteSize: Int get() = data.byteSize

    var version = 0
        private set

    fun invalidate() {
        version++
    }

    inline fun <T> update(
        block: NativeBuffer.() -> T,
    ): T {
        contract {
            callsInPlace(block, InvocationKind.EXACTLY_ONCE)
        }
        throwIfDisposed()

        return try {
            data.block()
        } finally {
            invalidate()
        }
    }

    fun resize(size: Int) {
        data.resize(size)
        invalidate()
    }

    val onDispose: EventSource<Buffer>
        field = Event<Buffer>()

    override var isDisposed = false
        private set

    override fun dispose() {
        if (isDisposed)
            return

        isDisposed = true
        onDispose(this)
        onDispose.removeAllListeners()
    }
}
