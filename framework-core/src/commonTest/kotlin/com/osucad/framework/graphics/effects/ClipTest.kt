// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2027 Marvin Schürz

package com.osucad.framework.graphics.effects

import com.osucad.framework.graphics.Box
import com.osucad.framework.graphics.Container
import com.osucad.framework.graphics.layout.LayoutSize
import com.osucad.framework.graphics.rendering.Geometry
import com.osucad.framework.graphics.rendering.RenderGroup
import com.osucad.framework.graphics.rendering.Renderer
import com.osucad.framework.graphics.rendering.Topology
import com.osucad.framework.graphics.rendering.batching.BatchShader
import com.osucad.framework.graphics.rendering.shaders.Shader
import com.osucad.framework.graphics.rendering.textures.RenderTarget
import com.osucad.framework.graphics.shapes.RoundedCornerShape
import com.osucad.framework.math.Color4
import com.osucad.framework.math.Vector2
import kotlin.test.Test
import kotlin.test.assertEquals

/** Checks which mask each quad is drawn with, by reading the vertices and the mask table that are sent to the shader. */
class ClipTest {
    /** [x] and [y] are the position of the clipped drawable inside of its render group. */
    private data class Mask(val x: Float, val y: Float, val width: Float, val height: Float, val radius: Float)

    private class RecordingRenderer : Renderer() {
        private val masks = mutableListOf<Mask?>()
        private var drawCalls = 0

        /** The mask of each quad in the order they are drawn, null for quads that aren't clipped. */
        fun drawnMasks(group: RenderGroup): List<Mask?> {
            masks.clear()
            drawCalls = 0
            beginFrame()
            render(group)
            endFrame()
            return masks.toList()
        }

        fun countDrawCalls(group: RenderGroup): Int {
            drawnMasks(group)
            return drawCalls
        }

        override fun draw(geometry: Geometry, shader: Shader, topology: Topology, start: Int, count: Int) {
            drawCalls++
            val layout = geometry.layouts.single()
            val table = (shader as BatchShader).masking.masks

            for (quad in start / 6 until (start + count) / 6) {
                val flags = layout.buffer.data.getUInt(quad * 4 * layout.stride + 20)
                val index = (flags shr 10).toInt()

                masks += if (index == 0) null else Mask(
                    // the table stores the inverse matrix, so the position is negated (0 - x, as -x would turn 0 into -0)
                    x = 0f - table[index * 4 + 1].x,
                    y = 0f - table[index * 4 + 1].y,
                    width = table[index * 4 + 1].z * 2,
                    height = table[index * 4 + 1].w * 2,
                    radius = table[index * 4 + 2].x,
                )
            }
        }

        override fun bindRenderTarget(target: RenderTarget?) {}

        override fun clear(color: Color4) {}

        override fun beginFrameImplementation() {}

        override fun endFrameImplementation() {}
    }

    private val renderer = RecordingRenderer()

    private fun box() = Box { size = LayoutSize.Fixed(10f, 10f) }

    private fun clipped(x: Float, y: Float, width: Float, height: Float, radius: Float) = Container {
        position = Vector2(x, y)
        size = LayoutSize.Fixed(width, height)
        effects = [Clip(RoundedCornerShape(radius))]
        children = [box()]
    }

    @Test
    fun onlyDrawablesInsideOfTheClipAreMasked() {
        val group = Container {
            children = [box(), clipped(10f, 20f, 100f, 40f, radius = 5f), box()]
        }.makeRenderGroup()

        assertEquals([null, Mask(10f, 20f, 100f, 40f, 5f), null], renderer.drawnMasks(group))
    }

    @Test
    fun clipsDoNotEndTheBatch() {
        val group = Container {
            children = [
                box(),
                clipped(10f, 20f, 100f, 40f, radius = 5f),
                clipped(50f, 60f, 80f, 30f, radius = 8f),
                box(),
            ]
        }.makeRenderGroup()

        assertEquals(1, renderer.countDrawCalls(group))
    }

    @Test
    fun nestedClipUsesTheInnermostMask() {
        val inner = clipped(5f, 5f, 20f, 20f, radius = 2f)
        val outer = clipped(10f, 20f, 100f, 40f, radius = 5f).apply { children = [box(), inner, box()] }
        val group = Container { children = [outer] }.makeRenderGroup()

        val outerMask = Mask(10f, 20f, 100f, 40f, 5f)
        assertEquals([outerMask, Mask(15f, 25f, 20f, 20f, 2f), outerMask], renderer.drawnMasks(group))
    }

    @Test
    fun movingAndResizingUpdatesTheMask() {
        val clip = clipped(10f, 20f, 100f, 40f, radius = 50f)
        val group = Container { children = [clip] }.makeRenderGroup()
        assertEquals([Mask(10f, 20f, 100f, 40f, 20f)], renderer.drawnMasks(group))

        clip.position = Vector2(30f, 20f)
        assertEquals([Mask(30f, 20f, 100f, 40f, 20f)], renderer.drawnMasks(group))

        clip.size = LayoutSize.Fixed(100f, 60f)
        assertEquals([Mask(30f, 20f, 100f, 60f, 30f)], renderer.drawnMasks(group))
    }

    @Test
    fun movingAParentUpdatesTheMask() {
        val parent = Container { children = [clipped(10f, 20f, 100f, 40f, radius = 5f)] }
        val group = Container { children = [parent] }.makeRenderGroup()
        renderer.drawnMasks(group)

        parent.position = Vector2(100f, 100f)
        assertEquals([Mask(110f, 120f, 100f, 40f, 5f)], renderer.drawnMasks(group))
    }

    @Test
    fun changingASpriteKeepsItsMask() {
        val clip = clipped(10f, 20f, 100f, 40f, radius = 5f)
        val group = Container { children = [clip] }.makeRenderGroup()
        val masks = renderer.drawnMasks(group)

        clip.children.single().alpha = 0.5f
        assertEquals(masks, renderer.drawnMasks(group))
    }

    @Test
    fun resizingANestedRenderGroupOnlyUpdatesItsOwnMask() {
        val nested = clipped(50f, 50f, 80f, 30f, radius = 8f).apply { makeRenderGroup() }
        val group = Container {
            children = [clipped(10f, 20f, 100f, 40f, radius = 5f), nested]
        }.makeRenderGroup()

        // the nested group's mask is relative to the group itself, so its position is 0
        val other = Mask(10f, 20f, 100f, 40f, 5f)
        assertEquals([other, Mask(0f, 0f, 80f, 30f, 8f)], renderer.drawnMasks(group))

        nested.size = LayoutSize.Fixed(200f, 60f)
        assertEquals([other, Mask(0f, 0f, 200f, 60f, 8f)], renderer.drawnMasks(group))
    }

    @Test
    fun resizingTheOutermostRenderGroup() {
        val root = clipped(0f, 0f, 80f, 30f, radius = 8f)
        val group = root.makeRenderGroup()
        renderer.drawnMasks(group)

        root.size = LayoutSize.Fixed(200f, 60f)
        assertEquals([Mask(0f, 0f, 200f, 60f, 8f)], renderer.drawnMasks(group))
    }
}
