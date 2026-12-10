/*
 * Copyright 2025 IceRock MAG Inc. Use of this source code is governed by the Apache 2.0 license.
 */

package dev.icerock.moko.resources

actual class AssetResource(
    actual val originalPath: String,
    filePath: String
) : FileResource(filePath) {

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is AssetResource) return false

        return originalPath == other.originalPath
    }

    override fun hashCode(): Int = originalPath.hashCode()
}
