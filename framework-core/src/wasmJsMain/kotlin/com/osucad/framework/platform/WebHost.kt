// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.platform

import com.osucad.framework.Game
import com.osucad.framework.di.MutableDependencyContainer
import com.osucad.framework.graphics.layout.Constraints
import com.osucad.framework.graphics.FrameDispatcher
import com.osucad.framework.graphics.rendering.Renderer
import com.osucad.framework.graphics.webgl.GlRenderer
import com.osucad.framework.input.RootInputManager
import com.osucad.framework.timing.FramedClock
import com.osucad.framework.timing.StopwatchClock
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.await
import kotlinx.coroutines.withContext
import org.jetbrains.skiko.InternalSkikoApi
import org.jetbrains.skiko.wasm.awaitSkiko
import web.animations.awaitAnimationFrame
import web.dom.ElementId
import web.dom.document
import web.html.HTMLCanvasElement


class WebHost(
    private val game: Game,
    private val canvasId: String,
) {
    @OptIn(InternalSkikoApi::class)
    suspend fun run() = withContext(Dispatchers.Unconfined) {
        // skia can't be used before its wasm module has loaded
        awaitSkiko.await<JsAny>()

        val canvas = document.getElementById(ElementId(canvasId)) as HTMLCanvasElement
        val surface = CanvasSurface(canvas)
        val renderer = GlRenderer(surface)

        val clock = FramedClock(StopwatchClock(start = true))
        val renderGroup = game.makeRenderGroup()

        val inputSource = CanvasInputSource(canvas)

        val root = RootInputManager(inputSource).apply {
            children = [game]
        }

        fun resizeRoot() {
            val [width, height] = surface.size.toVector2()
            root.measure(Constraints(maxWidth = width, maxHeight = height))
        }

        resizeRoot()
        surface.onResize += { resizeRoot() }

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
            root.updateLayout()

            renderer.beginFrame()
            renderer.render(renderGroup)
            renderer.endFrame()
        }
    }
}
