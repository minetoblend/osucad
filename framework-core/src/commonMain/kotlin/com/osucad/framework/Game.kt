// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework

import com.osucad.framework.graphics.Container

abstract class Game : Container() {
    init {
        size = Fill
    }
}
