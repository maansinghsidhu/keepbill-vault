package io.appfactory.keepbill.domain.parser

import io.appfactory.keepbill.domain.catalog.WarrantyPolicyCatalog
import io.appfactory.keepbill.domain.math.MoneyFormatter
import io.appfactory.keepbill.domain.math.WarrantyDeadlineCalculator
import io.appfactory.keepbill.domain.model.ParsedLineItem
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val usDateRegex = Regex("""\b(0?[1-9]|1[0-2])[/-](0?[1-9]|[12]\d|3[01])[/-](20[1-3]\d|\d{2})\b""")
private val priceAtEndRegex =
    Regex(
        """(.+?)\s+(?:[$€£¥]|CAD|CA\$|USD|JPY)?\s*(\d{1,7}(?:,\d{3})*\.\d{2})\s*[A-Z]?\s*$""",
    )
private val wholeYenAtEndRegex =
    Regex(
        """(.+?)\s+(?:¥|JPY)\s*(\d{1,7}(?:,\d{3})*)\s*$""",
    )

internal object ReceiptFieldExtractors {
    private val isoRegex = Regex("""\b(20[1-3]\d)-(0[1-9]|1[0-2])-(0[1-9]|[12]\d|3[01])\b""")
    private val monthNameRegex =
        Regex(
            """\b(Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)[a-z]*\s+(\d{1,2}),?\s+(20[1-3]\d)\b""",
            RegexOption.IGNORE_CASE,
        )
    private val priceAtEndRegex =
        Regex(
            """(.+?)\s+(?:[$€£¥]|CAD|CA\$|USD|JPY)?\s*(\d{1,7}(?:,\d{3})*\.\d{2})\s*[A-Z]?\s*$""",
        )
    private val wholeYenAtEndRegex =
        Regex(
            """(.+?)\s+(?:¥|JPY)\s*(\d{1,7}(?:,\d{3})*)\s*$""",
        )
    private val qtyPrefixRegex = Regex("""^(\d{1,2})\s*[xX×]\s+(.+)$""")
    val skuInlineRegex = Regex("""\b(?:SKU|ITEM|PART|#)[:\s#-]*([A-Z0-9-]{4,18})\b""", RegexOption.IGNORE_CASE)
    val modelRegex =
        Regex(
            """(?:E-Nr\s*/\s*Model|Model\s*#|Model(?:\s*No\.?)?|M/N|E-Nr)\s*[:#-]?\s*([A-Z0-9][A-Z0-9/_-]{2,24})""",
            RegexOption.IGNORE_CASE,
        )
    val serialRegex =
        Regex(
            """(?:Serial(?:\s*/\s*DOT)?|S/N|Serial\s*#|Serial\s*No\.?|SN)\s*[:#-]?\s*([A-Z0-9][A-Z0-9-]{4,28})""",
            RegexOption.IGNORE_CASE,
        )
    private val returnDaysRegex =
        Regex("""(\d{1,3})\s*[-]?\s*day[s]?\s*(?:return|exchange)""", RegexOption.IGNORE_CASE)
    private val returnLabelDaysRegex =
        Regex("""return\s*(?:window|policy)?\s*[:#-]?\s*(\d{1,3})\s*day""", RegexOption.IGNORE_CASE)
    private val warrantyYearsRegex =
        Regex("""(\d{1,2})\s*[-]?\s*year[s]?\s*(?:[a-z]+\s+){0,3}warranty""", RegexOption.IGNORE_CASE)
    private val warrantyMonthsRegex =
        Regex("""(\d{1,3})\s*[-]?\s*month[s]?\s*(?:[a-z]+\s+){0,3}warranty""", RegexOption.IGNORE_CASE)

    private val summaryKeywords =
        listOf("subtotal", "sub total", "tax", "hst", "gst", "vat", "total", "balance", "change", "visa", "mastercard")

    fun detectCurrency(
        rawText: String,
        defaultCurrency: String,
    ): String = when {
        rawText.contains("CAD") || rawText.contains("CA$") -> "CAD"
        rawText.contains("EUR") || rawText.contains("€") -> "EUR"
        rawText.contains("GBP") || rawText.contains("£") -> "GBP"
        rawText.contains("CHF") -> "CHF"
        rawText.contains("JPY") || rawText.contains("¥") -> "JPY"
        rawText.contains("$") || rawText.contains("USD") -> "USD"
        else -> defaultCurrency
    }

    fun extractPurchaseEpochDay(rawText: String): Long? {
        val iso = isoRegex.find(rawText)?.value?.let { WarrantyDeadlineCalculator.parseIsoDateToEpochDay(it) }
        val named =
            if (iso == null) {
                monthNameRegex.find(rawText)?.let { m ->
                    val clean = "${m.groupValues[1]} ${m.groupValues[2]} ${m.groupValues[3]}"
                    runCatching {
                        LocalDate.parse(clean, DateTimeFormatter.ofPattern("MMM d yyyy", Locale.US)).toEpochDay()
                    }.getOrNull()
                }
            } else {
                null
            }
        val slash =
            if (iso == null && named == null) {
                parseSlashDate(rawText)
            } else {
                null
            }
        return iso ?: named ?: slash
    }

