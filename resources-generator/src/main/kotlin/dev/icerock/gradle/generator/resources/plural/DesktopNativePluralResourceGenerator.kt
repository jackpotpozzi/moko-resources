/*
 * Copyright 2025 IceRock MAG Inc. Use of this source code is governed by the Apache 2.0 license.
 */

package dev.icerock.gradle.generator.resources.plural

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.TypeSpec
import dev.icerock.gradle.generator.PlatformResourceGenerator
import dev.icerock.gradle.generator.addEmptyPlatformResourceProperty
import dev.icerock.gradle.generator.localization.LanguageType
import dev.icerock.gradle.metadata.resource.PluralMetadata
import org.apache.commons.text.StringEscapeUtils

internal class DesktopNativePluralResourceGenerator : PlatformResourceGenerator<PluralMetadata> {
    override fun imports(): List<ClassName> = emptyList()

    override fun generateInitializer(metadata: PluralMetadata): CodeBlock {
        val sortedLocales = metadata.values
            .map { localeItem ->
                val localeKey = when (val lang = LanguageType.fromLanguage(localeItem.locale)) {
                    is LanguageType.Base -> lang.language()
                    is LanguageType.Locale -> lang.toBcpString()
                }
                val sortedQuantities = localeItem.values
                    .map { item ->
                        item.quantity.name.lowercase() to StringEscapeUtils.unescapeXml(item.value)
                    }
                    .sortedBy { it.first }
                localeKey to sortedQuantities
            }
            .sortedBy { it.first }

        return CodeBlock.builder()
            .add("PluralsResource(\n")
            .indent()
            .add("key = %S,\n", metadata.key)
            .add("localizedPlurals = mapOf(\n")
            .indent()
            .apply {
                sortedLocales.forEachIndexed { localeIdx, (localeKey, quantities) ->
                    add("%S to mapOf(\n", localeKey)
                    indent()
                    quantities.forEachIndexed { qtyIdx, (quantityKey, value) ->
                        val qtyTrailing = if (qtyIdx < quantities.lastIndex) "," else ""
                        add("%S to %S$qtyTrailing\n", quantityKey, value)
                    }
                    unindent()
                    val localeTrailing = if (localeIdx < sortedLocales.lastIndex) "," else ""
                    add(")$localeTrailing\n")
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
        metadata: List<PluralMetadata>,
        modifier: KModifier?,
    ) {
        builder.addEmptyPlatformResourceProperty(modifier)
    }

    override fun generateResourceFiles(data: List<PluralMetadata>) = Unit
}
