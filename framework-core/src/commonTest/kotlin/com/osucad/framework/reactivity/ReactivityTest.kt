// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.reactivity

import kotlin.test.Test
import kotlin.test.assertEquals

class ReactivityTest {
    @Test
    fun testEffect() {
        var count by Ref(0)

        var notified = 0

        effect {
            count
            notified++
        }

        count++

        assertEquals(2, notified)

        count = 1

        assertEquals(2, notified)
    }

    @Test
    fun testDynamicDeps() {
        var a by Ref(0)
        var b by Ref(1)
        var readA by Ref(true)

        var notified = 0

        effect {
            if (readA) {
                a
            } else {
                b
            }

            notified++
        }

        a++
        assertEquals(2, notified)

        b++
        assertEquals(2, notified)

        readA = false
        assertEquals(3, notified)

        a++
        assertEquals(3, notified)

        b++
        assertEquals(4, notified)
    }

    @Test
    fun testCleanup() {
        var count by Ref(0)

        var cleanups = 0

        effectWithCleanup {
            count

            {
                cleanups++
            }
        }

        assertEquals(0, cleanups)

        count++

        assertEquals(1, cleanups)
    }

    @Test
    fun testNestedEffects() {
        var count by Ref(0)
        var childRuns = 0
        var cleanups = 0

        effect {
            count

            effectWithCleanup {
                count
                childRuns++

                { cleanups++ }
            }
        }

        assertEquals(1, childRuns)
        assertEquals(0, cleanups)

        count++
        assertEquals(2, childRuns)
        assertEquals(1, cleanups)

        count++
        assertEquals(3, childRuns)
        assertEquals(2, cleanups)
    }

    @Test
    fun testComputed() {
        var count by Ref(0)
        var runs = 0

        val double by computed {
            runs++
            count * 2
        }

        assertEquals(0, runs)
        assertEquals(0, double)
        assertEquals(1, runs) // triggered by access above

        count = 1

        assertEquals(1, runs)
        assertEquals(2, double)
        assertEquals(2, runs) // triggered by access above

        count = 20
        count = 20

        assertEquals(2, runs)
        assertEquals(40, double)
        assertEquals(3, runs) // triggered by access above
    }

    @Test
    fun diamondTest() {
        var a by Ref(1)
        val b by computed { a + 1 }
        val c by computed { a * 2 }
        var dRuns = 0
        val d = computed {
            dRuns++
            b + c
        }
        val seen = mutableListOf<Int>()
        effect {
            seen += d.value
        }

        assertEquals(1, dRuns)
        assertEquals([4], seen)

        a = 2

        assertEquals(2, dRuns)
        assertEquals([4, 7], seen)
    }

    @Test
    fun testEffectScopes() {
        val scope = EffectScope()
        var count by Ref(0)

        var runs = 0
        scope.run {
            effect {
                count
                runs++
            }
        }

        assertEquals(1, runs)

        count++
        assertEquals(2, runs)

        scope.dispose()

        count++
        assertEquals(2, runs)
    }

    @Test
    fun testEffectScopeInsideEffect() {
        var trigger by Ref(0)
        var count by Ref(0)
        var innerRuns = 0

        effect {
            trigger
            effectScope {
                effect { count; innerRuns++ }
            }
        }
        assertEquals(1, innerRuns)

        trigger++
        assertEquals(2, innerRuns)

        count++
        assertEquals(3, innerRuns)
    }
}
