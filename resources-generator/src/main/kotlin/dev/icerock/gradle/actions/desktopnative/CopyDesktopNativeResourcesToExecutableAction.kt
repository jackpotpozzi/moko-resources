/*
 * Copyright 2025 IceRock MAG Inc. Use of this source code is governed by the Apache 2.0 license.
 */

package dev.icerock.gradle.actions.desktopnative

import dev.icerock.gradle.data.getKlibResourcesDir
import dev.icerock.gradle.utils.klibs
import org.gradle.api.Action
import org.gradle.api.Task
import org.gradle.api.logging.Logger
import org.gradle.api.provider.Provider
import org.jetbrains.kotlin.gradle.tasks.KotlinNativeLink
import java.io.File

internal class CopyDesktopNativeResourcesToExecutableAction(
    private val directResourceDirs: Provider<List<File>>,
) : Action<Task> {
    override fun execute(task: Task) {
        task as KotlinNativeLink

        val logger: Logger = task.logger
        val executableOutputDir: File = task.outputFile.get().parentFile
        val targetResourcesDir = File(
            executableOutputDir,
            PackDesktopNativeResourcesToKLibAction.RESOURCES_DIR_NAME
        )

        val sourceDirs: MutableList<File> = mutableListOf()

        task.klibs.forEach { klibSource ->
            findMokoResourcesDirInKlib(sourceFile = klibSource, logger = logger)?.let {
                sourceDirs.add(it)
            }
        }

        directResourceDirs.getOrElse(emptyList()).forEach { dir ->
            if (dir.exists() && dir.walkTopDown().any { it.isFile }) {
                sourceDirs.add(dir)
            }
        }

        if (sourceDirs.isEmpty()) return

        targetResourcesDir.mkdirs()
        sourceDirs.forEach { srcDir ->
            logger.info("Copy desktop native resources from {} to {}", srcDir, targetResourcesDir)
            srcDir.copyRecursively(targetResourcesDir, overwrite = true)
        }
    }

    private fun findMokoResourcesDirInKlib(sourceFile: File, logger: Logger): File? {
        if (!sourceFile.exists()) return null

        val klibRoot: File = when {
            sourceFile.isFile && sourceFile.extension == "klib" -> sourceFile
            sourceFile.isDirectory -> sourceFile
            sourceFile.name == "manifest" && sourceFile.parentFile?.name == "default" ->
                sourceFile.parentFile.parentFile
            else -> return null
        }

        val resourcesDir: File = getKlibResourcesDir(klibRoot) ?: return null
        val mokoResDir = File(
            resourcesDir,
            PackDesktopNativeResourcesToKLibAction.RESOURCES_DIR_NAME
        )
        if (!mokoResDir.exists() || !mokoResDir.walkTopDown().any { it.isFile }) {
            logger.debug("No desktop native moko-resources in {}", sourceFile)
            return null
        }
        return mokoResDir
    }
}
