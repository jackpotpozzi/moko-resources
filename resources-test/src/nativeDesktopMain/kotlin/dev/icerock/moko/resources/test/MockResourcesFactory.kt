/*
 * Copyright 2025 IceRock MAG Inc. Use of this source code is governed by the Apache 2.0 license.
 */

package dev.icerock.moko.resources.test

import dev.icerock.moko.graphics.Color
import dev.icerock.moko.resources.ColorResource
import dev.icerock.moko.resources.FileResource
import dev.icerock.moko.resources.FontResource
import dev.icerock.moko.resources.ImageResource
import dev.icerock.moko.resources.StringResource

actual fun createImageResourceMock(): ImageResource =
    ImageResource(filePath = "")

actual fun createStringResourceMock(): StringResource =
    StringResource(key = "", localizedStrings = emptyMap())

actual fun createFileResourceMock(): FileResource =
    FileResource(filePath = "")

actual fun createFontResourceMock(): FontResource =
    FontResource(filePath = "")

actual fun createColorResourceMock(): ColorResource =
    ColorResource(lightColor = Color(0x0), darkColor = Color(0x0))
