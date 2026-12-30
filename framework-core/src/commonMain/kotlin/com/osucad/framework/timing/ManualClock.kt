// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.timing

class ManualClock(
    override var time: Milliseconds = Zero,
    override var rate: Double = 1.0,
    override val isRunning: Boolean = true,
) : Clock
