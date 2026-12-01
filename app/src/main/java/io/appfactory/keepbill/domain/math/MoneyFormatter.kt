package io.appfactory.keepbill.domain.math

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.util.Currency
import java.util.Locale
import kotlin.math.abs

/**
 * Locale-safe currency formatting and decimal parsing using integer minor units (cents).
 */
object MoneyFormatter {
    private val symbolsByCode =
        mapOf(
            "USD" to "$",
            "EUR" to "€",
            "GBP" to "£",
            "CAD" to "CA$",
            "AUD" to "A$",
            "JPY" to "¥",
            "CHF" to "CHF ",
        )

    fun supportedCurrencies(): List<String> = listOf("USD", "EUR", "GBP", "CAD", "AUD", "CHF", "JPY")

    fun formatMinor(
        minor: Long,
        currencyCode: String = "USD",
    ): String {
        val code = currencyCode.uppercase(Locale.US).ifBlank { "USD" }
        val formatted =
            if (code == "JPY") {
                val whole = minor / 100L
                val sign = if (whole < 0) "-" else ""
                "$sign¥${safeAbs(whole)}"
            } else {
                formatStandardCurrency(minor, code) ?: formatFallbackCurrency(minor, code)
            }
        return formatted
    }

    fun parseMajorToMinor(raw: String): Long {
        val cleaned = raw.trim().replace(",", "").replace(Regex("""[^0-9.\-]"""), "")
        if (!Regex("""^-?(\d+(\.\d*)?|\.\d+)$""").matches(cleaned)) return 0L
        return runCatching {
            BigDecimal(cleaned)
                .movePointRight(2)
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact()
        }.getOrDefault(0L)
    }

    fun isValidMoneyInput(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return true
        val cleaned = trimmed.replace(",", "").replace(Regex("""[$€£¥\s]"""), "")
        return Regex("""^\d+(\.\d{1,2})?$""").matches(cleaned)
    }

    fun formatMinorPlain(
        minor: Long,
        currencyCode: String = "USD",
    ): String {
        val fractionDigits = runCatching { Currency.getInstance(currencyCode).defaultFractionDigits }.getOrDefault(2)
        val absMinor = safeAbs(minor)
        val whole = absMinor / 100L
        val sign = if (minor < 0) "-" else ""
        if (fractionDigits == 0) return "$sign$whole"
        val cents = absMinor % 100L
        return "$sign$whole.${cents.toString().padStart(2, '0')}"
    }

    private fun safeAbs(value: Long): Long = if (value == Long.MIN_VALUE) Long.MAX_VALUE else abs(value)

    private fun formatStandardCurrency(
        minor: Long,
        code: String,
    ): String? = runCatching {
        val nf = NumberFormat.getCurrencyInstance(Locale.US)
        nf.currency = Currency.getInstance(code)
        nf.maximumFractionDigits = 2
        nf.minimumFractionDigits = 2
        nf.format(minor / 100.0)
    }.getOrNull()

    private fun formatFallbackCurrency(
        minor: Long,
        code: String,
    ): String {
        val sign = if (minor < 0) "-" else ""
        val absMinor = safeAbs(minor)
        val whole = absMinor / 100L
        val cents = absMinor % 100L
        val symbol = symbolsByCode[code] ?: "$code "
        return "$sign$symbol$whole.${cents.toString().padStart(2, '0')}"
    }
}
