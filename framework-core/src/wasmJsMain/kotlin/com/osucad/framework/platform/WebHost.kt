package com.osucad.framework.platform

import com.osucad.framework.Game
import com.osucad.framework.graphics.rendering.*
import com.osucad.framework.graphics.rendering.shaders.GlProgram
import com.osucad.framework.graphics.rendering.shaders.GlobalUniforms
import com.osucad.framework.graphics.rendering.shaders.Shader
import com.osucad.framework.graphics.rendering.textures.Texture
import com.osucad.framework.graphics.rendering.textures.TextureStyle
import com.osucad.framework.graphics.rendering.textures.fromUrl
import com.osucad.framework.graphics.webgl.*
import com.osucad.framework.math.Color4
import com.osucad.framework.math.Matrix
import com.osucad.framework.math.Rectangle
import js.numbers.plus
import kotlinx.collections.immutable.persistentListOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import web.animations.awaitAnimationFrame
import web.device.devicePixelRatio
import web.dom.ElementId
import web.dom.document
import web.gl.*
import web.html.HTMLCanvasElement
import web.window.window
import kotlin.collections.contains
import kotlin.random.Random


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

        val renderer = GlRenderer(gl)

        // TODO: get the fuck rid of this as it's loaded from the playground resources folder
        val texture = Texture.fromUrl("textures/test-pattern.png")

        renderer.uniforms.projection = Matrix.Identity
            .scale(2f / canvas.width, -2f / canvas.height)
            .translate(-1f, 1f)

        gl.enable(BLEND)
        gl.blendFunc(ONE, ONE_MINUS_SRC_ALPHA)

        while (true) {
            awaitAnimationFrame()
            game.update()

            renderer.beginFrame(canvas.width, canvas.height)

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