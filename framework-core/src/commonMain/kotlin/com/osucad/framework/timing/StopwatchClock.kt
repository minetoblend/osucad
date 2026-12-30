// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.timing

import kotlin.time.DurationUnit
import kotlin.time.TimeMark
import kotlin.time.TimeSource

class StopwatchClock(start: Boolean = false) : Clock {
    private var startMark: TimeMark? = null
    private var accumulated: Double = 0.0

    private var seekOffset: Double = 0.0
    private var rateChangeUsed: Double = 0.0
    private var rateChangeAccumulated: Double = 0.0
    private var backingRate: Double = 1.0

    init {
        if (start) start()
    }

    override val isRunning: Boolean get() = startMark != null

    private val stopwatchMilliseconds: Double
        get() = accumulated + (startMark?.elapsedNow()?.toDouble(DurationUnit.MILLISECONDS) ?: 0.0)

    private val stopwatchCurrentTime: Double
        get() = (stopwatchMilliseconds - rateChangeUsed) * backingRate + rateChangeAccumulated

    override val time: Milliseconds get() = Milliseconds(stopwatchCurrentTime + seekOffset)

    override var rate: Double
        get() = backingRate
        set(value) {
            if (backingRate == value) return
            rateChangeAccumulated += (stopwatchMilliseconds - rateChangeUsed) * backingRate
            rateChangeUsed = stopwatchMilliseconds
            backingRate = value
        }

    fun start() {
        if (startMark == null) startMark = TimeSource.Monotonic.markNow()
    }

    fun stop() {
        startMark?.let {
            accumulated += it.elapsedNow().toDouble(DurationUnit.MILLISECONDS)
            startMark = null
        }
    }

    fun reset() {
        resetAccumulatedRate()
        resetStopwatch()
    }

    fun restart() {
        resetAccumulatedRate()
        resetStopwatch()
        start()
    }

    fun resetSpeedAdjustments() {
        rate = 1.0
    }

    fun seek(position: Milliseconds): Boolean {
        seekOffset = position.value - stopwatchCurrentTime
        return true
    }

    private fun resetStopwatch() {
        startMark = null
        accumulated = 0.0
        seekOffset = 0.0
    }

    private fun resetAccumulatedRate() {
        rateChangeAccumulated = 0.0
        rateChangeUsed = 0.0
    }
}
