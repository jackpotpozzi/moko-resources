/*
 * Copyright 2025 IceRock MAG Inc. Use of this source code is governed by the Apache 2.0 license.
 */

package dev.icerock.moko.resources.internal

import kotlin.test.Test
import kotlin.test.assertEquals

class StringFormatterTest {

    @Test
    fun basicStringAndIntegerSpecifiers() {
        assertEquals("Hello, World!", StringFormatter.format("Hello, %s!", arrayOf("World")))
        assertEquals("Count: 42", StringFormatter.format("Count: %d", arrayOf(42)))
        assertEquals("Count: -7", StringFormatter.format("Count: %d", arrayOf(-7)))
        assertEquals("UPPER: HELLO", StringFormatter.format("UPPER: %S", arrayOf("hello")))
        assertEquals("Null: null", StringFormatter.format("Null: %s", arrayOf<Any?>(null)))
    }

    @Test
    fun positionalAndMixedArguments() {
        assertEquals(
            "7 of tracks (7%)",
            StringFormatter.format("%2\$d of %1\$s (%2\$d%%)", arrayOf("tracks", 7))
        )
        assertEquals(
            "B then A then A",
            StringFormatter.format("%2\$s then %s then %1\$s", arrayOf("A", "B"))
        )
        assertEquals(
            "Repeat: 42 = 42",
            StringFormatter.format("Repeat: %d = %<d", arrayOf(42))
        )
    }

    @Test
    fun floatingPointAndPrecisionFormatting() {
        assertEquals("Pi = 3.14", StringFormatter.format("Pi = %.2f", arrayOf(3.14159)))
        assertEquals("Carry = 10.00", StringFormatter.format("Carry = %.2f", arrayOf(9.999)))
        assertEquals("Zero = 0.000000", StringFormatter.format("Zero = %f", arrayOf(0.0)))
        assertEquals("Int = 4", StringFormatter.format("Int = %.0f", arrayOf(3.5)))
        assertEquals("Neg = -2.4", StringFormatter.format("Neg = %.1f", arrayOf(-2.35)))
        assertEquals("Tiny = 0.000010", StringFormatter.format("Tiny = %.6f", arrayOf(0.00001)))
        assertEquals("Tiny4 = 0.0001", StringFormatter.format("Tiny4 = %.4f", arrayOf(0.00005)))
        assertEquals("Big = 100000000000000000000.00", StringFormatter.format("Big = %.2f", arrayOf(1e20)))
        assertEquals("FromInt = 5.0", StringFormatter.format("FromInt = %.1f", arrayOf(5)))
        assertEquals("NaN", StringFormatter.format("%.2f", arrayOf(Double.NaN)))
        assertEquals("-Infinity", StringFormatter.format("%.2f", arrayOf(Double.NEGATIVE_INFINITY)))
    }

    @Test
    fun widthPaddingFlagsAndPercentEscape() {
        assertEquals("100% ready", StringFormatter.format("100%% ready", emptyArray()))
        assertEquals("00042", StringFormatter.format("%05d", arrayOf(42)))
        assertEquals("-0042", StringFormatter.format("%05d", arrayOf(-42)))
        assertEquals("+42", StringFormatter.format("%+d", arrayOf(42)))
        assertEquals("hi    |", StringFormatter.format("%-6s|", arrayOf("hi")))
        assertEquals("    hi|", StringFormatter.format("%6s|", arrayOf("hi")))
        assertEquals("hel", StringFormatter.format("%.3s", arrayOf("hello")))
        assertEquals("00FF", StringFormatter.format("%04X", arrayOf(255)))
        assertEquals("1,234,567", StringFormatter.format("%,d", arrayOf(1234567)))
    }
}
