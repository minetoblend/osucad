// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.rendering

import com.osucad.framework.events.Event
import com.osucad.framework.events.EventSource
import com.osucad.framework.utils.Disposable
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toPersistentList

class Attribute(
    val location: Int,
    val format: VertexFormat,
)

class VertexBufferLayout(
    val buffer: Buffer,
    val attributes: ImmutableList<Attribute>,
) {
    constructor(buffer: Buffer, vararg attributes: Attribute) : this(buffer, attributes.toImmutableList())

    init {
        require(buffer.usage == Vertex)
    }

    val stride: Int
    val offsets: ImmutableList<Int>

    init {
        val offsetsAndStride = attributes
            .runningFold(0) { acc, a -> acc + a.format.sizeBytes }
            .toImmutableList()

        stride = offsetsAndStride.last()
        offsets = offsetsAndStride.subList(0, attributes.size)
    }
}

enum class IndexBufferFormat {
    Uint16,
    Uint32,
}

class IndexBufferLayout(
    val buffer: Buffer,
    val format: IndexBufferFormat,
) {
    init {
        require(buffer.usage == Index)
    }
}

class Geometry(
    val layouts: ImmutableList<VertexBufferLayout>,
    val indexBuffer: IndexBufferLayout? = null,
) : Disposable {
    constructor(
        vararg layouts: VertexBufferLayout,
        indexBuffer: IndexBufferLayout? = null,
    ) : this(layouts.toPersistentList(), indexBuffer)

    val onDispose: EventSource<Geometry>
        field = Event()

    override var isDisposed = false
        private set

    override fun dispose() {
        if (isDisposed)
            return

        isDisposed = true

        onDispose(this)
        onDispose.removeAllListeners()

        for (layout in layouts)
            layout.buffer.dispose()

        indexBuffer?.buffer?.dispose()
    }
}
