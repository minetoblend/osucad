// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.graphics.webgl

import web.gl.GLenum

internal fun GLenum.toInt() = unsafeCast<JsNumber>().toInt()

private const val GL_TEXTURE0 = 0x84C0

internal fun textureUnit(unit: Int): GLenum = (GL_TEXTURE0 + unit).toJsNumber().unsafeCast()
