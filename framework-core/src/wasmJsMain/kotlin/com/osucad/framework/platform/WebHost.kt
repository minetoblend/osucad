package com.osucad.framework.platform

import com.osucad.framework.Game
import com.osucad.framework.graphics.webgl.Shader
import com.osucad.framework.graphics.webgl.float32ArrayOf
import js.buffer.ArrayBuffer
import js.numbers.JsNumbers.toJsFloat
import js.numbers.plus
import js.typedarrays.Float32Array
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import web.animations.awaitAnimationFrame
import web.device.devicePixelRatio
import web.dom.ElementId
import web.dom.document
import web.gl.ARRAY_BUFFER
import web.gl.COLOR_BUFFER_BIT
import web.gl.COMPILE_STATUS
import web.gl.DEPTH_BUFFER_BIT
import web.gl.FLOAT
import web.gl.FRAGMENT_SHADER
import web.gl.Float32List
import web.gl.ID
import web.gl.LINK_STATUS
import web.gl.STATIC_DRAW
import web.gl.TRIANGLES
import web.gl.VERTEX_SHADER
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

        val shader = Shader(
            gl,
            """
            #version 300 es
            in vec3 aPos;
            
            void main() {
                gl_Position = vec4(aPos, 1.0);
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

        val vertices = float32ArrayOf(
            0f, 0.5f, 0f,
            -0.5f, -0.5f, 0f,
            0.5f, -0.5f, 0f,
        )

        val vao = gl.createVertexArray()
        gl.bindVertexArray(vao)

        val buffer = gl.createBuffer()
        gl.bindBuffer(ARRAY_BUFFER, buffer)
        gl.bufferData(ARRAY_BUFFER, vertices, STATIC_DRAW)

        gl.enableVertexAttribArray(0.toJsNumber())
        val loc = shader.getAttribLocation("aPos")
        gl.vertexAttribPointer(loc.toJsNumber(), 3, FLOAT, false, 0, 0)
        gl.bindVertexArray(null)

        while (true) {
            awaitAnimationFrame()
            game.update()

            gl.viewport(0, 0, canvas.width, canvas.height)
            gl.clearColor(0f, 0f, 0f, 1f)
            gl.clear(COLOR_BUFFER_BIT + DEPTH_BUFFER_BIT)

            shader.bind()
            gl.bindVertexArray(vao)
            gl.drawArrays(TRIANGLES, 0, 3)

            game.draw()
        }
    }
}