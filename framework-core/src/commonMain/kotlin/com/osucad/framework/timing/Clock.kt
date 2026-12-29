// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.timing

interface Clock {
    val time: Milliseconds
    val rate: Double
    val isRunning: Boolean
}

interface FrameBasedClock : Clock {
    val elapsed: Milliseconds

    fun processFrame()
}

