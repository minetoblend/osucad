// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.timing

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

class SchedulerTest {
    private val log = mutableListOf<String>()

    private val clock = ManualClock()

    private val scheduler = Scheduler(clock)

    private fun updateAt(time: Int) {
        clock.time = time.ms
        scheduler.update()
    }

    /** Checks what was logged since the last call. */
    private fun assertLogged(vararg expected: String) {
        assertEquals(expected.toList(), log.toList())
        log.clear()
    }

    @Test
    fun tasksRunOnceOnTheNextUpdate() {
        scheduler.add { log += "a" }
        scheduler.add { log += "b" }
        assertLogged()

        updateAt(0)
        assertLogged("a", "b")

        updateAt(100)
        assertLogged()
    }

    @Test
    fun delayedTasksRunOnceTheyAreDue() {
        clock.time = 1000.ms
        scheduler.addDelayed(100.ms) { log += "a" }

        updateAt(1099)
        assertLogged()

        updateAt(1100)
        assertLogged("a")

        updateAt(2000)
        assertLogged()
    }

    @Test
    fun dueTasksRunInOrder() {
        scheduler.addDelayed(300.ms) { log += "300" }
        scheduler.addDelayed(100.ms) { log += "100 first" }
        scheduler.addDelayed(200.ms) { log += "200" }
        scheduler.addDelayed(100.ms) { log += "100 second" }
        scheduler.addDelayed(100.ms) { log += "100 third" }

        updateAt(500)

        assertLogged("100 first", "100 second", "100 third", "200", "300")
    }

    @Test
    fun repeatingTasksRunEveryInterval() {
        scheduler.addDelayed(100.ms, repeat = true) { log += "a" }

        updateAt(50)
        assertLogged()

        updateAt(110)
        assertLogged("a")

        // measured from when it was due, not from when it ran
        updateAt(199)
        assertLogged()
        updateAt(200)
        assertLogged("a")
    }

    @Test
    fun repeatingTasksCatchUpOncePerUpdate() {
        scheduler.addDelayed(100.ms, repeat = true) { log += "a" }

        updateAt(350)
        assertLogged("a")
        updateAt(350)
        assertLogged("a")
        updateAt(350)
        assertLogged("a")
        updateAt(350)
        assertLogged()

        updateAt(400)
        assertLogged("a")
    }

    @Test
    fun repeatingTasksCanSkipMissedRuns() {
        val task = scheduler.addDelayed(100.ms, repeat = true) { log += "a" }
        task.performRepeatCatchUpExecutions = false

        updateAt(350)
        assertLogged("a")
        updateAt(449)
        assertLogged()
        updateAt(450)
        assertLogged("a")
    }

    @Test
    fun repeatingWithoutADelayRunsOnEveryUpdate() {
        val task = scheduler.addDelayed(Milliseconds.Zero, repeat = true) { log += "a" }

        updateAt(0)
        assertLogged("a")
        updateAt(0)
        assertLogged("a")

        task.cancel()
        updateAt(10)
        assertLogged()
    }

    @Test
    fun cancelledTasksDoNotRun() {
        val once = scheduler.addDelayed(100.ms) { log += "once" }
        val repeating = scheduler.addDelayed(100.ms, repeat = true) { log += "repeating" }
        assertFalse(repeating.cancelled)

        updateAt(50)
        once.cancel()
        updateAt(100)
        assertLogged("repeating")

        repeating.cancel()
        assertTrue(repeating.cancelled)
        updateAt(200)
        updateAt(300)
        assertLogged()
    }

    @Test
    fun cancelledRepeatingTasksAreRemoved() {
        val task = scheduler.addDelayed(100.ms, repeat = true) {}
        updateAt(100)
        task.cancel()

        updateAt(200)

        clock.time = 300.ms
        assertEquals(0, scheduler.update())
    }

    @Test
    fun tasksCanCancelThemselves() {
        lateinit var task: ScheduledTask
        var runs = 0
        task = scheduler.addDelayed(100.ms, repeat = true) {
            if (++runs == 2) task.cancel()
        }

        for (time in 100..500 step 100) updateAt(time)

        assertEquals(2, runs)
    }

    @Test
    fun tasksCanCancelOthersInTheSameUpdate() {
        lateinit var second: ScheduledTask
        scheduler.addDelayed(100.ms) {
            log += "first"
            second.cancel()
        }
        second = scheduler.addDelayed(100.ms) { log += "second" }

        updateAt(100)
        updateAt(200)

        assertLogged("first")
    }

    @Test
    fun tasksAddedDuringAnUpdateWaitForTheNextOne() {
        fun addAgain() {
            log += "a"
            scheduler.add { addAgain() }
        }
        scheduler.add { addAgain() }
        scheduler.add {
            log += "b"
            scheduler.addDelayed(Milliseconds.Zero) { log += "delayed" }
        }

        updateAt(0)
        assertLogged("a", "b")

        updateAt(0)
        assertLogged("a", "delayed")
    }

    @Test
    fun addOnceIgnoresTasksThatAreAlreadyWaiting() {
        val task: () -> Unit = { log += "a" }

        assertTrue(scheduler.addOnce(task))
        assertFalse(scheduler.addOnce(task))
        updateAt(0)
        assertLogged("a")

        assertTrue(scheduler.addOnce(task))
        updateAt(0)
        assertLogged("a")
    }

    @Test
    fun tasksCanBeRunEarly() {
        val task = scheduler.addDelayed(100.ms) { log += "a" }

        task.runTask()
        assertLogged("a")
        assertTrue(task.completed)

        updateAt(100)
        assertLogged()
        assertFailsWith<IllegalStateException> { task.runTask() }
    }

    @Test
    fun cancelledTasksCannotBeRunManually() {
        val task = scheduler.addDelayed(100.ms) { log += "a" }
        task.cancel()

        assertFailsWith<IllegalStateException> { task.runTask() }
        assertLogged()
    }

    @Test
    fun delaysStartWhenTheFirstClockIsSet() {
        val scheduler = Scheduler(null)
        scheduler.addDelayed(100.ms) { log += "a" }
        clock.time = 1000.ms
        scheduler.updateClock(clock)

        clock.time = 1099.ms
        scheduler.update()
        assertLogged()

        clock.time = 1100.ms
        scheduler.update()
        assertLogged("a")
    }

    @Test
    fun durationsKeepFractionsOfAMillisecond() {
        assertEquals(1500.0, 1.5.seconds.toMilliseconds().value)
        assertEquals(1000.0 / 60, (1.seconds / 60).toMilliseconds().value, absoluteTolerance = 1e-5)
    }
}
