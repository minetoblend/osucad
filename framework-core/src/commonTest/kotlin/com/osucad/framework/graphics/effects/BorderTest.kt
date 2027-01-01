// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2027 Marvin Schürz

package com.osucad.framework.graphics.effects

import com.osucad.framework.graphics.BlendMode
import com.osucad.framework.graphics.Box
import com.osucad.framework.graphics.Container
import com.osucad.framework.graphics.layout.LayoutSize
import com.osucad.framework.graphics.rendering.Geometry
import com.osucad.framework.graphics.rendering.RenderGroup
import com.osucad.framework.graphics.rendering.Renderer
import com.osucad.framework.graphics.rendering.Topology
import com.osucad.framework.graphics.rendering.batching.BatchShader
import com.osucad.framework.graphics.rendering.shaders.Shader
import com.osucad.framework.graphics.shapes.RoundedCornerShape
import com.osucad.framework.math.Color4
import com.osucad.framework.math.Vector2
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals

/** Checks the quads borders are drawn with, by reading the vertices and the mask table that are sent to the shader. */
class BorderTest {
    /** [maskSize] and [borderWidth] come from the mask table, everything else from the vertices. */
    private data class DrawnQuad(
        val topLeft: Vector2,
        val bottomRight: Vector2,
        val abgr: UInt,
        val isBorder: Boolean,
        val maskIndex: Int,
        val maskSize: Vector2,
        val borderWidth: Float,
    )

    private class RecordingRenderer : Renderer() {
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
                    borderWidth = table[maskIndex * 4 + 2].y,
                )
            }
        }

        override fun beginFrameImplementation() {}

        override fun endFrameImplementation() {}
    }

    private val renderer = RecordingRenderer()

    private val red = Color4(1f, 0f, 0f, 1f)

    private fun box() = Box { size = LayoutSize.Fixed(10f, 10f) }

    private fun bordered() = Container {
        position = Vector2(10f, 20f)
        size = LayoutSize.Fixed(100f, 40f)
        effects = [Border(RoundedCornerShape(5f), width = 2f, color = red)]
        children = [box()]
    }

    @Test
    fun borderIsDrawnAfterTheChildren() {
        val group = Container { children = [bordered(), box()] }.makeRenderGroup()
        val quads = renderer.drawnQuads(group)

        assertEquals([false, true, false], quads.map { it.isBorder })
        assertEquals(1, renderer.drawCalls)

        val border = quads[1]
        assertEquals(Vector2(10f, 20f), border.topLeft)
        assertEquals(Vector2(110f, 60f), border.bottomRight)
        assertEquals(Vector2(100f, 40f), border.maskSize)
        assertEquals(2f, border.borderWidth)
        assertEquals(red.toAbgr(), border.abgr)
    }

    @Test
    fun borderDoesNotClipTheChildren() {
        val group = Container { children = [bordered()] }.makeRenderGroup()

        assertEquals(0, renderer.drawnQuads(group).first().maskIndex)
    }

    @Test
    fun childrenKeepTheMaskOfTheClip() {
        val shape = RoundedCornerShape(5f)
        val container = bordered().apply { effects = [Clip(shape), Border(shape, width = 2f)] }
        val group = Container { children = [container] }.makeRenderGroup()
        val [child, border] = renderer.drawnQuads(group)

        assertNotEquals(0, child.maskIndex)
        assertNotEquals(child.maskIndex, border.maskIndex)
        assertEquals(0f, child.borderWidth)
        assertEquals(2f, border.borderWidth)
    }

    @Test
    fun emptyContainerHasABorder() {
        val container = bordered().apply { children = [] }
        val group = Container { children = [container] }.makeRenderGroup()

        assertEquals([true], renderer.drawnQuads(group).map { it.isBorder })
    }

    @Test
    fun movingAndResizingUpdatesTheBorder() {
        val container = bordered()
        val group = Container { children = [container] }.makeRenderGroup()
        renderer.drawnQuads(group)

        container.position = Vector2(50f, 20f)
        container.size = LayoutSize.Fixed(200f, 60f)

        val border = renderer.drawnQuads(group).last()
        assertEquals(true, border.isBorder)
        assertEquals(Vector2(50f, 20f), border.topLeft)
        assertEquals(Vector2(250f, 80f), border.bottomRight)
        assertEquals(Vector2(200f, 60f), border.maskSize)
    }

    @Test
    fun borderFadesWithTheDrawable() {
        val container = bordered()
        val group = Container { children = [container] }.makeRenderGroup()
        renderer.drawnQuads(group)

        container.alpha = 0.5f
        assertEquals(Color4(0.5f, 0f, 0f, 0.5f).toAbgr(), renderer.drawnQuads(group).last().abgr)
    }

    @Test
    fun borderInheritsTheBlendMode() {
        val root = Container { children = [bordered()] }
        val group = root.makeRenderGroup()
        root.blendMode = BlendMode.Add

        assertEquals(Color4(1f, 0f, 0f, 0f).toAbgr(), renderer.drawnQuads(group).last().abgr)
    }
}
