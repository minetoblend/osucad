// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.rendering.pipes

import com.osucad.framework.events.Event
import com.osucad.framework.events.EventSource
import com.osucad.framework.utils.Disposable

class InstructionSet : Disposable {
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

    val onDispose: EventSource<InstructionSet>
        field = Event()

    override var isDisposed = false
        private set

    override fun dispose() {
        if (isDisposed)
            return

        isDisposed = true
        instructions.clear()
        onDispose(this)
        onDispose.removeAllListeners()
    }
}
