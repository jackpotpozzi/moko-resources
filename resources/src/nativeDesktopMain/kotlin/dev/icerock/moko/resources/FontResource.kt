/*
 * Copyright 2025 IceRock MAG Inc. Use of this source code is governed by the Apache 2.0 license.
 */

package dev.icerock.moko.resources

import dev.icerock.moko.resources.internal.ResourcePathResolver
import dev.icerock.moko.resources.internal.readFileBytes

actual data class FontResource(
    val filePath: String
) {
    val resolvedPath: String
        get() = ResourcePathResolver.resolve(filePath)

    fun readBytes(): ByteArray = readFileBytes(resolvedPath)
}
