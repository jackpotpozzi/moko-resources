/*
 * Copyright 2025 IceRock MAG Inc. Use of this source code is governed by the Apache 2.0 license.
 */

package dev.icerock.gradle.generator.resources.string

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.TypeSpec
import dev.icerock.gradle.generator.PlatformResourceGenerator
import dev.icerock.gradle.generator.addEmptyPlatformResourceProperty
import dev.icerock.gradle.generator.localization.LanguageType
import dev.icerock.gradle.metadata.resource.StringMetadata
import org.apache.commons.text.StringEscapeUtils

internal class DesktopNativeStringResourceGenerator : PlatformResourceGenerator<StringMetadata> {
    override fun imports(): List<ClassName> = emptyList()

    override fun generateInitializer(metadata: StringMetadata): CodeBlock {
        val sortedEntries = metadata.values
            .map { localeItem ->
                val localeKey = when (val lang = LanguageType.fromLanguage(localeItem.locale)) {
                    is LanguageType.Base -> lang.language()
                    is LanguageType.Locale -> lang.toBcpString()
                }
                localeKey to StringEscapeUtils.unescapeXml(localeItem.value)
            }
            .sortedBy { it.first }

        return CodeBlock.builder()
            .add("StringResource(\n")
            .indent()
            .add("key = %S,\n", metadata.key)
            .add("localizedStrings = mapOf(\n")
            .indent()
            .apply {
                sortedEntries.forEachIndexed { index, (localeKey, value) ->
                    val trailing = if (index < sortedEntries.lastIndex) "," else ""
                    add("%S to %S$trailing\n", localeKey, value)
                }
            }
            .unindent()
            .add(")\n")
            .unindent()
            .add(")")
            .build()
    }

    override fun generateContainerProperties(
        builder: TypeSpec.Builder,
        metadata: List<StringMetadata>,
        modifier: KModifier?,
    ) {
        builder.addEmptyPlatformResourceProperty(modifier)
    }

    override fun generateResourceFiles(data: List<StringMetadata>) = Unit
}
