// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2027 Marvin Schürz

package com.osucad.framework.graphics.effects

import com.osucad.framework.graphics.rendering.Geometry
import com.osucad.framework.graphics.rendering.RenderGroup
import com.osucad.framework.graphics.rendering.Renderer
import com.osucad.framework.graphics.rendering.Topology
import com.osucad.framework.graphics.rendering.batching.BatchShader
import com.osucad.framework.graphics.rendering.shaders.Shader
import com.osucad.framework.graphics.rendering.textures.RenderTarget
import com.osucad.framework.math.Color4
import com.osucad.framework.math.Vector2

/** The mask values come from the mask table, everything else from the vertices. */
internal data class DrawnQuad(
    val topLeft: Vector2,
    val bottomRight: Vector2,
    val abgr: UInt,
    val isBorder: Boolean,
    val maskIndex: Int,
    val maskSize: Vector2,
    val maskRadius: Float,
    val borderWidth: Float,
)

/** Records the quads and their masks as they are sent to the shader instead of drawing them. */
internal class QuadRecorder : Renderer() {
    private val quads = mutableListOf<DrawnQuad>()
    var drawCalls = 0
        private set

    fun drawnQuads(group: RenderGroup): List<DrawnQuad> {
        quads.clear()
        drawCalls = 0
        beginFrame()
        render(group)
        endFrame()
        return quads.toList()
    }

    override fun draw(geometry: Geometry, shader: Shader, topology: Topology, start: Int, count: Int) {
        drawCalls++
        val layout = geometry.layouts.single()
        val data = layout.buffer.data
        val table = (shader as BatchShader).masking.masks

        for (quad in start / 6 until (start + count) / 6) {
            val first = quad * 4 * layout.stride
            val last = first + 3 * layout.stride
            val flags = data.getUInt(first + 20)
            val maskIndex = (flags shr 10).toInt()

            quads += DrawnQuad(
                topLeft = Vector2(data.getFloat(first), data.getFloat(first + 4)),
                bottomRight = Vector2(data.getFloat(last), data.getFloat(last + 4)),
                abgr = data.getUInt(first + 16),
                isBorder = (flags shr 9) and 1u != 0u,
                maskIndex = maskIndex,
                maskSize = table[maskIndex * 4 + 1].let { Vector2(it.z * 2, it.w * 2) },
                maskRadius = table[maskIndex * 4 + 2].x,
                borderWidth = table[maskIndex * 4 + 2].y,
            )
        }
    }

    override fun bindRenderTarget(target: RenderTarget?) {}

    override fun clear(color: Color4) {}

    override fun beginFrameImplementation() {}

    override fun endFrameImplementation() {}
}
