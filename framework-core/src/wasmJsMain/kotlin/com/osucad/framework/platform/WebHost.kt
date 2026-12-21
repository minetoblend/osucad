package com.osucad.framework.platform

import com.osucad.framework.Game
import com.osucad.framework.graphics.webgl.*
import com.osucad.framework.math.Matrix
import js.numbers.plus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import web.animations.awaitAnimationFrame
import web.device.devicePixelRatio
import web.dom.ElementId
import web.dom.document
import web.gl.*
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

        val shader = Shader(
            gl,
            """
            #version 300 es
            layout(location = 0) in vec2 aPos;
            
            uniform mat3 uProjection;
            
            void main() {
                gl_Position = vec4((uProjection * vec3(aPos, 1.0)).xy, 0.0, 1.0);
            }
        """.trimIndent(),
            """
            #version 300 es
            precision mediump float;
            out vec4 fragColor;
            
            void main() {
                fragColor = vec4(1.0);
            }
        """.trimIndent()
        )

        val matrix = Matrix.Identity
            .scale(2f / canvas.width, -2f / canvas.height)
            .translate(-1f, 1f)

        shader.bind()
        shader.setUniform("uProjection", matrix)

        val vertices = float32ArrayOf(
            100f, 100f,
            200f, 100f,
            100f, 200f,
        )

        val vbo = VertexBuffer(gl).apply { upload(vertices) }
        val vao = VertexArray(gl, vbo, VertexLayout(VertexAttribute(0, 2, FLOAT)))

        while (true) {
            awaitAnimationFrame()
            game.update()

            gl.viewport(0, 0, canvas.width, canvas.height)
            gl.clearColor(0f, 0f, 0f, 1f)
            gl.clear(COLOR_BUFFER_BIT + DEPTH_BUFFER_BIT)

            shader.bind()
            vao.bind()
            gl.drawArrays(TRIANGLES, 0, 3)

            game.draw()
        }
    }
}