// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.rendering.shaders

import com.osucad.framework.graphics.rendering.Buffer
import com.osucad.framework.graphics.rendering.BufferUsage
import com.osucad.framework.graphics.rendering.NativeBuffer
import com.osucad.framework.math.*
import com.osucad.framework.utils.DisposableScope
import com.osucad.framework.utils.disposableScope
import com.osucad.framework.utils.throwIfDisposed
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

abstract class UniformGroup(
    val name: String,
) : DisposableScope by disposableScope() {
    private lateinit var _buffer: Buffer

    internal val buffer: Buffer
        get() {
            if (!::_buffer.isInitialized)
                _buffer = buildBuffer()

            return _buffer
        }

    val byteSize get() = buffer.byteSize

    private val uniforms = mutableListOf<UniformMember<*>>()

    private fun buildBuffer(): Buffer {
        check(uniforms.isNotEmpty())
        val last = uniforms.last()
        val size = (last.offset + last.type.std140Size) align 16

        return Buffer(
            data = NativeBuffer(size).also { buffer ->
                for (uniform in uniforms) {
                    uniform.type.writeValue(buffer, uniform.offset, uniform.value)
                }
            },
            usage = BufferUsage.Uniform,
            isStatic = false,
        )
    }

    private fun <T : Any> uniform(
        name: String,
        type: UniformType<T>,
        initialValue: T,
    ): Uniform<T> {
        check(!::_buffer.isInitialized) { "Cannot add uniforms after buffer construction" }



        return Uniform(
            name = name,
            offset = computeNextOffset(type),
            type = type,
            initialValue = initialValue,
        ).also {
            uniforms += it
        }
    }

    private fun <T : Any> uniformArray(
        name: String,
        elementType: UniformType<T>,
        size: Int,
        initialValue: T,
    ): UniformArray<T> {
        check(!::_buffer.isInitialized) { "Cannot add uniforms after buffer construction" }

        val type = UniformType.Array(elementType, size)

        return UniformArray(
            owner = this,
            name = name,
            offset = computeNextOffset(type),
            type = type,
            initialValue = initialValue,
        ).also {
            uniforms += it
        }
    }

    protected fun f32(name: String, initialValue: Float = 0f) = uniform(name, F32, initialValue)
    protected fun i32(name: String, initialValue: Int = 0) = uniform(name, I32, initialValue)
    protected fun vec2(name: String, initialValue: Vector2 = Vector2.Zero) = uniform(name, Vec2, initialValue)
    protected fun vec3(name: String, initialValue: Vector3 = Vector3.Zero) = uniform(name, Vec3, initialValue)
    protected fun vec4(name: String, initialValue: Vector4 = Vector4.Zero) = uniform(name, Vec4, initialValue)
    protected fun color(name: String, initialValue: Color4 = Color4.White, premultiplied: Boolean = false) =
        uniform(name, if (premultiplied) UniformType.PremultipliedColor else Color, initialValue)

    protected fun mat3(name: String, initialValue: Matrix = Matrix.Identity) = uniform(name, Mat3, initialValue)
    protected fun mat4(name: String, initialValue: Matrix4 = Matrix4.Identity) = uniform(name, Mat4, initialValue)

    protected fun f32Array(name: String, size: Int, initialValue: Float = 0f) = uniformArray(name, UniformType.F32, size, initialValue)
    protected fun vec4Array(name: String, size: Int, initialValue: Vector4 = Zero) = uniformArray(name, UniformType.Vec4, size, initialValue)
    protected fun mat3Array(name: String, size: Int, initialValue: Matrix = Matrix.Identity) = uniformArray(name, UniformType.Mat3, size, initialValue)

    private fun computeNextOffset(type: UniformType<*>): Int = when (val lastUniform = uniforms.lastOrNull()) {
        null -> 0
        else -> {
            val min = lastUniform.offset + lastUniform.type.std140Size

            min align type.alignment
        }
    }

    init {
        onDispose += {
            if (::_buffer.isInitialized)
                _buffer.dispose()

            uniforms.clear()
        }
    }
}

internal infix fun Int.align(alignment: Int): Int = (this + alignment - 1) / alignment * alignment

sealed class UniformMember<T: Any> {
    abstract val name: String
    abstract val offset: Int
    abstract val type: UniformType<T>
    internal abstract val value: T
}

class Uniform<T : Any>(
    override val name: String,
    override val offset: Int,
    override val type: UniformType<T>,
    initialValue: T,
) : UniformMember<T>(), ReadWriteProperty<UniformGroup, T> {
    override var value: T = type.copyValue(initialValue)
        private set

    override fun getValue(
        thisRef: UniformGroup,
        property: KProperty<*>
    ): T {
        return type.copyValue(value)
    }

    override fun setValue(
        thisRef: UniformGroup,
        property: KProperty<*>,
        value: T
    ) {
        if (value == this.value)
            return

        thisRef.throwIfDisposed()

        this.value = type.copyValue(value)

        type.writeValue(thisRef.buffer.data, offset, value)
        thisRef.buffer.invalidate()
    }
}

class UniformArray<T : Any>(
    private val owner: UniformGroup,
    override val name: String,
    override val offset: Int,
    override val type: UniformType.Array<T>,
    initialValue: T,
) : UniformMember<List<T>>() {
    private val elementType = type.elementType

    override var value: MutableList<T> = MutableList(type.size) { elementType.copyValue(initialValue) }
        private set

    operator fun get(index: Int): T = elementType.copyValue(this.value[index])

    operator fun set(index: Int, value: T) {
        owner.throwIfDisposed()

        if (this.value[index] == value)
            return

        val copy = elementType.copyValue(value)

        this.value[index] = copy
        elementType.writeValue(owner.buffer.data, offset + index * type.stride, copy)
        owner.buffer.invalidate()
    }
}
