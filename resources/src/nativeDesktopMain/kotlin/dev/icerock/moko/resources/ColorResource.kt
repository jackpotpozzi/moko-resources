/*
 * Copyright 2025 IceRock MAG Inc. Use of this source code is governed by the Apache 2.0 license.
 */

package dev.icerock.moko.resources

import dev.icerock.moko.graphics.Color

actual data class ColorResource(
    val lightColor: Color,
    val darkColor: Color
) {
    fun getColor(isDark: Boolean = false): Color = if (isDark) darkColor else lightColor
}
