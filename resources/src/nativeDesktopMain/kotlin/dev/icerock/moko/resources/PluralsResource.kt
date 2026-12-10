/*
 * Copyright 2025 IceRock MAG Inc. Use of this source code is governed by the Apache 2.0 license.
 */

package dev.icerock.moko.resources

import dev.icerock.moko.resources.desc.StringDesc
import dev.icerock.moko.resources.internal.CldrPluralRules
import dev.icerock.moko.resources.internal.LocaleResolver
import dev.icerock.moko.resources.internal.PluralCategory
import dev.icerock.moko.resources.internal.StringFormatter

actual data class PluralsResource(
    val key: String,
    val localizedPlurals: Map<String, Map<String, String>>
) {
    private fun getPluralMessage(locale: String, quantity: Int): String {
        val category = CldrPluralRules.select(locale, quantity).keyword
        val localeMap = LocaleResolver.resolve(locale, localizedPlurals)
        val baseMap = localizedPlurals[LocaleResolver.BASE_LOCALE]

        return localeMap?.get(category)
            ?: localeMap?.get(PluralCategory.OTHER.keyword)
            ?: baseMap?.get(category)
            ?: baseMap?.get(PluralCategory.OTHER.keyword)
            ?: localeMap?.values?.firstOrNull()
            ?: baseMap?.values?.firstOrNull()
            ?: key
    }

    fun localized(
        locale: String = StringDesc.localeType.currentLocaleTag,
        quantity: Int
    ): String = getPluralMessage(locale, quantity)

    fun localized(
        locale: String = StringDesc.localeType.currentLocaleTag,
        quantity: Int,
        vararg args: Any?
    ): String = StringFormatter.format(getPluralMessage(locale, quantity), args)
}
