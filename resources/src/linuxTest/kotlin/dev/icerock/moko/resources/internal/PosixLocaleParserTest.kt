/*
 * Copyright 2025 IceRock MAG Inc. Use of this source code is governed by the Apache 2.0 license.
 */

package dev.icerock.moko.resources.internal

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class PosixLocaleParserTest {

    @Test
    fun parsesStandardPosixLocaleStrings() {
        assertEquals("ru-RU", parsePosixLocale("ru_RU.UTF-8"))
        assertEquals("uk-UA", parsePosixLocale("uk_UA.UTF-8@euro"))
        assertEquals("pt-BR", parsePosixLocale("pt_BR"))
        assertEquals("ar-SA", parsePosixLocale("ar_SA.utf8"))
        assertEquals("en", parsePosixLocale("C.UTF-8"))
        assertEquals("en", parsePosixLocale("POSIX"))
        assertNull(parsePosixLocale(""))
        assertNull(parsePosixLocale("   "))
    }
}
