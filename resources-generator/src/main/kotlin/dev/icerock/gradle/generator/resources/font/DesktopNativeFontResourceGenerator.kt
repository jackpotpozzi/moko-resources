/*
 * Copyright 2025 IceRock MAG Inc. Use of this source code is governed by the Apache 2.0 license.
 */

package dev.icerock.gradle.generator.resources.font

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.TypeSpec
import dev.icerock.gradle.generator.PlatformResourceGenerator
import dev.icerock.gradle.generator.addEmptyPlatformResourceProperty
import dev.icerock.gradle.metadata.resource.FontMetadata
import java.io.File

internal class DesktopNativeFontResourceGenerator(
    private val resourcesGenerationDir: File,
) : PlatformResourceGenerator<FontMetadata> {
    override fun imports(): List<ClassName> = emptyList()

    override fun generateInitializer(metadata: FontMetadata): CodeBlock {
        return CodeBlock.of(
            "FontResource(filePath = %S)",
            "$FONTS_DIR/${metadata.filePath.name}"
        )
    }

    override fun generateResourceFiles(data: List<FontMetadata>) {
        if (data.isEmpty()) return
        val fontsDir = File(resourcesGenerationDir, FONTS_DIR)
        fontsDir.mkdirs()

        data.map { it.filePath }.forEach { file ->
            file.copyTo(File(fontsDir, file.name), overwrite = true)
        }
    }

    override fun generateContainerProperties(
        builder: TypeSpec.Builder,
        metadata: List<FontMetadata>,
        modifier: KModifier?,
    ) {
        builder.addEmptyPlatformResourceProperty(modifier)
    }

    private companion object {
        const val FONTS_DIR = "fonts"
    }
}
