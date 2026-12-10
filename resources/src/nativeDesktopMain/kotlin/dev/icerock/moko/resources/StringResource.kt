/*
 * Copyright 2025 IceRock MAG Inc. Use of this source code is governed by the Apache 2.0 license.
 */

package dev.icerock.moko.resources

import dev.icerock.moko.resources.desc.StringDesc
import dev.icerock.moko.resources.internal.LocaleResolver
import dev.icerock.moko.resources.internal.StringFormatter

actual data class StringResource(
    val key: String,
    val localizedStrings: Map<String, String>
) {
    fun localized(locale: String = StringDesc.localeType.currentLocaleTag): String {
        return LocaleResolver.resolve(locale, localizedStrings) ?: key
    }

    fun localized(
        locale: String = StringDesc.localeType.currentLocaleTag,
        vararg args: Any
    ): String {
        val template = localized(locale)
        return StringFormatter.format(template, args)
    }
}
