// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.di

import com.osucad.framework.graphics.Drawable
import com.osucad.framework.utils.className
import kotlin.properties.ReadOnlyProperty
import kotlin.reflect.KProperty
import kotlin.reflect.KType
import kotlin.reflect.typeOf

data class DependencyKey(val type: KType)

// T is always nullable cuz kotlin can only widen the generic to nullable but not narrow it to non-null
// see Drawable.inject for why this is needed
inline fun <reified T> dependencyKeyOf() = DependencyKey(typeOf<T?>())

interface DependencyContainer {
    fun resolve(key: DependencyKey): Any?
}

inline fun <reified T : Any> DependencyContainer.find(): T? = resolve(dependencyKeyOf<T>()) as? T

class MutableDependencyContainer(
    private val parent: DependencyContainer? = null,
) : DependencyContainer {
    private val dependencies = HashMap<DependencyKey, Any>()

    override fun resolve(key: DependencyKey): Any? = dependencies[key] ?: parent?.resolve(key)

    fun provide(key: DependencyKey, value: Any) {
        dependencies[key] = value
    }

    inline fun <reified T : Any> provide(value: T) {
        provide(dependencyKeyOf<T>(), value)
    }
}

class InjectedProperty<T>(
    val key: DependencyKey,
    val required: Boolean,
) : ReadOnlyProperty<Drawable, T> {
    private var value: T? = null
    private var initialized = false

    override fun getValue(thisRef: Drawable, property: KProperty<*>): T {
        if (!initialized) {
            val dependencies = thisRef.dependencies
                ?: error("Cannot access injected properties on an unloaded ${thisRef.className}.${property.name}")

            @Suppress("UNCHECKED_CAST")
            value = dependencies.resolve(key) as? T

            if (required && value == null)
                error("Missing required dependency: ${thisRef.className}.${property.name} ($key)")

            initialized = true
        }

        @Suppress("UNCHECKED_CAST")
        return value as T
    }
}
