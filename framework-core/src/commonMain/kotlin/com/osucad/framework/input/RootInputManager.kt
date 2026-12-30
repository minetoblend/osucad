// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.input

class RootInputManager(
    private val inputSource: InputSource
) : InputManager() {
    override fun loadComplete() {
        super.loadComplete()

        inputSource.onPointerEvent += ::enqueue
    }
}
