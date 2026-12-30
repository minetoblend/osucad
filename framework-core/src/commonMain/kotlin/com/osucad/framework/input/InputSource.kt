// SPDX-License-Identifier: AGPL-3.0-only
// SPDX-FileCopyrightText: 2026 Marvin Schürz

package com.osucad.framework.input

import com.osucad.framework.events.EventSource

interface InputSource {
    val onPointerEvent: EventSource<PointerEvent>
}
