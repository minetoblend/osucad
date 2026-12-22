package com.osucad.framework.graphics.webgl

import web.gl.GLenum

internal fun GLenum.toInt() = unsafeCast<JsNumber>().toInt()

private const val GL_TEXTURE0 = 0x84C0

internal fun textureUnit(unit: Int): GLenum = (GL_TEXTURE0 + unit).toJsNumber().unsafeCast()