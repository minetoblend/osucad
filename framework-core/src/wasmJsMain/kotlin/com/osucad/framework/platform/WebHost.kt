// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.platform

import com.osucad.framework.Game
import com.osucad.framework.graphics.Sprite
import com.osucad.framework.graphics.rendering.textures.Texture
import com.osucad.framework.graphics.rendering.textures.fromUrl
import com.osucad.framework.graphics.webgl.GlRenderer
import com.osucad.framework.math.degrees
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


        val sprite = Sprite {
            x = 300f
            y = 300f

            // TODO: get the fuck rid of this as it's loaded from the playground resources folder
            texture = Texture.fromUrl("textures/test-pattern.png")
            color = Orange
        }

        val sprite2 = Sprite {
            // TODO: get the fuck rid of this as it's loaded from the playground resources folder
            texture = Texture.fromUrl("textures/circle.png")
        }

        while (true) {
            awaitAnimationFrame()
            game.update()
            sprite.rotation += 1.degrees

            surface.beginFrame()
            renderer.beginFrame()

            renderer.render(sprite)
            renderer.render(sprite2)

            game.draw()

            renderer.endFrame()
        }
    }
}