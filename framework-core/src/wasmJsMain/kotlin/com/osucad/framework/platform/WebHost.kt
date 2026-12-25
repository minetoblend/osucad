// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.platform

import com.osucad.framework.Game
import com.osucad.framework.graphics.Sprite
import com.osucad.framework.graphics.rendering.RenderGroup
import com.osucad.framework.graphics.rendering.textures.Texture
import com.osucad.framework.graphics.rendering.textures.fromUrl
import com.osucad.framework.graphics.webgl.GlRenderer
import com.osucad.framework.math.degrees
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

        // TODO: get the fuck rid of this as it's loaded from the playground resources folder
        val texture1 = Texture.fromUrl("textures/test-pattern.png")
        val texture2 = Texture.fromUrl("textures/circle.png")


        val sprite = Sprite {
            x = 300f
            y = 300f

            texture = texture1

            color = Orange
        }

        val sprite2 = Sprite {
            texture = texture2
        }

        val renderGroup = RenderGroup().apply {
            add(sprite)
            add(sprite2)
        }

        setInterval(1.seconds) {
            sprite.texture = when (sprite.texture) {
                texture1 -> texture2
                else -> texture1
            }
        }

        while (true) {
            renderGroup.transform
                .identity()
                .translate(100f + cos(performance.now().toKotlinFloat() * 0.001f) * 100f, 0f)

            awaitAnimationFrame()
            game.update()
            sprite.rotation += 1.degrees

            surface.beginFrame()
            renderer.beginFrame()

            renderer.render(renderGroup)

            game.draw()

            renderer.endFrame()
        }
    }
}