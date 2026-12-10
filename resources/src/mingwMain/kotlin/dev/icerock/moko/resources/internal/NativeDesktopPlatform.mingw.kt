/*
 * Copyright 2025 IceRock MAG Inc. Use of this source code is governed by the Apache 2.0 license.
 */

package dev.icerock.moko.resources.internal

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.allocArray
import kotlinx.cinterop.convert
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.toKString
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import platform.windows.CloseHandle
import platform.windows.CreateFileW
import platform.windows.DWORDVar
import platform.windows.FILE_ATTRIBUTE_DIRECTORY
import platform.windows.FILE_SHARE_READ
import platform.windows.GENERIC_READ
import platform.windows.GetFileAttributesW
import platform.windows.GetFileSizeEx
import platform.windows.GetModuleFileNameW
import platform.windows.GetUserDefaultLocaleName
import platform.windows.GetUserPreferredUILanguages
import platform.windows.INVALID_FILE_ATTRIBUTES
import platform.windows.INVALID_HANDLE_VALUE
import platform.windows.LARGE_INTEGER
import platform.windows.LOCALE_NAME_MAX_LENGTH
import platform.windows.MUI_LANGUAGE_NAME
import platform.windows.OPEN_EXISTING
import platform.windows.ReadFile
import platform.windows.ULONGVar
import platform.windows.WCHARVar

internal actual val pathSeparator: Char = '\\'

@OptIn(ExperimentalForeignApi::class)
internal actual fun getSystemLocaleTag(): String {
    getPreferredUILanguage()?.let { return it }
    getDefaultLocaleName()?.let { return it }
    return "en-US"
}

@OptIn(ExperimentalForeignApi::class)
private fun getPreferredUILanguage(): String? = memScoped {
    val numLanguages = alloc<ULONGVar>()
    val bufferSize = alloc<ULONGVar>()
    bufferSize.value = 0u

    val queryOk = GetUserPreferredUILanguages(
        MUI_LANGUAGE_NAME.convert(),
        numLanguages.ptr,
        null,
        bufferSize.ptr
    )
    if (queryOk == 0 || bufferSize.value == 0u) return null

    val bufLen = bufferSize.value.toInt()
    val buffer = allocArray<WCHARVar>(bufLen)
    val fetchOk = GetUserPreferredUILanguages(
        MUI_LANGUAGE_NAME.convert(),
        numLanguages.ptr,
        buffer,
        bufferSize.ptr
    )
    if (fetchOk == 0) return null

    val firstLocale = buffer.toKString().trim()
    firstLocale.ifEmpty { null }
}

@OptIn(ExperimentalForeignApi::class)
private fun getDefaultLocaleName(): String? = memScoped {
    val buffer = allocArray<WCHARVar>(LOCALE_NAME_MAX_LENGTH)
    val len = GetUserDefaultLocaleName(buffer, LOCALE_NAME_MAX_LENGTH)
    if (len <= 0) return null
    val locale = buffer.toKString().trim()
    locale.ifEmpty { null }
}

@OptIn(ExperimentalForeignApi::class)
internal actual fun getExecutableDirectory(): String? {
    var capacity = 1024
    while (capacity <= 32768) {
        val fullPath: String? = memScoped {
            val buffer = allocArray<WCHARVar>(capacity)
            val length = GetModuleFileNameW(null, buffer, capacity.convert()).toInt()
            when {
                length <= 0 -> null
                length >= capacity -> "" // buffer too small, retry larger
                else -> buffer.toKString()
            }
        }
        if (fullPath == null) return null
        if (fullPath.isNotEmpty()) {
            val sepIdx = fullPath.lastIndexOfAny(charArrayOf('\\', '/'))
            return if (sepIdx > 0) fullPath.substring(0, sepIdx) else null
        }
        capacity *= 2
    }
    return null
}

@OptIn(ExperimentalForeignApi::class)
internal actual fun fileExists(path: String): Boolean {
    val attrs = GetFileAttributesW(path)
    if (attrs == INVALID_FILE_ATTRIBUTES) return false
    return (attrs.toInt() and FILE_ATTRIBUTE_DIRECTORY) == 0
}

@OptIn(ExperimentalForeignApi::class)
internal actual fun readFileBytes(path: String): ByteArray {
    val handle = CreateFileW(
        lpFileName = path,
        dwDesiredAccess = GENERIC_READ,
        dwShareMode = FILE_SHARE_READ.convert(),
        lpSecurityAttributes = null,
        dwCreationDisposition = OPEN_EXISTING.convert(),
        dwFlagsAndAttributes = 0u,
        hTemplateFile = null
    )
    if (handle == INVALID_HANDLE_VALUE) {
        throw IllegalStateException("Couldn't open resource file at: $path")
    }

    try {
        val fileSize: Long = memScoped {
            val sizeStruct = alloc<LARGE_INTEGER>()
            if (GetFileSizeEx(handle, sizeStruct.ptr) == 0) {
                throw IllegalStateException("Couldn't determine file size at: $path")
            }
            sizeStruct.QuadPart
        }

        if (fileSize <= 0L) return ByteArray(0)
        if (fileSize > Int.MAX_VALUE.toLong()) {
            throw IllegalStateException("Resource file too large ($fileSize bytes) at: $path")
        }

        val totalSize = fileSize.toInt()
        val result = ByteArray(totalSize)
        var offset = 0

        result.usePinned { pinned ->
            memScoped {
                val bytesRead = alloc<DWORDVar>()
                while (offset < totalSize) {
                    val remaining = totalSize - offset
                    val ok = ReadFile(
                        hFile = handle,
                        lpBuffer = pinned.addressOf(offset),
                        nNumberOfBytesToRead = remaining.convert(),
                        lpNumberOfBytesRead = bytesRead.ptr,
                        lpOverlapped = null
                    )
                    if (ok == 0) {
                        throw IllegalStateException("Failed reading resource file at: $path")
                    }
                    val readCount = bytesRead.value.toInt()
                    if (readCount <= 0) break
                    offset += readCount
                }
            }
        }

        return if (offset == totalSize) result else result.copyOf(offset)
    } finally {
        CloseHandle(handle)
    }
}
