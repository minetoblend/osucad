// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2027 Marvin Schürz

package com.osucad.framework.graphics.text

import com.osucad.framework.math.Color4

fun annotatedString(block: AnnotatedString.Builder.() -> Unit): AnnotatedString =
    AnnotatedString.Builder().apply(block).build()

/** A text where parts of it can have their own style. */
@ConsistentCopyVisibility
data class AnnotatedString internal constructor(
    val text: String,
    val spans: List<Span>,
) : CharSequence by text {
    override fun toString(): String = text

    override fun subSequence(startIndex: Int, endIndex: Int) = AnnotatedString(
        text.substring(startIndex, endIndex),
        spans.mapNotNull { span ->
            val start = maxOf(span.start, startIndex)
            val end = minOf(span.end, endIndex)
            if (start < end) Span(span.style, start - startIndex, end - startIndex) else null
        },
    )

    class Builder {
        @PublishedApi
        internal var currentStyle: SpanStyle? = null
        private val stringBuilder = StringBuilder()
        private val spans = mutableListOf<Span>()

        inline fun withStyle(style: SpanStyle, block: Builder.() -> Unit) {
            val oldStyle = currentStyle
            try {
                currentStyle = style.inheritFrom(currentStyle)
                block()
            } finally {
                currentStyle = oldStyle
            }
        }

        inline fun withStyle(font: FontSpec? = null, size: Float? = null, color: Color4? = null, block: Builder.() -> Unit) {
            withStyle(SpanStyle(font, size, color), block)
        }

        fun append(text: String) {
            if (text.isEmpty()) return
            val start = stringBuilder.length
            stringBuilder.append(text)
            currentStyle?.let { spans += Span(it, start, stringBuilder.length) }
        }

        internal fun build(): AnnotatedString = AnnotatedString(stringBuilder.toString(), spans.toList())
    }

    data class Span(val style: SpanStyle, val start: Int, val end: Int)
}

/** How a part of an [AnnotatedString] looks. */
data class SpanStyle(
    val font: FontSpec? = null,
    val size: Float? = null,
    val color: Color4? = null,
) {
    fun inheritFrom(other: SpanStyle?) = SpanStyle(
        font = font ?: other?.font,
        size = size ?: other?.size,
        color = color ?: other?.color,
    )
}
