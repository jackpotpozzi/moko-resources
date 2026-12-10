/*
 * Copyright 2025 IceRock MAG Inc. Use of this source code is governed by the Apache 2.0 license.
 */

package dev.icerock.moko.resources

import dev.icerock.moko.resources.internal.ResourcePathResolver
import dev.icerock.moko.resources.internal.fileExists

actual fun ResourceContainer<ImageResource>.getImageByFileName(
    fileName: String
): ImageResource? {
    values().firstOrNull { it.filePath.substringAfterLast('/') == fileName }?.let { return it }

    val relativePath = "images/$fileName"
    return if (fileExists(ResourcePathResolver.resolve(relativePath))) {
        ImageResource(filePath = relativePath)
    } else {
        null
    }
}

actual fun ResourceContainer<AssetResource>.getAssetByFilePath(
    filePath: String
): AssetResource? {
    val originalPath: String = filePath.removeFirstSlash()
    values().firstOrNull { it.originalPath == originalPath }?.let { return it }

    return AssetResource(
        originalPath = originalPath,
        filePath = "assets/$originalPath"
    )
}
