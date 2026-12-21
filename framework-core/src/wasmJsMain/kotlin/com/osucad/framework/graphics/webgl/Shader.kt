package com.osucad.framework.graphics.webgl

import com.osucad.framework.math.Matrix
import web.gl.*

class Shader private constructor(
    private val gl: WebGL2RenderingContext,
    private val program: WebGLProgram,
) {
    private val uniformLocations = HashMap<String, WebGLUniformLocation?>()

    fun bind() {
        gl.useProgram(program)
    }

    fun getAttribLocation(name: String): Int {
        return gl.getAttribLocation(program, name)
    }

    companion object {
        operator fun invoke(
            gl: WebGL2RenderingContext,
            vertexSource: String,
            fragmentSource: String,
        ): Shader {
            val vertex = gl.createShader(VERTEX_SHADER)!!
            val fragment = gl.createShader(FRAGMENT_SHADER)!!

            gl.shaderSource(vertex, vertexSource)

            gl.shaderSource(fragment, fragmentSource)

            gl.compileShader(vertex)
            if (gl.getShaderParameter(vertex, COMPILE_STATUS)?.unsafeCast<JsBoolean>()?.toBoolean() != true)
                error("Vertex shader: ${gl.getShaderInfoLog(vertex)}")
            gl.compileShader(fragment)
            if (gl.getShaderParameter(fragment, COMPILE_STATUS)?.unsafeCast<JsBoolean>()?.toBoolean() != true)
                error("Fragment shader: ${gl.getShaderInfoLog(fragment)}")

            val program = gl.createProgram()
            gl.attachShader(program, vertex)
            gl.attachShader(program, fragment)
            gl.linkProgram(program)
            if (gl.getProgramParameter(program, LINK_STATUS)?.unsafeCast<JsBoolean>()?.toBoolean() != true)
                error("Program: ${gl.getProgramInfoLog(program)}")

            gl.deleteShader(vertex)
            gl.deleteShader(fragment)

            return Shader(gl, program)
        }
    }

    fun setUniform(name: String, matrix: Matrix, transpose: Boolean = false) {
        gl.uniformMatrix3fv(location(name), transpose, matrix.toFloat32Array())
    }

    fun setUniform(name: String, value: Int) {
        gl.uniform1i(location(name), value)
    }

    private fun location(name: String): WebGLUniformLocation? =
        when {
            name in uniformLocations -> uniformLocations[name]
            else -> gl.getUniformLocation(program, name).also { uniformLocations[name] = it }
        }
}