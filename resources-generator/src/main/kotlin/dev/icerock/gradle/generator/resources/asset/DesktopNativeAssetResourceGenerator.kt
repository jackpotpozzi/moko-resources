/*
 * Copyright 2025 IceRock MAG Inc. Use of this source code is governed by the Apache 2.0 license.
 */

package dev.icerock.gradle.generator.resources.asset

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.TypeSpec
import dev.icerock.gradle.generator.PlatformResourceGenerator
import dev.icerock.gradle.generator.addEmptyPlatformResourceProperty
import dev.icerock.gradle.metadata.resource.AssetMetadata
import java.io.File

internal class DesktopNativeAssetResourceGenerator(
    private val resourcesGenerationDir: File,
) : PlatformResourceGenerator<AssetMetadata> {
    override fun imports(): List<ClassName> = emptyList()

    override fun generateInitializer(metadata: AssetMetadata): CodeBlock {
        return CodeBlock.of(
            "AssetResource(originalPath = %S, filePath = %S)",
            metadata.pathRelativeToBase.invariantSeparatorsPath,
            buildAssetPath(metadata)
        )
    }

    override fun generateResourceFiles(data: List<AssetMetadata>) {
        if (data.isEmpty()) return
        data.forEach { metadata ->
            val targetFile = File(resourcesGenerationDir, buildAssetPath(metadata))
            targetFile.parentFile?.mkdirs()
            metadata.filePath.copyTo(targetFile, overwrite = true)
        }
    }

    override fun generateContainerProperties(
        builder: TypeSpec.Builder,
        metadata: List<AssetMetadata>,
        modifier: KModifier?,
    ) {
        builder.addEmptyPlatformResourceProperty(modifier)
    }

    private fun buildAssetPath(metadata: AssetMetadata): String {
        return "$ASSETS_DIR/${metadata.pathRelativeToBase.invariantSeparatorsPath}"
    }

    private companion object {
        const val ASSETS_DIR = "assets"
    }
}
