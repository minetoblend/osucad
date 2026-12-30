// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics

import com.osucad.framework.di.MutableDependencyContainer
import com.osucad.framework.timing.FramedClock
import com.osucad.framework.timing.ManualClock
import com.osucad.framework.timing.ms
import kotlin.test.Test
import kotlin.test.assertEquals

class DrawableSchedulerTest {
    private val log = mutableListOf<String>()

    private val source = ManualClock()

    private val testClock = FramedClock(source)

    private inner class LoggingDrawable : Drawable() {
        override fun loadComplete() {
            super.loadComplete()
            log += "loadComplete"
        }

        override fun update() {
            super.update()
            log += "update"
        }
    }

    private fun Drawable.loadForTest() = load(testClock, MutableDependencyContainer())

    private fun Drawable.updateAt(time: Int) {
        source.time = time.ms
        testClock.processFrame()
        updateSubTree()
    }

    @Test
    fun scheduledTasksRunBeforeUpdate() {
        val drawable = LoggingDrawable()
        drawable.loadForTest()
        drawable.scheduler.add { log += "task" }

        drawable.updateAt(0)

        assertEquals(listOf("loadComplete", "task", "update"), log.toList())
    }

    @Test
    fun delaysAddedBeforeLoadingStartOnLoad() {
        val drawable = Container()
        drawable.scheduler.addDelayed(100.ms) { log += "task" }
        source.time = 1000.ms
        testClock.processFrame()
        drawable.loadForTest()

        drawable.updateAt(1099)
        assertEquals(emptyList(), log.toList())

        drawable.updateAt(1100)
        assertEquals(listOf("task"), log.toList())
    }

    @Test
    fun hiddenDrawablesDoNotRunTasks() {
        val child = Container()
        val parent = Container()
        parent.add(child)
        parent.loadForTest()
        child.scheduler.addDelayed(100.ms) { log += "task" }

        parent.visible = false
        parent.updateAt(200)
        assertEquals(emptyList(), log.toList())

        parent.visible = true
        parent.updateAt(210)
        assertEquals(listOf("task"), log.toList())
    }

    @Test
    fun schedulersFollowTheClockOfTheirDrawable() {
        val drawable = Container()
        val firstSource = ManualClock(5000.ms)
        val secondSource = ManualClock(100.ms)
        drawable.clock = FramedClock(firstSource)
        drawable.scheduler
        drawable.loadForTest()
        assertEquals(5000.ms, drawable.time)

        val second = FramedClock(secondSource)
        drawable.clock = second
        assertEquals(100.ms, drawable.time)
        drawable.scheduler.addDelayed(50.ms) { log += "task" }

        drawable.updateAt(10_000)
        assertEquals(emptyList(), log.toList())

        secondSource.time = 150.ms
        second.processFrame()
        drawable.updateAt(10_000)
        assertEquals(listOf("task"), log.toList())
    }
}
