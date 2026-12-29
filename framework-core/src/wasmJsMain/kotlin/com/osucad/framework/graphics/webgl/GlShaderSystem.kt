// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.webgl

import com.osucad.framework.graphics.rendering.shaders.GlProgram
import com.osucad.framework.graphics.rendering.shaders.Shader
import com.osucad.framework.utils.Disposable
import com.osucad.framework.utils.DisposableScope
import com.osucad.framework.utils.disposableScope
import web.gl.*

class GlShaderSystem(
    private val gl: WebGL2RenderingContext,
    private val bufferSystem: GlBufferSystem,
    private val textureSystem: GlTextureSystem,
) : DisposableScope by disposableScope() {
    private val programCache = HashMap<GlProgram, WebGLProgram>()

    fun bind(shader: Shader) {
        val program = programCache.getOrPut(shader.glProgram) { compileProgram(shader) }
        gl.useProgram(program)
        for (i in shader.groups.indices) {
            val group = shader.groups[i]
            bufferSystem.bindUniformBuffer(group.buffer, i)
        }
        for (i in shader.textures.indices) {
            val texture = shader.textures[i]
            textureSystem.bind(texture.value, i)
        }
    }

    private inline fun compileShader(type: GLenum, source: String, name: () -> String): WebGLShader {
        val shader = gl.createShader(type)!!
        gl.shaderSource(shader, source)
        gl.compileShader(shader)
        if (gl.getShaderParameter(shader, COMPILE_STATUS)?.unsafeCast<JsBoolean>()?.toBoolean() != true)
            error("${name()}: ${gl.getShaderInfoLog(shader)}")

        return shader
    }

    private fun compileProgram(shader: Shader): WebGLProgram {
        val vertex = compileShader(VERTEX_SHADER, shader.glProgram.vertexSource) { "Vertex shader" }
        val fragment = compileShader(FRAGMENT_SHADER, shader.glProgram.fragmentSource) { "Fragment shader" }

        val program = gl.createProgram()
        gl.attachShader(program, vertex)
        gl.attachShader(program, fragment)
        gl.linkProgram(program)
        if (gl.getProgramParameter(program, LINK_STATUS)?.unsafeCast<JsBoolean>()?.toBoolean() != true)
            error("Program: ${gl.getProgramInfoLog(program)}")

        gl.deleteShader(vertex)
        gl.deleteShader(fragment)

        for (i in shader.groups.indices) {
            val group = shader.groups[i]
            val index = gl.getUniformBlockIndex(program, group.name)
            check(index.toInt() != -1) { "Invalid group name: ${group.name}" }
            gl.uniformBlockBinding(program, index, i.toJsNumber())
        }

        gl.useProgram(program)
        for (i in shader.textures.indices) {
            val binding = shader.textures[i]
            val location = program.location(binding.name)
            gl.uniform1i(location, i)
        }

        return program
    }

    private fun WebGLProgram.location(name: String): WebGLUniformLocation? = gl.getUniformLocation(this, name)

    override var isDisposed = false
        private set

    init {
        onDispose += {
            for ([_, program] in this.programCache)
                gl.deleteProgram(program)
            programCache.clear()
        }
    }
}
