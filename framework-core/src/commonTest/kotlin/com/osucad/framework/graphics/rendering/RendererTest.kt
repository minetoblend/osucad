// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.rendering

import com.osucad.framework.graphics.BlendMode
import com.osucad.framework.graphics.Box
import com.osucad.framework.graphics.Container
import com.osucad.framework.graphics.layout.LayoutSize
import com.osucad.framework.graphics.Sprite
import com.osucad.framework.graphics.rendering.shaders.Shader
import com.osucad.framework.graphics.rendering.textures.RenderTarget
import com.osucad.framework.graphics.rendering.textures.Texture
import com.osucad.framework.graphics.rendering.textures.TextureSource
import com.osucad.framework.math.Color4
import com.osucad.framework.math.Vector2
import kotlin.test.Test
import kotlin.test.assertEquals

/** Renders with a renderer that records the quads it is asked to draw instead of drawing them. */
class RendererTest {
    private data class DrawnQuad(val topLeft: Vector2, val abgr: UInt)

    private class RecordingRenderer : Renderer() {
        private val quads = mutableListOf<DrawnQuad>()

        fun drawnQuads(group: RenderGroup): List<DrawnQuad> {
            quads.clear()
            beginFrame()
            render(group)
            endFrame()
            return quads.toList()
        }

        fun drawnPositions(group: RenderGroup): List<Vector2> = drawnQuads(group).map { it.topLeft }

        override fun draw(geometry: Geometry, shader: Shader, topology: Topology, start: Int, count: Int) {
            val layout = geometry.layouts.single()
            val data = layout.buffer.data

            for (quad in start / 6 until (start + count) / 6) {
                val offset = quad * 4 * layout.stride
                quads += DrawnQuad(
                    topLeft = Vector2(data.getFloat(offset), data.getFloat(offset + 4)),
                    abgr = data.getUInt(offset + 16),
                )
            }
        }

        override fun bindRenderTarget(target: RenderTarget?) {}

        override fun clear(color: Color4) {}

        override fun beginFrameImplementation() {}

        override fun endFrameImplementation() {}
    }

    private val renderer = RecordingRenderer()

    private fun box(x: Float) = Box {
        position = Vector2(x, 0f)
        size = LayoutSize.Fixed(10f, 10f)
    }

    @Test
    fun hiddenDrawablesAreNotDrawn() {
        val nested = Container { children = [box(2f), box(3f)] }
        val group = Container { children = [box(1f), nested, box(4f)] }.makeRenderGroup()
        assertEquals([1f, 2f, 3f, 4f], renderer.drawnPositions(group).map { it.x })

        nested.visible = false
        assertEquals([1f, 4f], renderer.drawnPositions(group).map { it.x })

        nested.visible = true
        assertEquals([1f, 2f, 3f, 4f], renderer.drawnPositions(group).map { it.x })
    }

    @Test
    fun hiddenRootIsNotDrawn() {
        val root = Container { children = [box(1f)] }
        val group = root.makeRenderGroup()

        root.visible = false
        assertEquals([], renderer.drawnPositions(group))

        root.visible = true
        assertEquals([1f], renderer.drawnPositions(group).map { it.x })
    }

    @Test
    fun changingAHiddenSpriteDoesNotAffectOthers() {
        val hidden = box(1f)
        val parent = Container { children = [hidden] }
        val group = Container { children = [parent, box(2f), box(3f)] }.makeRenderGroup()
        renderer.drawnPositions(group)

        parent.visible = false
        renderer.drawnPositions(group)

        hidden.x = 100f
        assertEquals([2f, 3f], renderer.drawnPositions(group).map { it.x })

        parent.visible = true
        assertEquals([100f, 2f, 3f], renderer.drawnPositions(group).map { it.x })
    }

    @Test
    fun changesInsideAHiddenRenderGroupAreDrawnOnceItIsShown() {
        val child = box(1f)
        val nested = Container {
            makeRenderGroup()
            children = [child]
        }
        val parent = Container { children = [nested] }
        val group = Container { children = [parent] }.makeRenderGroup()
        renderer.drawnPositions(group)

        parent.visible = false
        assertEquals([], renderer.drawnPositions(group))
        child.x = 50f
        assertEquals([], renderer.drawnPositions(group))

        parent.visible = true
        assertEquals([50f], renderer.drawnPositions(group).map { it.x })
    }

    @Test
    fun switchingToATextureOutsideOfTheBatch() {
        val sprite = Sprite {
            texture = Texture.WHITE
            size = LayoutSize.Fixed(10f, 10f)
        }
        val group = Container { children = [sprite, box(1f)] }.makeRenderGroup()
        renderer.drawnPositions(group)

        sprite.texture = Texture(TextureSource.Buffer(1, 1, NativeBuffer(4)))

        assertEquals([0f, 1f], renderer.drawnPositions(group).map { it.x })
    }

    @Test
    fun additiveSpritesAreDrawnWithoutAlpha() {
        val sprite = box(0f).apply { color = Color4(1f, 0f, 0f, 0.5f) }
        val root = Container { children = [sprite] }
        val group = root.makeRenderGroup()
        assertEquals(Color4(0.5f, 0f, 0f, 0.5f).toAbgr(), renderer.drawnQuads(group).single().abgr)

        root.blendMode = BlendMode.Add

        assertEquals(Color4(0.5f, 0f, 0f, 0f).toAbgr(), renderer.drawnQuads(group).single().abgr)
    }
}
