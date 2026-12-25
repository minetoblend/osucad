// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.rendering.batching

import com.osucad.framework.graphics.rendering.shaders.GlProgram
import com.osucad.framework.graphics.rendering.shaders.GlobalUniforms
import com.osucad.framework.graphics.rendering.shaders.LocalUniforms
import com.osucad.framework.graphics.rendering.shaders.Shader

// TODO: declare the LocalUniforms block, gl_Position = uProjection * uTransform * vec3(aPos, 1.0)
class BatchShader(
    globals: GlobalUniforms,
    val numTextures: Int,
) : Shader(
    glProgram = GlProgram(
        vertexSource = """
            #version 300 es
            layout(location = 0) in vec2 aPos;
            layout(location = 1) in vec2 aUV;
            layout(location = 2) in vec4 aColor;
            layout(location = 3) in uint aTextureIndex;
            
            out vec2 vUV;
            out vec4 vColor;
            flat out uint vTextureIndex;
            
            layout(std140)
            uniform GlobalUniforms {
                mat3 uProjection;
            };
            
            layout(std140)
            uniform LocalUniforms {
                mat3 uTransform;
            };
            
            void main() {
                gl_Position = vec4((uProjection * uTransform * vec3(aPos, 1.0)).xy, 0.0, 1.0);
                vUV = aUV;
                vColor = aColor;
                vTextureIndex = aTextureIndex;
            }
        """.trimIndent(),
        fragmentSource = buildString {
            require(numTextures in 1..16) { "numTextures $numTextures out of range 1..16" }

            appendLine(
                """
                #version 300 es
                precision highp float;
                in vec2 vUV;
                in vec4 vColor;
                flat in uint vTextureIndex;
                out vec4 fragColor;
            """.trimIndent()
            )

            for (i in 0 until numTextures) {
                appendLine("uniform sampler2D uTexture$i;")
            }

            appendLine("void main() {")
            for (i in 0 until numTextures) {
                val `if` = if (i == 0) "if" else "else if"

                appendLine(
                    """
                        $`if` (vTextureIndex == ${i}u) {
                            fragColor = texture(uTexture$i, vUV) * vColor;                        
                        }
                    """.trimIndent()
                )
            }
            appendLine(
                """
                    else {
                        fragColor = vec4(1.0, 1.0, 0.0, 1.0);
                    }
                }
            """.trimIndent()
            )
        },
    ),
) {
    val globals = group(globals)

    val locals = group(LocalUniforms())

    init {
        for (i in 0 until numTextures)
            texture("uTexture$i")
    }
}