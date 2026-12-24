// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.rendering.pipes

import com.osucad.framework.graphics.Drawable

interface RenderPipe

interface DrawablePipe<in T : Drawable> : RenderPipe {
    fun draw(drawable: T, instructionSet: InstructionSet)
}

interface InstructionPipe<I : Instruction> : RenderPipe {
    fun execute(instruction: I)
}