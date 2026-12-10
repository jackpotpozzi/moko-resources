/*
 * Copyright 2025 IceRock MAG Inc. Use of this source code is governed by the Apache 2.0 license.
 */

package dev.icerock.moko.resources.internal

import kotlin.math.abs

/**
 * Pure-Kotlin printf-style formatter supporting %s, %d, %f, %.Nf,
 * positional (%1$s, %2$d), relative (%<s), flags (-, +, space, 0, ,),
 * width, precision, hex/octal/char/boolean, %n, and %%.
 */
internal object StringFormatter {

    fun format(template: String, args: Array<out Any?>): String {
        if (!template.contains('%')) return template

        val result = StringBuilder(template.length + args.size * 8)
        var i = 0
        var sequentialIndex = 0
        var lastUsedIndex = -1

        while (i < template.length) {
            val ch = template[i]
            if (ch != '%') {
                result.append(ch)
                i++
                continue
            }

            if (i + 1 >= template.length) {
                result.append('%')
                break
            }

            val next = template[i + 1]
            if (next == '%') {
                result.append('%')
                i += 2
                continue
            }
            if (next == 'n') {
                result.append('\n')
                i += 2
                continue
            }

            val parsed = parseSpecifier(template, i + 1)
            if (parsed == null) {
                result.append('%')
                i++
                continue
            }

            val argIndex: Int = when {
                parsed.explicitIndex != null -> parsed.explicitIndex - 1
                parsed.reusePrevious -> lastUsedIndex
                else -> sequentialIndex++
            }
            lastUsedIndex = argIndex

            val arg: Any? = if (argIndex in args.indices) args[argIndex] else null
            result.append(formatValue(arg, parsed))
            i = parsed.nextIndex
        }

        return result.toString()
    }

    private data class Specifier(
        val explicitIndex: Int?,
        val reusePrevious: Boolean,
        val leftJustify: Boolean,
        val showPlus: Boolean,
        val spaceSign: Boolean,
        val zeroPad: Boolean,
        val grouping: Boolean,
        val width: Int?,
        val precision: Int?,
        val conversion: Char,
        val nextIndex: Int,
    )

    private fun parseSpecifier(s: String, start: Int): Specifier? {
        var pos = start
        val len = s.length

        var explicitIndex: Int? = null
        var reusePrevious = false

        // Optional positional index: digits followed by '$'
        val indexStart = pos
        while (pos < len && s[pos] in '0'..'9') pos++
        if (pos > indexStart && pos < len && s[pos] == '$') {
            explicitIndex = s.substring(indexStart, pos).toIntOrNull()
            pos++ // consume '$'
        } else {
            pos = indexStart
        }

        // Flags
        var leftJustify = false
        var showPlus = false
        var spaceSign = false
        var zeroPad = false
        var grouping = false

        while (pos < len) {
            when (s[pos]) {
                '<' -> reusePrevious = true
                '-' -> leftJustify = true
                '+' -> showPlus = true
                ' ' -> spaceSign = true
                '0' -> zeroPad = true
                ',' -> grouping = true
                '#', '(' -> Unit // accepted, no-op
                else -> break
            }
            pos++
        }

        // Width
        val widthStart = pos
        while (pos < len && s[pos] in '0'..'9') pos++
        val width: Int? = if (pos > widthStart) s.substring(widthStart, pos).toIntOrNull() else null

        // Precision
        var precision: Int? = null
        if (pos < len && s[pos] == '.') {
            pos++
            val precStart = pos
            while (pos < len && s[pos] in '0'..'9') pos++
            precision = if (pos > precStart) s.substring(precStart, pos).toIntOrNull() ?: 0 else 0
        }

        // Optional C length modifiers (l, ll, h, hh, z)
        while (pos < len && (s[pos] == 'l' || s[pos] == 'h' || s[pos] == 'z')) {
            pos++
        }

        if (pos >= len) return null
        val conv = s[pos]
        if (conv !in VALID_CONVERSIONS) return null

        return Specifier(
            explicitIndex = explicitIndex,
            reusePrevious = reusePrevious,
            leftJustify = leftJustify,
            showPlus = showPlus,
            spaceSign = spaceSign,
            zeroPad = zeroPad,
            grouping = grouping,
            width = width,
            precision = precision,
            conversion = conv,
            nextIndex = pos + 1,
        )
    }

