// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.di

import com.osucad.framework.graphics.Container
import com.osucad.framework.graphics.Drawable
import com.osucad.framework.timing.FramedClock
import com.osucad.framework.timing.ManualClock
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertSame

class DependencyInjectionTest {
    private interface Service

    private class Foo(val name: String = "") : Service

    private class Consumer : Drawable() {
        val foo by inject<Foo>()
        val optional by inject<Foo?>()
    }

    /** Provides [provided] to its children, then adds [content] while loading. */
    private class Provider(
        private val provided: Foo,
        private vararg val content: Drawable,
    ) : Container() {
        val own by inject<Foo?>()

        override suspend fun load() {
            super.load()
            provide(provided)
            addAll(content.asIterable())
        }
    }

    private val testClock = FramedClock(ManualClock())

    private fun Drawable.loadWith(vararg provided: Foo) {
        val dependencies = MutableDependencyContainer()
        for (foo in provided) dependencies.provide(foo)
        load(testClock, dependencies)
    }

    @Test
    fun keysIgnoreOnlyTheOuterNullability() {
        assertEquals(dependencyKeyOf<Foo>(), dependencyKeyOf<Foo?>())
        assertEquals(dependencyKeyOf<Foo>().hashCode(), dependencyKeyOf<Foo?>().hashCode())
        assertNotEquals(dependencyKeyOf<Foo>(), dependencyKeyOf<Service>())
        assertNotEquals(dependencyKeyOf<List<Foo>>(), dependencyKeyOf<List<Service>>())
        assertNotEquals(dependencyKeyOf<List<Foo>>(), dependencyKeyOf<List<Foo?>>())
    }

    @Test
    fun containersFallBackToTheirParent() {
        val outer = Foo("outer")
        val inner = Foo("inner")
        val parent = MutableDependencyContainer().apply { provide(outer) }
        val child = MutableDependencyContainer(parent)
        assertSame(outer, child.find<Foo>())

        child.provide(inner)

        assertSame(inner, child.find<Foo>())
        assertSame(outer, parent.find<Foo>())
        assertNull(child.find<Service>())
    }

    @Test
    fun dependenciesCanBeProvidedAsASupertype() {
        val foo = Foo()
        val dependencies = MutableDependencyContainer().apply { provide<Service>(foo) }

        assertSame(foo, dependencies.find<Service>())
        assertNull(dependencies.find<Foo>())
    }

    @Test
    fun injectsRequiredAndOptionalDependencies() {
        val foo = Foo()
        val consumer = Consumer()

        consumer.loadWith(foo)

        assertSame(foo, consumer.foo)
        assertSame(foo, consumer.optional)
    }

    @Test
    fun missingDependencies() {
        val consumer = Consumer()
        consumer.loadWith()

        assertNull(consumer.optional)
        assertFailsWith<IllegalStateException> { consumer.foo }
        // has to keep failing instead of returning null the second time
        assertFailsWith<IllegalStateException> { consumer.foo }
    }

    @Test
    fun injectingBeforeLoadFails() {
        val consumer = Consumer()
        assertFailsWith<IllegalStateException> { consumer.foo }

        val foo = Foo()
        consumer.loadWith(foo)

        assertSame(foo, consumer.foo)
    }

    @Test
    fun dependenciesReachNestedChildren() {
        val foo = Foo()
        val consumer = Consumer()
        val root = Container { children = [Container { children = [consumer] }] }

        root.loadWith(foo)

        assertSame(foo, consumer.foo)
    }

    @Test
    fun childrenAddedAfterLoadingReceiveDependencies() {
        val outer = Foo("outer")
        val inner = Foo("inner")
        val inContainer = Consumer()
        val inProvider = Consumer()
        val container = Container()
        val provider = Provider(inner)
        container.loadWith(outer)
        provider.loadWith(outer)

        container.add(inContainer)
        provider.add(inProvider)

        assertSame(outer, inContainer.foo)
        assertSame(inner, inProvider.foo)
    }

    @Test
    fun providedDependenciesAreOnlyVisibleToChildren() {
        val outer = Foo("outer")
        val inner = Foo("inner")
        val child = Consumer()
        val sibling = Consumer()
        val provider = Provider(inner, child)
        val root = Container { children = [provider, sibling] }

        root.loadWith(outer)

        assertSame(inner, child.foo)
        assertSame(outer, provider.own)
        assertSame(outer, sibling.foo)
    }

    @Test
    fun childrenAddedBeforeLoadingSeeWhatIsProvidedInLoad() {
        val inner = Foo("inner")
        val child = Consumer()
        val provider = Provider(inner).apply { add(child) }

        provider.loadWith(Foo("outer"))

        assertSame(inner, child.foo)
    }

    @Test
    fun loadComponentAsyncPassesDependencies() = runTest {
        class SuspendingConsumer : Drawable() {
            val foo by inject<Foo>()
            var fooInLoad: Foo? = null

            override suspend fun load() {
                yield()
                fooInLoad = foo
            }
        }

        val inner = Foo("inner")
        val provider = Provider(inner)
        provider.loadWith()

        val consumer = provider.loadComponentAsync(SuspendingConsumer())
        provider.add(consumer)

        assertSame(inner, consumer.fooInLoad)
    }
}
