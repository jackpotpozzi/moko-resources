/*
 * Copyright 2025 IceRock MAG Inc. Use of this source code is governed by the Apache 2.0 license.
 */

package dev.icerock.gradle.generator.platform.desktopnative

import dev.icerock.gradle.MultiplatformResourcesPluginExtension
import dev.icerock.gradle.actions.desktopnative.CopyDesktopNativeResourcesToExecutableAction
import dev.icerock.gradle.actions.desktopnative.PackDesktopNativeResourcesToKLibAction
import dev.icerock.gradle.extra.getOrRegisterGenerateResourcesTask
import dev.icerock.gradle.utils.kotlinSourceSetsObservable
import org.gradle.api.provider.Provider
import org.gradle.kotlin.dsl.listProperty
import org.gradle.kotlin.dsl.withType
import org.jetbrains.kotlin.gradle.plugin.mpp.AbstractExecutable
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinNativeCompile
import java.io.File

internal fun setupDesktopNativeKLibResources(
    compileTask: KotlinNativeCompile,
    assetsDirectory: Provider<File>,
    resourcesGenerationDir: Provider<File>,
) {
    compileTask.doLast(
        PackDesktopNativeResourcesToKLibAction(
            assetsDirectory = assetsDirectory,
            resourcesGenerationDir = resourcesGenerationDir,
        )
    )
}

internal fun setupDesktopNativeExecutableResources(
    target: KotlinNativeTarget,
    mrExtension: MultiplatformResourcesPluginExtension,
) {
    target.binaries.withType<AbstractExecutable>().configureEach { executable ->
        val directDirs = executable.project.objects.listProperty<File>()
        executable.compilation.kotlinSourceSetsObservable.forAll { sourceSet ->
            val genTask = sourceSet.getOrRegisterGenerateResourcesTask(mrExtension)
            directDirs.add(genTask.flatMap { it.outputResourcesDir.asFile })
            directDirs.add(genTask.flatMap { it.outputAssetsDir.asFile })
        }

        executable.linkTaskProvider.configure { linkTask ->
            linkTask.doLast(
                CopyDesktopNativeResourcesToExecutableAction(
                    directResourceDirs = directDirs
                )
            )
        }
    }
}
