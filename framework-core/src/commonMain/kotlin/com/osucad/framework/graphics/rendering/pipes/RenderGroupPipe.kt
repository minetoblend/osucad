// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.rendering.pipes

import com.osucad.framework.graphics.rendering.RenderGroup
import com.osucad.framework.graphics.rendering.Renderer

data class RenderGroupInstruction(val group: RenderGroup, ) : Instruction {
    override val pipe get() = RenderGroupPipe
}

class RenderGroupPipe(private val renderer: Renderer) : InstructionPipe<RenderGroupInstruction> {
    companion object : RenderPipeKey<RenderGroupPipe>(::RenderGroupPipe)

    override fun execute(instruction: RenderGroupInstruction) {
        renderer.render(instruction.group)
    }
}
