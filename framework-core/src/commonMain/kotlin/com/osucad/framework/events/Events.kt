// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.events

typealias EventListener<T> = (T) -> Unit

interface EventSource<out T> {
    operator fun plusAssign(listener: EventListener<T>)
    operator fun minusAssign(listener: EventListener<T>)
}

interface EventEmitter<in T> {
    operator fun invoke(event: T)
}

class Event<T> : EventSource<T>, EventEmitter<T> {
    private var listeners = listOf<EventListener<T>>()

    override fun plusAssign(listener: EventListener<T>) {
        listeners += listener
    }

    override fun minusAssign(listener: EventListener<T>) {
        listeners -= listener
    }

    override fun invoke(event: T) {
        val current = listeners

        for (i in current.indices)
            current[i].invoke(event)
    }

    fun removeAllListeners() {
        listeners = emptyList()
    }
}
