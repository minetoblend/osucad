// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2027 Marvin Schürz

package com.osucad.framework.graphics.effects

import com.osucad.framework.graphics.Container
import com.osucad.framework.graphics.Drawable
import com.osucad.framework.graphics.rendering.Geometry
import com.osucad.framework.graphics.rendering.RenderGroup
import com.osucad.framework.graphics.rendering.Renderer
import com.osucad.framework.graphics.rendering.Topology
import com.osucad.framework.graphics.rendering.pipes.DrawablePipe
import com.osucad.framework.graphics.rendering.pipes.EffectPipe
import com.osucad.framework.graphics.rendering.pipes.InstructionSet
import com.osucad.framework.graphics.rendering.pipes.RenderPipeKey
import com.osucad.framework.graphics.rendering.shaders.Shader
import com.osucad.framework.graphics.rendering.textures.RenderTarget
import com.osucad.framework.math.Color4
import kotlin.test.Test
import kotlin.test.assertEquals

/** Checks in which order effects are applied, using pipes that only write down what they are asked to do. */
class EffectTest {
    private class LoggedEffect(val name: String) : Effect {
        override val pipe get() = LoggingEffectPipe
    }

    private class LoggedDrawable(val name: String) : Drawable() {
        override val renderPipe get() = LoggingDrawablePipe
    }

    private class LoggingEffectPipe(private val renderer: Renderer) : EffectPipe<LoggedEffect> {
        companion object : RenderPipeKey<LoggingEffectPipe>(::LoggingEffectPipe)

        override fun push(effect: LoggedEffect, drawable: Drawable, instructionSet: InstructionSet) {
            (renderer as LoggingRenderer).log += "push ${effect.name}"
        }

        override fun pop(effect: LoggedEffect, drawable: Drawable, instructionSet: InstructionSet) {
            (renderer as LoggingRenderer).log += "pop ${effect.name}"
        }
    }

    private class LoggingDrawablePipe(private val renderer: Renderer) : DrawablePipe<LoggedDrawable> {
        companion object : RenderPipeKey<LoggingDrawablePipe>(::LoggingDrawablePipe)

        override fun addRenderable(drawable: LoggedDrawable, instructionSet: InstructionSet) {
            (renderer as LoggingRenderer).log += drawable.name
        }

        override fun updateRenderable(drawable: LoggedDrawable) {}

        override fun validateRenderable(drawable: LoggedDrawable) = false
    }

    private class LoggingRenderer : Renderer(additionalPipes = [LoggingEffectPipe, LoggingDrawablePipe]) {
        val log = mutableListOf<String>()

        /** What the pipes were asked to do in this frame, empty if nothing had to be collected again. */
        fun frame(group: RenderGroup): List<String> {
            log.clear()
            beginFrame()
            render(group)
            endFrame()
            return log.toList()
        }

        override fun draw(geometry: Geometry, shader: Shader, topology: Topology, start: Int, count: Int) {}

        override fun bindRenderTarget(target: RenderTarget?) {}

        override fun clear(color: Color4) {}

        override fun beginFrameImplementation() {}

        override fun endFrameImplementation() {}
    }

    private val renderer = LoggingRenderer()

    @Test
    fun effectsSurroundTheDrawable() {
        val drawable = LoggedDrawable("a").apply { effects = [LoggedEffect("clip")] }
        val group = Container { children = [drawable, LoggedDrawable("b")] }.makeRenderGroup()

        assertEquals(["push clip", "a", "pop clip", "b"], renderer.frame(group))
    }

    @Test
    fun effectsSurroundTheChildrenOfAContainer() {
        val inner = Container {
            effects = [LoggedEffect("inner")]
            children = [LoggedDrawable("b")]
        }
        val outer = Container {
            effects = [LoggedEffect("outer")]
            children = [LoggedDrawable("a"), inner, LoggedDrawable("c")]
        }
        val group = Container { children = [outer, LoggedDrawable("d")] }.makeRenderGroup()

        assertEquals(
            ["push outer", "a", "push inner", "b", "pop inner", "c", "pop outer", "d"],
            renderer.frame(group),
        )
    }

    @Test
    fun multipleEffectsArePoppedInReverse() {
        val drawable = LoggedDrawable("a").apply { effects = [LoggedEffect("first"), LoggedEffect("second")] }
        val group = Container { children = [drawable] }.makeRenderGroup()

        assertEquals(["push first", "push second", "a", "pop second", "pop first"], renderer.frame(group))
    }

    @Test
    fun effectsOfARenderGroupRoot() {
        val root = Container {
            effects = [LoggedEffect("clip")]
            children = [LoggedDrawable("a")]
        }

        assertEquals(["push clip", "a", "pop clip"], renderer.frame(root.makeRenderGroup()))
    }

    @Test
    fun effectsOfANestedRenderGroupAreAppliedOnce() {
        val nested = Container {
            makeRenderGroup()
            effects = [LoggedEffect("clip")]
            children = [LoggedDrawable("a")]
        }
        val group = Container { children = [nested] }.makeRenderGroup()

        assertEquals(["push clip", "a", "pop clip"], renderer.frame(group))
    }

    @Test
    fun hiddenDrawablesDoNotApplyTheirEffects() {
        val hidden = Container {
            effects = [LoggedEffect("clip")]
            children = [LoggedDrawable("a")]
            visible = false
        }
        val group = Container { children = [hidden, LoggedDrawable("b")] }.makeRenderGroup()

        assertEquals(["b"], renderer.frame(group))
    }

    @Test
    fun changingTheEffects() {
        val drawable = LoggedDrawable("a")
        val group = Container { children = [drawable] }.makeRenderGroup()
        assertEquals(["a"], renderer.frame(group))
        assertEquals([], renderer.frame(group))

        drawable.effects = [LoggedEffect("clip")]
        assertEquals(["push clip", "a", "pop clip"], renderer.frame(group))

        drawable.effects = []
        assertEquals(["a"], renderer.frame(group))
    }

    @Test
    fun changingTheEffectsOfANestedRenderGroup() {
        val nested = Container {
            makeRenderGroup()
            children = [LoggedDrawable("a")]
        }
        val group = Container { children = [nested] }.makeRenderGroup()
        assertEquals(["a"], renderer.frame(group))

        nested.effects = [LoggedEffect("clip")]
        assertEquals(["push clip", "a", "pop clip"], renderer.frame(group))
    }
}
