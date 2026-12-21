package com.osucad.framework.platform

import com.osucad.framework.Game
import js.numbers.plus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import web.animations.awaitAnimationFrame
import web.device.devicePixelRatio
import web.dom.ElementId
import web.dom.document
import web.gl.COLOR_BUFFER_BIT
import web.gl.DEPTH_BUFFER_BIT
import web.gl.ID
import web.gl.WebGL2RenderingContext
import web.html.HTMLCanvasElement
import web.window.window


class WebHost(
    private val game: Game,
    private val canvasId: String,
) {
    suspend fun run() = withContext(Dispatchers.Unconfined) {
        val canvas = document.getElementById(ElementId(canvasId)) as HTMLCanvasElement

        val gl = canvas.getContext(WebGL2RenderingContext.ID)
            ?: error("WebGL2 is not supported")

        canvas.width = (window.innerWidth * devicePixelRatio).toInt()
        canvas.height = (window.innerHeight * devicePixelRatio).toInt()

        while (true) {
            awaitAnimationFrame()
            game.update()

            gl.viewport(0, 0, canvas.width, canvas.height)
            gl.clearColor(0f, 0f, 0f, 1f)
            gl.clear(COLOR_BUFFER_BIT + DEPTH_BUFFER_BIT)
            game.draw()
        }
    }
}