/*
 * Copyright 2025 IceRock MAG Inc. Use of this source code is governed by the Apache 2.0 license.
 */

package dev.icerock.moko.resources.internal

internal object LocaleResolver {
    const val BASE_LOCALE = "base"

    fun normalizeTag(localeTag: String): String {
        val cleaned = localeTag.trim()
            .substringBefore('.')
            .substringBefore('@')
            .replace('_', '-')
        if (cleaned.isEmpty()) return ""

        val parts = cleaned.split('-').filter { it.isNotEmpty() }
        if (parts.isEmpty()) return ""

        return parts.joinToString("-") { it.lowercase() }
    }

    fun extractLanguage(localeTag: String): String {
        val normalized = normalizeTag(localeTag)
        if (normalized.isEmpty()) return "en"
        val lang = normalized.substringBefore('-')
        return canonicalLanguage(lang)
    }

    fun extractRegion(localeTag: String): String? {
        val normalized = normalizeTag(localeTag)
        if (normalized.isEmpty()) return null
        val parts = normalized.split('-')
        return parts.drop(1).firstOrNull { part ->
            (part.length == 2 && part.all { it in 'a'..'z' }) ||
                (part.length == 3 && part.all { it in '0'..'9' })
        }?.uppercase()
    }

    fun <T> resolve(localeTag: String, values: Map<String, T>): T? {
        if (values.isEmpty()) return null

        val normalizedMap: Map<String, T> = buildMap(values.size) {
            for ((k, v) in values) {
                put(normalizeTag(k), v)
            }
        }

        for (candidate in candidateKeys(localeTag)) {
            val match = normalizedMap[candidate]
            if (match != null) return match
        }

        return normalizedMap[BASE_LOCALE]
    }

    internal fun candidateKeys(localeTag: String): List<String> {
        val normalized = normalizeTag(localeTag)
        if (normalized.isEmpty() || normalized == BASE_LOCALE) {
            return listOf(BASE_LOCALE)
        }

        val parts = normalized.split('-')
        val rawLang = parts[0]
        val langVariants = languageAliases(rawLang)
        val rest = parts.drop(1)

        val candidates = LinkedHashSet<String>()

        for (lang in langVariants) {
            if (rest.isNotEmpty()) {
                // Full tag: lang-script-region or lang-region
                candidates.add((listOf(lang) + rest).joinToString("-"))
                // If script + region (e.g., zh-hans-cn), also try lang-region and lang-script
                if (rest.size >= 2) {
                    candidates.add("$lang-${rest.last()}")
                    candidates.add("$lang-${rest.first()}")
                }
            }
            candidates.add(lang)
        }

        candidates.add(BASE_LOCALE)
        return candidates.toList()
    }

    private fun canonicalLanguage(lang: String): String = when (lang) {
        "in" -> "id"
        "iw" -> "he"
        "ji" -> "yi"
        else -> lang
    }

    private fun languageAliases(lang: String): List<String> = when (lang) {
        "id", "in" -> listOf("id", "in")
        "he", "iw" -> listOf("he", "iw")
        "yi", "ji" -> listOf("yi", "ji")
        else -> listOf(lang)
    }
}
