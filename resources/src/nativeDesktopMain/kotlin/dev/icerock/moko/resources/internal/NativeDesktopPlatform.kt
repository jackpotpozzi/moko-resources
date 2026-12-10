/*
 * Copyright 2025 IceRock MAG Inc. Use of this source code is governed by the Apache 2.0 license.
 */

package dev.icerock.moko.resources.internal

internal expect fun getSystemLocaleTag(): String

internal expect fun getExecutableDirectory(): String?

internal expect fun readFileBytes(path: String): ByteArray

internal expect fun fileExists(path: String): Boolean

internal expect val pathSeparator: Char
