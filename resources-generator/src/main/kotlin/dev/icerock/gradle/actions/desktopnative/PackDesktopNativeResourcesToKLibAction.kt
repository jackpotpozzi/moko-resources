/*
 * Copyright 2025 IceRock MAG Inc. Use of this source code is governed by the Apache 2.0 license.
 */

package dev.icerock.gradle.actions.desktopnative

import dev.icerock.gradle.utils.unzipTo
import dev.icerock.gradle.utils.zipDirectory
import org.gradle.api.Action
import org.gradle.api.Task
import org.gradle.api.provider.Provider
import org.jetbrains.kotlin.gradle.tasks.KotlinNativeCompile
import java.io.File

internal class PackDesktopNativeResourcesToKLibAction(
    private val assetsDirectory: Provider<File>,
    private val resourcesGenerationDir: Provider<File>,
) : Action<Task> {
    override fun execute(task: Task) {
        task as KotlinNativeCompile

        val assetsDir: File = assetsDirectory.get()
        val resourcesDir: File = resourcesGenerationDir.get()

        val hasResources: Boolean = listOf(assetsDir, resourcesDir).any { dir ->
            dir.exists() && dir.walkTopDown().any { it.isFile }
        }
        if (!hasResources) {
            task.logger.info("Desktop native resources not found. Skip klib repack action.")
            return
        }

        val klibFile: File = task.outputFile.get()
        if (!klibFile.exists()) {
            task.logger.info("Klib output `{}` does not exist. Skip klib repack action.", klibFile)
            return
        }

        if (klibFile.isDirectory) {
            task.logger.info("Adding desktop native resources to unpacked klib directory `{}`", klibFile)
            addResourcesToUnpackedKlib(
                klibDir = klibFile,
                resourcesGenerationDir = resourcesDir,
                assetsDirectory = assetsDir
            )
        } else {
            task.logger.info("Adding desktop native resources to packed klib `{}`", klibFile)
            val repackDir = File(klibFile.parentFile, "${klibFile.nameWithoutExtension}-moko-repack")
            repackDir.deleteRecursively()
            try {
                unzipTo(outputDirectory = repackDir, zipFile = klibFile)
                addResourcesToUnpackedKlib(
                    klibDir = repackDir,
                    resourcesGenerationDir = resourcesDir,
                    assetsDirectory = assetsDir
                )
                klibFile.delete()
                zipDirectory(sourceDir = repackDir, targetZip = klibFile)
            } finally {
                repackDir.deleteRecursively()
            }
        }
    }

    private fun addResourcesToUnpackedKlib(
        klibDir: File,
        resourcesGenerationDir: File,
        assetsDirectory: File,
    ) {
        val targetDir = File(klibDir, "default/resources/$RESOURCES_DIR_NAME")
        targetDir.mkdirs()

        if (resourcesGenerationDir.exists()) {
            resourcesGenerationDir.copyRecursively(targetDir, overwrite = true)
        }
        if (assetsDirectory.exists()) {
            assetsDirectory.copyRecursively(targetDir, overwrite = true)
        }
    }

    internal companion object {
        const val RESOURCES_DIR_NAME = "moko-resources"
    }
}
