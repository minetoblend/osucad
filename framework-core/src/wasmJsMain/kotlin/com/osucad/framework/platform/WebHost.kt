// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.platform

import com.osucad.framework.Game
import com.osucad.framework.di.MutableDependencyContainer
import com.osucad.framework.graphics.FrameDispatcher
import com.osucad.framework.graphics.rendering.Renderer
import com.osucad.framework.graphics.webgl.GlRenderer
import com.osucad.framework.input.RootInputManager
import com.osucad.framework.timing.FramedClock
import com.osucad.framework.timing.StopwatchClock
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import web.animations.awaitAnimationFrame
import web.dom.ElementId
import web.dom.document
import web.html.HTMLCanvasElement


class WebHost(
    private val game: Game,
    private val canvasId: String,
) {
    suspend fun run() = withContext(Dispatchers.Unconfined) {
        val canvas = document.getElementById(ElementId(canvasId)) as HTMLCanvasElement
        val surface = CanvasSurface(canvas)
        val renderer = GlRenderer(surface)

        val clock = FramedClock(StopwatchClock(start = true))
        val renderGroup = game.makeRenderGroup()

        game.size = surface.size.toVector2()
        surface.onResize += {
            game.size = it.size.toVector2()
        }

        val inputSource = CanvasInputSource(canvas)

        val root = RootInputManager(inputSource).apply {
            children = [game]
        }

        val frameDispatcher = FrameDispatcher()

        val rootDependencies = MutableDependencyContainer().apply {
            provide<Renderer>(renderer)
            provide<Game>(game)
            provide<CoroutineDispatcher>(frameDispatcher)
        }

        root.loadAsync(clock, rootDependencies)
        clock.processFrame()

        while (true) {
            awaitAnimationFrame()
            clock.processFrame()
            surface.beginFrame()

            frameDispatcher.update()
            root.updateSubTree()

            renderer.beginFrame()
            renderer.render(renderGroup)
            renderer.endFrame()
        }
    }
}
