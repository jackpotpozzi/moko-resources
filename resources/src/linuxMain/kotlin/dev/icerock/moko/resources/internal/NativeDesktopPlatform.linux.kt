/*
 * Copyright 2025 IceRock MAG Inc. Use of this source code is governed by the Apache 2.0 license.
 */

package dev.icerock.moko.resources.internal

import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.allocArray
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.set
import kotlinx.cinterop.toKString
import kotlinx.cinterop.usePinned
import platform.posix.F_OK
import platform.posix.access
import platform.posix.fclose
import platform.posix.ferror
import platform.posix.fopen
import platform.posix.fread
import platform.posix.getenv
import platform.posix.readlink

internal actual val pathSeparator: Char = '/'

@OptIn(ExperimentalForeignApi::class)
internal actual fun getSystemLocaleTag(): String {
    val lcAll = readEnv("LC_ALL")
    if (lcAll != null && isPosixDefault(lcAll)) {
        return "en"
    }

    val languageList = readEnv("LANGUAGE")
    if (!languageList.isNullOrBlank()) {
        for (entry in languageList.split(':')) {
            val parsed = parsePosixLocale(entry)
            if (parsed != null) return parsed
        }
    }

    if (lcAll != null) {
        parsePosixLocale(lcAll)?.let { return it }
    }

    readEnv("LC_MESSAGES")?.let { raw ->
        parsePosixLocale(raw)?.let { return it }
    }

    readEnv("LANG")?.let { raw ->
        parsePosixLocale(raw)?.let { return it }
    }

    return "en"
}

@OptIn(ExperimentalForeignApi::class)
private fun readEnv(name: String): String? = getenv(name)?.toKString()?.trim()?.ifEmpty { null }

private fun isPosixDefault(raw: String): Boolean {
    val stripped = raw.substringBefore('.').substringBefore('@').trim()
    return stripped.equals("C", ignoreCase = true) || stripped.equals("POSIX", ignoreCase = true)
}

internal fun parsePosixLocale(raw: String): String? {
    val stripped = raw.trim().substringBefore('.').substringBefore('@').trim()
    if (stripped.isEmpty()) return null
    if (stripped.equals("C", ignoreCase = true) || stripped.equals("POSIX", ignoreCase = true)) {
        return "en"
    }
    return stripped.replace('_', '-')
}

@OptIn(ExperimentalForeignApi::class)
internal actual fun getExecutableDirectory(): String? {
    var capacity = 1024
    while (capacity <= 65536) {
        val fullPath: String? = memScoped {
            val buffer = allocArray<ByteVar>(capacity)
            val length = readlink("/proc/self/exe", buffer, (capacity - 1).convert()).toInt()
            when {
                length < 0 -> null
                length >= capacity - 1 -> "" // buffer too small, retry larger
                else -> {
                    buffer[length] = 0
                    buffer.toKString()
                }
            }
        }
        if (fullPath == null) return null
        if (fullPath.isNotEmpty()) {
            val sepIdx = fullPath.lastIndexOf('/')
            return when {
                sepIdx > 0 -> fullPath.substring(0, sepIdx)
                sepIdx == 0 -> "/"
                else -> null
            }
        }
        capacity *= 2
    }
    return null
}

@OptIn(ExperimentalForeignApi::class)
internal actual fun fileExists(path: String): Boolean = access(path, F_OK) == 0

@OptIn(ExperimentalForeignApi::class)
internal actual fun readFileBytes(path: String): ByteArray {
    val file = fopen(path, "rb")
        ?: throw IllegalStateException("Couldn't open resource file at: $path")
    try {
        val chunks = ArrayList<ByteArray>()
        var totalBytes = 0
        val chunkSize = 8192

        while (true) {
            val buffer = ByteArray(chunkSize)
            val bytesRead: Int = buffer.usePinned { pinned ->
                fread(pinned.addressOf(0), 1u, chunkSize.convert(), file).toInt()
            }
            if (bytesRead > 0) {
                chunks.add(if (bytesRead == chunkSize) buffer else buffer.copyOf(bytesRead))
                totalBytes += bytesRead
            }
            if (bytesRead < chunkSize) {
                if (ferror(file) != 0) {
                    throw IllegalStateException("Failed reading resource file at: $path")
                }
                break
            }
        }

        if (chunks.isEmpty()) return ByteArray(0)
        if (chunks.size == 1) return chunks[0]

        val result = ByteArray(totalBytes)
        var offset = 0
        for (chunk in chunks) {
            chunk.copyInto(result, destinationOffset = offset)
            offset += chunk.size
        }
        return result
    } finally {
        fclose(file)
    }
}
