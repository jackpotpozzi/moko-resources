/*
 * Copyright 2025 IceRock MAG Inc. Use of this source code is governed by the Apache 2.0 license.
 */

package dev.icerock.gradle.generator.resources.file

import com.squareup.kotlinpoet.ClassName
import com.squareup.kotlinpoet.CodeBlock
import com.squareup.kotlinpoet.KModifier
import com.squareup.kotlinpoet.TypeSpec
import dev.icerock.gradle.generator.PlatformResourceGenerator
import dev.icerock.gradle.generator.addEmptyPlatformResourceProperty
import dev.icerock.gradle.metadata.resource.FileMetadata
import java.io.File

internal class DesktopNativeFileResourceGenerator(
    private val resourcesGenerationDir: File,
) : PlatformResourceGenerator<FileMetadata> {
    override fun imports(): List<ClassName> = emptyList()

    override fun generateInitializer(metadata: FileMetadata): CodeBlock {
        return CodeBlock.of(
            "FileResource(filePath = %S)",
            buildFilePath(metadata)
        )
    }

    override fun generateResourceFiles(data: List<FileMetadata>) {
        if (data.isEmpty()) return
        data.forEach { metadata ->
            val targetFile = File(resourcesGenerationDir, buildFilePath(metadata))
            targetFile.parentFile?.mkdirs()
            metadata.filePath.copyTo(targetFile, overwrite = true)
        }
    }

    override fun generateContainerProperties(
        builder: TypeSpec.Builder,
        metadata: List<FileMetadata>,
        modifier: KModifier?,
    ) {
        builder.addEmptyPlatformResourceProperty(modifier)
    }

    private fun buildFilePath(metadata: FileMetadata): String {
        val relative = metadata.filePath.relativeTo(metadata.relativePath).invariantSeparatorsPath
        return "$FILES_DIR/$relative"
    }

    private companion object {
        const val FILES_DIR = "files"
    }
}
