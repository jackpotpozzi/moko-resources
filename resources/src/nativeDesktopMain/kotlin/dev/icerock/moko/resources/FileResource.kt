/*
 * Copyright 2025 IceRock MAG Inc. Use of this source code is governed by the Apache 2.0 license.
 */

package dev.icerock.moko.resources

import dev.icerock.moko.resources.internal.ResourcePathResolver
import dev.icerock.moko.resources.internal.readFileBytes

actual open class FileResource(
    val filePath: String
) {
    open val resolvedPath: String
        get() = ResourcePathResolver.resolve(filePath)

    fun readBytes(): ByteArray = readFileBytes(resolvedPath)

    fun readText(): String = readBytes().decodeToString()

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false

        other as FileResource

        return filePath == other.filePath
    }

    override fun hashCode(): Int = filePath.hashCode()
}
