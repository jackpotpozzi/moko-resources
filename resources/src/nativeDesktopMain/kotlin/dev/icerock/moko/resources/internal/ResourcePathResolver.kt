/*
 * Copyright 2025 IceRock MAG Inc. Use of this source code is governed by the Apache 2.0 license.
 */

package dev.icerock.moko.resources.internal

internal object ResourcePathResolver {
    const val RESOURCES_DIR_NAME = "moko-resources"

    fun resolve(relativePath: String, baseDir: String = RESOURCES_DIR_NAME): String {
        val sep = pathSeparator
        val normalizedRelative = relativePath
            .replace('\\', '/')
            .trimStart('/')
            .replace('/', sep)
        val normalizedBase = baseDir
            .replace('\\', '/')
            .trim('/')
            .replace('/', sep)

        val exeDir = getExecutableDirectory()?.trimEnd('/', '\\')
        return buildString {
            if (!exeDir.isNullOrEmpty()) {
                append(exeDir)
                append(sep)
            }
            if (normalizedBase.isNotEmpty()) {
                append(normalizedBase)
                append(sep)
            }
            append(normalizedRelative)
        }
    }
}