    fun extractLabeledAmount(
        lines: List<String>,
        labels: List<String> = emptyList(),
    ): Long = if (labels.isEmpty()) {
        lines
            .mapNotNull(::extractPriceToken)
            .maxOfOrNull { MoneyFormatter.parseMajorToMinor(it) } ?: 0L
    } else {
        lines
            .asReversed()
            .asSequence()
            .filter { line -> matchesAmountLabel(line.lowercase(Locale.US), labels) }
            .mapNotNull(::extractPriceToken)
            .map { MoneyFormatter.parseMajorToMinor(it) }
            .firstOrNull { it > 0L } ?: 0L
    }

    fun extractLineItems(lines: List<String>): List<ParsedLineItem> = lines.mapNotNull(::parseSingleLineItem)

    fun extractFirstMatch(
        regex: Regex,
        text: String,
    ): String = regex.find(text)?.groupValues?.getOrNull(1)?.trim().orEmpty()

    fun extractReturnDays(rawText: String): Int? = returnDaysRegex.find(rawText)?.groupValues?.get(1)?.toIntOrNull()
        ?: returnLabelDaysRegex.find(rawText)?.groupValues?.get(1)?.toIntOrNull()

    fun extractWarrantyMonths(rawText: String): Int? {
        val months = warrantyMonthsRegex.find(rawText)?.groupValues?.get(1)?.toIntOrNull()
        val years = warrantyYearsRegex.find(rawText)?.groupValues?.get(1)?.toIntOrNull()?.times(12)
        return months ?: years
    }

    private fun parseSingleLineItem(line: String): ParsedLineItem? {
        val lower = line.lowercase(Locale.US)
        val isMeta =
            summaryKeywords.any { lower.startsWith(it) || lower.contains(" $it:") || lower.contains(" $it ") } ||
                lower.startsWith("model") ||
                lower.startsWith("serial") ||
                lower.startsWith("date")
        val priceMatch = if (isMeta) null else priceAtEndRegex.find(line)
        val priceMinor = priceMatch?.groupValues?.get(2)?.let { MoneyFormatter.parseMajorToMinor(it) } ?: 0L
        if (priceMatch == null || priceMinor <= 0L) return null

        val rawBody = priceMatch.groupValues[1].trim()
        val qtyMatch = qtyPrefixRegex.find(rawBody)
        val qty = qtyMatch?.groupValues?.get(1)?.toIntOrNull()?.coerceAtLeast(1) ?: 1
        val body = qtyMatch?.groupValues?.get(2)?.trim() ?: rawBody
        val sku = extractFirstMatch(skuInlineRegex, body)
        val cleanName =
            body
                .replace(skuInlineRegex, "")
                .replace(Regex("""\s{2,}"""), " ")
                .trim()
                .trimEnd('-', ':', '#')
        return if (cleanName.length < 3) {
            null
        } else {
            val lineCat = WarrantyPolicyCatalog.inferCategoryFromText(cleanName)
            ParsedLineItem(
                name = cleanName,
                quantity = qty,
                totalPriceMinor = priceMinor,
                inferredCategory = lineCat,
                inferredWarrantyMonths = lineCat.defaultWarrantyMonths,
                sku = sku,
            )
        }
    }
}

private fun extractPriceToken(line: String): String? = priceAtEndRegex.find(line)?.groupValues?.get(2)
    ?: wholeYenAtEndRegex.find(line)?.groupValues?.get(2)

private fun parseSlashDate(rawText: String): Long? {
    val match = usDateRegex.find(rawText) ?: return null
    val m = match.groupValues[1].toIntOrNull()
    val d = match.groupValues[2].toIntOrNull()
    val yRaw = match.groupValues[3].toIntOrNull()
    val y = if (yRaw != null && yRaw < 100) 2000 + yRaw else yRaw
    return if (m != null && d != null && y != null) {
        runCatching { LocalDate.of(y, m, d).toEpochDay() }.getOrNull()
    } else {
        null
    }
}

private fun matchesAmountLabel(
    lower: String,
    labels: List<String>,
): Boolean {
    val isSubtotalLine =
        lower.contains("subtotal") || lower.contains("sub-total") || lower.contains("sub total")
    val excludeSubtotal = "total" in labels && isSubtotalLine && !labels.contains("subtotal")
    if (excludeSubtotal) return false
    return labels.any { label ->
        lower.startsWith(label) || lower.contains(" $label") || lower.contains("$label:")
    }
}
