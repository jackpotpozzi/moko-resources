/*
 * Copyright 2025 IceRock MAG Inc. Use of this source code is governed by the Apache 2.0 license.
 */

package dev.icerock.moko.resources.desc

import dev.icerock.moko.resources.internal.getSystemLocaleTag
import kotlin.concurrent.Volatile

actual interface StringDesc {
    fun localized(): String

    actual sealed class LocaleType {
        abstract val currentLocaleTag: String

        actual data object System : LocaleType() {
            override val currentLocaleTag: String
                get() = getSystemLocaleTag()
        }

        actual class Custom actual constructor(
            val locale: String
        ) : LocaleType() {
            override val currentLocaleTag: String = locale

            override fun equals(other: Any?): Boolean {
                if (this === other) return true
                if (other !is Custom) return false
                return locale == other.locale
            }

            override fun hashCode(): Int = locale.hashCode()
        }
    }

    actual companion object {
        @Volatile
        actual var localeType: LocaleType = LocaleType.System
    }
}
