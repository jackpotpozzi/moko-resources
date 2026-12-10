/*
 * Copyright 2025 IceRock MAG Inc. Use of this source code is governed by the Apache 2.0 license.
 */

package dev.icerock.gradle.generator.resources.image

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.TypeSpec
import dev.icerock.gradle.generator.PlatformResourceGenerator
import dev.icerock.gradle.generator.addEmptyPlatformResourceProperty
import dev.icerock.gradle.metadata.resource.ImageMetadata
import dev.icerock.gradle.metadata.resource.ImageMetadata.Appearance
import java.io.File

internal class DesktopNativeImageResourceGenerator(
    private val resourcesGenerationDir: File,
) : PlatformResourceGenerator<ImageMetadata> {
    override fun imports(): List<ClassName> = emptyList()

    override fun generateInitializer(metadata: ImageMetadata): CodeBlock {
        var fileName = ""
        var darkFileName: String? = null

        metadata.values.groupBy { it.appearance }.forEach { (theme, resources) ->
            val item: ImageMetadata.ImageItem = resources.getHighestQualityItem(theme)

            if (theme == Appearance.DARK) {
                darkFileName = "${metadata.key}${theme.themeSuffix}.${item.filePath.extension}"
            } else {
                fileName = "${metadata.key}.${item.filePath.extension}"
            }
        }

        return if (darkFileName != null) {
            CodeBlock.of(
                "ImageResource(filePath = %S, darkFilePath = %S)",
                "$IMAGES_DIR/$fileName",
                "$IMAGES_DIR/$darkFileName"
            )
        } else {
            CodeBlock.of(
                "ImageResource(filePath = %S)",
                "$IMAGES_DIR/$fileName"
            )
        }
    }

    override fun generateResourceFiles(data: List<ImageMetadata>) {
        generateHighestQualityImageResources(
            resourcesGenerationDir = resourcesGenerationDir,
            data = data,
            imagesDirName = IMAGES_DIR
        )
    }

    override fun generateContainerProperties(
        builder: TypeSpec.Builder,
        metadata: List<ImageMetadata>,
        modifier: KModifier?,
    ) {
        builder.addEmptyPlatformResourceProperty(modifier)
    }

    private companion object {
        const val IMAGES_DIR = "images"
    }
}