    private fun formatValue(arg: Any?, spec: Specifier): String {
        return when (spec.conversion) {
            's', 'S', '@' -> {
                var text = arg?.toString() ?: "null"
                if (spec.precision != null && text.length > spec.precision) {
                    text = text.substring(0, spec.precision)
                }
                if (spec.conversion == 'S') text = text.uppercase()
                applyWidth(text, spec, isNumeric = false)
            }

            'd', 'i' -> formatInteger(arg, spec, radix = 10, uppercase = false, unsigned = false)
            'u' -> formatInteger(arg, spec, radix = 10, uppercase = false, unsigned = true)
            'x' -> formatInteger(arg, spec, radix = 16, uppercase = false, unsigned = true)
            'X' -> formatInteger(arg, spec, radix = 16, uppercase = true, unsigned = true)
            'o' -> formatInteger(arg, spec, radix = 8, uppercase = false, unsigned = true)

            'f', 'F' -> formatFloat(arg, spec, uppercase = spec.conversion == 'F')

            'e', 'E', 'g', 'G' -> {
                val d = toDouble(arg)
                var text = d.toString()
                if (spec.conversion == 'E' || spec.conversion == 'G') {
                    text = text.uppercase()
                } else {
                    text = text.lowercase()
                }
                applyWidth(text, spec, isNumeric = true)
            }

            'c', 'C' -> {
                val ch = when (arg) {
                    is Char -> arg
                    is Number -> arg.toInt().toChar()
                    is String -> arg.firstOrNull() ?: '\u0000'
                    else -> '\u0000'
                }
                val text = if (spec.conversion == 'C') ch.uppercase() else ch.toString()
                applyWidth(text, spec, isNumeric = false)
            }

            'b', 'B' -> {
                val boolVal = when (arg) {
                    null -> false
                    is Boolean -> arg
                    else -> true
                }
                val text = if (spec.conversion == 'B') boolVal.toString().uppercase() else boolVal.toString()
                applyWidth(text, spec, isNumeric = false)
            }

            else -> arg?.toString() ?: "null"
        }
    }

    private fun formatInteger(
        arg: Any?,
        spec: Specifier,
        radix: Int,
        uppercase: Boolean,
        unsigned: Boolean,
    ): String {
        val signPrefix: String
        var digits: String

        if (unsigned) {
            val uVal: ULong = when (arg) {
                is ULong -> arg
                is UInt -> arg.toULong()
                is UShort -> arg.toULong()
                is UByte -> arg.toULong()
                is Byte -> arg.toUByte().toULong()
                is Short -> arg.toUShort().toULong()
                is Int -> arg.toUInt().toULong()
                is Long -> arg.toULong()
                is Number -> arg.toLong().toULong()
                is String -> arg.toULongOrNull() ?: arg.toLongOrNull()?.toULong() ?: 0uL
                else -> 0uL
            }
            signPrefix = ""
            digits = uVal.toString(radix)
        } else {
            val value: Long = when (arg) {
                is Number -> arg.toLong()
                is ULong -> arg.toLong()
                is UInt -> arg.toLong()
                is UShort -> arg.toLong()
                is UByte -> arg.toLong()
                is String -> arg.toLongOrNull() ?: 0L
                else -> 0L
            }
            val negative = value < 0L
            signPrefix = when {
                negative -> "-"
                spec.showPlus -> "+"
                spec.spaceSign -> " "
                else -> ""
            }
            digits = if (value == Long.MIN_VALUE) {
                "9223372036854775808"
            } else {
                abs(value).toString(radix)
            }
        }

        if (spec.grouping && radix == 10) {
            digits = insertGroupingCommas(digits)
        }
        if (uppercase) {
            digits = digits.uppercase()
        }

        return applyNumericWidth(signPrefix, digits, spec)
    }

    private fun formatFloat(arg: Any?, spec: Specifier, uppercase: Boolean): String {
        val d = toDouble(arg)
        if (d.isNaN()) {
            val text = if (uppercase) "NAN" else "NaN"
            return applyWidth(text, spec, isNumeric = false)
        }

        val isNegative = d < 0.0 || (d == 0.0 && 1.0 / d < 0.0)
        val signPrefix = when {
            isNegative -> "-"
            spec.showPlus -> "+"
            spec.spaceSign -> " "
            else -> ""
        }

        if (d.isInfinite()) {
            val text = signPrefix + if (uppercase) "INFINITY" else "Infinity"
            return applyWidth(text, spec, isNumeric = false)
        }

        val precision = spec.precision ?: DEFAULT_FLOAT_PRECISION
        var formatted = formatFixedDecimal(abs(d), precision)
        if (spec.grouping) {
            val dotIdx = formatted.indexOf('.')
            formatted = if (dotIdx >= 0) {
                insertGroupingCommas(formatted.substring(0, dotIdx)) + formatted.substring(dotIdx)
            } else {
                insertGroupingCommas(formatted)
            }
        }

        return applyNumericWidth(signPrefix, formatted, spec)
    }

