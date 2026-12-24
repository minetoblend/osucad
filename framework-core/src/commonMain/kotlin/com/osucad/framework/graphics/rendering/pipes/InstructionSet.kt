// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.rendering.pipes

class InstructionSet {
    val instructions: List<Instruction>
        field = mutableListOf()

    fun reset() {
        instructions.clear()
    }

    operator fun plusAssign(instruction: Instruction) {
        instructions += instruction
    }

    inline fun forEach(block: (Instruction) -> Unit) {
        for (i in instructions.indices)
            block(instructions[i])
    }
}
