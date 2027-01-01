// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.rendering.pipes

import com.osucad.framework.graphics.Drawable
import com.osucad.framework.graphics.effects.Effect

interface RenderPipe

interface DrawablePipe<in T : Drawable> : RenderPipe {
    fun addRenderable(drawable: T, instructionSet: InstructionSet)

    fun updateRenderable(drawable: T)

    fun validateRenderable(drawable: T): Boolean
}

interface InstructionPipe<I : Instruction> : RenderPipe {
    fun execute(instruction: I)
}

interface EffectPipe<E : Effect> : RenderPipe {
    fun push(effect: E, drawable: Drawable, instructionSet: InstructionSet)
    fun pop(effect: E, drawable: Drawable, instructionSet: InstructionSet)
    fun update(effect: E, drawable: Drawable, instructionSet: InstructionSet) {}
}
