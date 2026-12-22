// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.webgl

import com.osucad.framework.graphics.rendering.Buffer
import com.osucad.framework.graphics.rendering.BufferUsage
import com.osucad.framework.utils.Disposable
import com.osucad.framework.utils.throwIfDisposed
import web.gl.ARRAY_BUFFER
import web.gl.DYNAMIC_DRAW
import web.gl.ELEMENT_ARRAY_BUFFER
import web.gl.STATIC_DRAW
import web.gl.UNIFORM_BUFFER
import web.gl.WebGL2RenderingContext
import web.gl.WebGLBuffer
import kotlin.collections.iterator

class GlBufferSystem(
    private val gl: WebGL2RenderingContext,
) : Disposable {
    private class BufferState(
        val buffer: WebGLBuffer,
        var version: Int,
        var size: Int,
    )

    private val glBuffers = HashMap<Buffer, BufferState>()

    fun bind(
        buffer: Buffer,
    ) {
        throwIfDisposed()
        buffer.throwIfDisposed()

        val glBuffer = glBuffers.getOrPut(buffer) {
            BufferState(
                buffer = gl.createBuffer(),
                version = -1,
                size = 0,
            ).also {
                buffer.onDispose += ::onBufferDisposed
            }
        }

        gl.bindBuffer(buffer.glTarget, glBuffer.buffer)

        if (glBuffer.version != buffer.version) {
            if (buffer.data.byteSize > glBuffer.size) {
                val usage = when {
                    buffer.isStatic -> STATIC_DRAW
                    else -> DYNAMIC_DRAW
                }

                gl.bufferData(buffer.glTarget, buffer.data.arrayBuffer, usage)
                glBuffer.size = buffer.data.byteSize
            } else
                gl.bufferSubData(buffer.glTarget, 0, buffer.data.arrayBuffer)

            glBuffer.version = buffer.version
        }
    }

    fun bindUniformBuffer(buffer: Buffer, index: Int) {
        bind(buffer)
        gl.bindBufferBase(UNIFORM_BUFFER, index.toJsNumber(), glBuffers[buffer]!!.buffer)
    }

    private fun onBufferDisposed(buffer: Buffer) {
        glBuffers.remove(buffer)?.let { glBuffer ->
            gl.deleteBuffer(glBuffer.buffer)
        }
    }

    private val Buffer.glTarget
        get() = when (usage) {
            BufferUsage.Vertex -> ARRAY_BUFFER
            BufferUsage.Index -> ELEMENT_ARRAY_BUFFER
            BufferUsage.Uniform -> UNIFORM_BUFFER
        }

    override var isDisposed = false
        private set

    override fun dispose() {
        if (isDisposed)
            return

        isDisposed = true

        for ((buffer, entry) in glBuffers) {
            gl.deleteBuffer(entry.buffer)
            buffer.onDispose -= ::onBufferDisposed
        }
        glBuffers.clear()
    }
}
