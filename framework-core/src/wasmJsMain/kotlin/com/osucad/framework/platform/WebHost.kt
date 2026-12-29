// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.platform

import com.osucad.framework.Game
import com.osucad.framework.graphics.Container
import com.osucad.framework.graphics.Sprite
import com.osucad.framework.graphics.rendering.textures.Texture
import com.osucad.framework.graphics.rendering.textures.fromUrl
import com.osucad.framework.graphics.webgl.GlRenderer
import com.osucad.framework.math.Color4
import com.osucad.framework.math.Vector2
import com.osucad.framework.math.degrees
import com.osucad.framework.timing.FramedClock
import com.osucad.framework.timing.StopwatchClock
import js.numbers.JsNumbers.toKotlinFloat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import web.animations.awaitAnimationFrame
import web.dom.ElementId
import web.dom.document
import web.html.HTMLCanvasElement
import web.performance.performance
import web.timers.setInterval
import kotlin.math.cos
import kotlin.time.Duration.Companion.seconds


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

        game.loadAsync(clock)
        clock.processFrame()

        while (true) {
            awaitAnimationFrame()
            clock.processFrame()
            surface.beginFrame()
            game.updateSubTree()

            renderer.beginFrame()
            renderer.render(renderGroup)
            renderer.endFrame()
        }
    }
}