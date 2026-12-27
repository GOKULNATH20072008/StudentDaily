package com.example.studentdaily.data

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Locale

/**
 * Exact integer minor currency units (paise for INR).
 * Never use Float or Double for persistent monetary totals.
 *
 * Example: Money(1250L) == ₹12.50
 */
@JvmInline
value class Money(val paise: Long) : Comparable<Money> {

    operator fun plus(other: Money): Money = Money(paise + other.paise)
    operator fun minus(other: Money): Money = Money(paise - other.paise)
    operator fun unaryMinus(): Money = Money(-paise)

    val isZero: Boolean get() = paise == 0L
    val isPositive: Boolean get() = paise > 0L
    val isNegative: Boolean get() = paise < 0L

    override fun compareTo(other: Money): Int = paise.compareTo(other.paise)

    fun format(symbol: String = "₹", includeDecimals: Boolean = paise % 100L != 0L): String {
        val absPaise = if (paise < 0L) -paise else paise
        val rupees = BigDecimal.valueOf(absPaise).divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP)
        val nf = NumberFormat.getNumberInstance(Locale.forLanguageTag("en-IN")).apply {
            minimumFractionDigits = if (includeDecimals) 2 else 0
            maximumFractionDigits = if (includeDecimals) 2 else 0
        }
        val sign = if (paise < 0L) "-" else ""
        return "$sign$symbol${nf.format(rupees)}"
    }

    companion object {
        val ZERO = Money(0L)

        fun fromPaise(paise: Long): Money = Money(paise)

        fun fromRupees(rupees: Double): Money {
            if (!rupees.isFinite()) return ZERO
            val bd = BigDecimal.valueOf(rupees).multiply(BigDecimal.valueOf(100))
            return Money(bd.setScale(0, RoundingMode.HALF_UP).longValueExact())
        }

        /**
         * Parses user input such as "1,250.50", "₹499", or "120" into exact paise
         * using BigDecimal (no floating-point drift). Returns null if invalid.
         */
        fun tryParse(input: String): Money? {
            val cleaned = input.trim().replace(Regex("[^0-9.\\-]"), "")
            if (cleaned.isEmpty() || cleaned == "-" || cleaned == ".") return null
            return try {
                val bd = BigDecimal(cleaned).multiply(BigDecimal.valueOf(100))
                Money(bd.setScale(0, RoundingMode.HALF_UP).longValueExact())
            } catch (_: Exception) {
                null
            }
        }
    }
}
