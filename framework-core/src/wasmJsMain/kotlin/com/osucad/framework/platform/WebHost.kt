// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.platform

import com.osucad.framework.Game
import com.osucad.framework.graphics.rendering.textures.Texture
import com.osucad.framework.graphics.rendering.textures.fromUrl
import com.osucad.framework.graphics.webgl.GlRenderer
import com.osucad.framework.math.Color4
import com.osucad.framework.math.Matrix
import com.osucad.framework.math.Rectangle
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

        // TODO: get the fuck rid of this as it's loaded from the playground resources folder
        val texture = Texture.fromUrl("textures/test-pattern.png")

        while (true) {
            awaitAnimationFrame()
            game.update()

            surface.beginFrame()
            renderer.beginFrame()

            renderer.batcher.drawQuad(
                texture = texture,
                matrix = Matrix.Identity,
                quad = Rectangle(100f, 100f, 256f, 256f).toQuad(),
                color = Color4.White,
            )

            game.draw()

            renderer.endFrame()
        }
    }
}