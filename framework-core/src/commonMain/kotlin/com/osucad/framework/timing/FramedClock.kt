// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.timing

class FramedClock(
    val source: Clock,
) : FrameBasedClock {
    override fun processFrame() {
        val now = source.time
        elapsed = now - time
        time = now
    }

    override var time: Milliseconds = source.time
        private set

    override val rate: Double
        get() = source.rate

    override val isRunning: Boolean
        get() = source.isRunning

    override var elapsed: Milliseconds = Zero
        private set
}
