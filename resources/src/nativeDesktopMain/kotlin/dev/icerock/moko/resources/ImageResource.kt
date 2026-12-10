/*
 * Copyright 2025 IceRock MAG Inc. Use of this source code is governed by the Apache 2.0 license.
 */

package dev.icerock.moko.resources

import dev.icerock.moko.resources.internal.ResourcePathResolver
import dev.icerock.moko.resources.internal.readFileBytes

actual data class ImageResource(
    val filePath: String,
    val darkFilePath: String? = null
) {
    val resolvedPath: String
        get() = ResourcePathResolver.resolve(filePath)

    fun getThemedPath(isDark: Boolean): String {
        val target = if (isDark) (darkFilePath ?: filePath) else filePath
        return ResourcePathResolver.resolve(target)
    }

    fun readBytes(isDark: Boolean = false): ByteArray = readFileBytes(getThemedPath(isDark))
}