    internal fun formatFixedDecimal(absVal: Double, precision: Int): String {
        val p = precision.coerceAtLeast(0)
        if (absVal == 0.0) {
            return if (p == 0) "0" else "0." + "0".repeat(p)
        }

        val raw = absVal.toString()
        val expIdx = raw.indexOfAny(charArrayOf('E', 'e'))
        val mantissa: String
        val exp: Int
        if (expIdx >= 0) {
            mantissa = raw.substring(0, expIdx)
            exp = raw.substring(expIdx + 1).toInt()
        } else {
            mantissa = raw
            exp = 0
        }

        val dotIdx = mantissa.indexOf('.')
        var digits: String
        var intLen: Int
        if (dotIdx >= 0) {
            digits = mantissa.substring(0, dotIdx) + mantissa.substring(dotIdx + 1)
            intLen = dotIdx + exp
        } else {
            digits = mantissa
            intLen = mantissa.length + exp
        }

        // Strip leading zeros while keeping track of decimal position
        var firstNonZero = 0
        while (firstNonZero < digits.length && digits[firstNonZero] == '0') {
            firstNonZero++
        }
        if (firstNonZero == digits.length) {
            return if (p == 0) "0" else "0." + "0".repeat(p)
        }
        if (firstNonZero > 0) {
            digits = digits.substring(firstNonZero)
            intLen -= firstNonZero
        }

        val cutIdx = intLen + p
        if (cutIdx < 0) {
            return if (p == 0) "0" else "0." + "0".repeat(p)
        }
        if (cutIdx == 0) {
            val roundUp = digits[0] >= '5'
            return if (!roundUp) {
                if (p == 0) "0" else "0." + "0".repeat(p)
            } else {
                if (p == 0) "1" else "0." + "0".repeat(p - 1) + "1"
            }
        }

        val buf = CharArray(cutIdx) { idx ->
            if (idx < digits.length) digits[idx] else '0'
        }
        val roundDigit = if (cutIdx < digits.length) digits[cutIdx] else '0'

        var carry = if (roundDigit >= '5') 1 else 0
        var k = buf.size - 1
        while (k >= 0 && carry > 0) {
            val sum = (buf[k] - '0') + carry
            if (sum >= 10) {
                buf[k] = '0'
                carry = 1
            } else {
                buf[k] = ('0'.code + sum).toChar()
                carry = 0
            }
            k--
        }

        val rounded: String
        if (carry > 0) {
            rounded = "1" + buf.concatToString()
            intLen++
        } else {
            rounded = buf.concatToString()
        }

        val intPart: String
        val fracPart: String
        if (intLen <= 0) {
            intPart = "0"
            fracPart = "0".repeat(-intLen) + rounded
        } else {
            intPart = rounded.substring(0, intLen).trimStart('0').ifEmpty { "0" }
            fracPart = rounded.substring(intLen)
        }

        return if (p == 0) intPart else "$intPart.$fracPart"
    }

    private fun toDouble(arg: Any?): Double = when (arg) {
        is Double -> arg
        is Float -> arg.toDouble()
        is Number -> arg.toDouble()
        is ULong -> arg.toDouble()
        is UInt -> arg.toDouble()
        is UShort -> arg.toDouble()
        is UByte -> arg.toDouble()
        is String -> arg.toDoubleOrNull() ?: 0.0
        else -> 0.0
    }

    private fun insertGroupingCommas(digits: String): String {
        if (digits.length <= 3) return digits
        val sb = StringBuilder(digits.length + digits.length / 3)
        val firstGroup = digits.length % 3
        if (firstGroup > 0) {
            sb.append(digits, 0, firstGroup)
        }
        var idx = firstGroup
        while (idx < digits.length) {
            if (sb.isNotEmpty()) sb.append(',')
            sb.append(digits, idx, idx + 3)
            idx += 3
        }
        return sb.toString()
    }

    private fun applyNumericWidth(signPrefix: String, body: String, spec: Specifier): String {
        val width = spec.width ?: return signPrefix + body
        val totalLen = signPrefix.length + body.length
        if (totalLen >= width) return signPrefix + body

        val padCount = width - totalLen
        return when {
            spec.leftJustify -> signPrefix + body + " ".repeat(padCount)
            spec.zeroPad -> signPrefix + "0".repeat(padCount) + body
            else -> " ".repeat(padCount) + signPrefix + body
        }
    }

    private fun applyWidth(text: String, spec: Specifier, isNumeric: Boolean): String {
        val width = spec.width ?: return text
        if (text.length >= width) return text
        val padCount = width - text.length
        return when {
            spec.leftJustify -> text + " ".repeat(padCount)
            isNumeric && spec.zeroPad -> "0".repeat(padCount) + text
            else -> " ".repeat(padCount) + text
        }
    }

    private const val DEFAULT_FLOAT_PRECISION = 6
    private val VALID_CONVERSIONS = setOf(
        's', 'S', '@',
        'd', 'i', 'u', 'x', 'X', 'o',
        'f', 'F', 'e', 'E', 'g', 'G',
        'c', 'C', 'b', 'B',
    )
}
