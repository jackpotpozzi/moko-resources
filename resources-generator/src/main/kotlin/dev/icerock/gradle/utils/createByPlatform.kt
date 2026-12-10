/*
 * Copyright 2024 IceRock MAG Inc. Use of this source code is governed by the Apache 2.0 license.
 */

@file:Suppress("Filename")

package dev.icerock.gradle.utils

import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType
import org.jetbrains.kotlin.konan.target.Family
import org.jetbrains.kotlin.konan.target.KonanTarget

internal val Family.isDesktopNativeFamily: Boolean
    get() = this == Family.MINGW || this == Family.LINUX

@Suppress("LongParameterList")
internal fun <T> createByPlatform(
    kotlinPlatformType: KotlinPlatformType,
    konanTarget: () -> KonanTarget,
    createCommon: () -> T,
    createAndroid: () -> T,
    createApple: () -> T,
    createDesktopNative: () -> T,
    createJvm: () -> T,
    createJs: () -> T,
    createWasm: () -> T,
): T {
    return when (kotlinPlatformType) {
        KotlinPlatformType.common -> createCommon()
        KotlinPlatformType.jvm -> createJvm()
        KotlinPlatformType.androidJvm -> createAndroid()
        KotlinPlatformType.js -> createJs()
        KotlinPlatformType.native -> when (konanTarget().family) {
            Family.IOS,
            Family.OSX,
            Family.TVOS,
            Family.WATCHOS -> createApple()

            Family.MINGW,
            Family.LINUX -> createDesktopNative()

            else -> error("${konanTarget()} not supported by moko-resources now")
        }

        KotlinPlatformType.wasm -> createWasm()
    }
}
