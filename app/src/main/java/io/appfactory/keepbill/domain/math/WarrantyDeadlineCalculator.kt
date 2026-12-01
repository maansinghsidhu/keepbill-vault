package io.appfactory.keepbill.domain.math

import io.appfactory.keepbill.domain.model.DeadlineUrgency
import io.appfactory.keepbill.domain.model.PendingAlertCandidate
import io.appfactory.keepbill.domain.model.VaultItem
import io.appfactory.keepbill.domain.model.VaultRadarSummary
import io.appfactory.keepbill.domain.model.WarrantyTimelineSummary
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Pure JVM warranty & return-deadline timeline calculations (leap-year, timezone, and epoch-day bounds safe).
 */
object WarrantyDeadlineCalculator {
    private val isoDateFormatter: DateTimeFormatter = DateTimeFormatter.ISO_LOCAL_DATE
    val MIN_SAFE_EPOCH_DAY: Long = LocalDate.of(1970, 1, 1).toEpochDay()
    val MAX_SAFE_EPOCH_DAY: Long = LocalDate.of(2100, 12, 31).toEpochDay()

    fun clampEpochDay(epochDay: Long): Long = epochDay.coerceIn(MIN_SAFE_EPOCH_DAY, MAX_SAFE_EPOCH_DAY)

    fun todayEpochDay(zoneId: ZoneId = ZoneId.systemDefault()): Long = LocalDate.now(zoneId).toEpochDay()

    fun formatEpochDay(epochDay: Long): String = LocalDate.ofEpochDay(clampEpochDay(epochDay)).format(isoDateFormatter)

    fun parseIsoDateToEpochDay(raw: String): Long? = runCatching {
        val parsed = LocalDate.parse(raw.trim(), isoDateFormatter).toEpochDay()
        if (parsed in MIN_SAFE_EPOCH_DAY..MAX_SAFE_EPOCH_DAY) parsed else null
    }.getOrNull()

    fun addReturnDays(
        purchaseEpochDay: Long,
        returnDays: Int,
    ): Long? = if (returnDays <= 0) {
        null
    } else {
        val safeStart = clampEpochDay(purchaseEpochDay)
        clampEpochDay(LocalDate.ofEpochDay(safeStart).plusDays(returnDays.coerceAtMost(3650).toLong()).toEpochDay())
    }

    fun addWarrantyMonths(
        purchaseEpochDay: Long,
        warrantyMonths: Int,
    ): Long? = if (warrantyMonths <= 0) {
        null
    } else {
        val safeStart = clampEpochDay(purchaseEpochDay)
        clampEpochDay(
            LocalDate.ofEpochDay(safeStart).plusMonths(warrantyMonths.coerceAtMost(360).toLong()).toEpochDay(),
        )
    }

    fun taxYearOf(epochDay: Long): Int = LocalDate.ofEpochDay(clampEpochDay(epochDay)).year

    fun summarize(
        item: VaultItem,
        todayEpochDay: Long = todayEpochDay(),
    ): WarrantyTimelineSummary = DeadlineSummaryFormatter.buildSummary(item, clampEpochDay(todayEpochDay))

    fun summarizeRadar(
        items: List<VaultItem>,
        defaultCurrency: String,
        todayEpochDay: Long = todayEpochDay(),
    ): VaultRadarSummary {
        var openReturns = 0
        var urgent7d = 0
        var expiring30d = 0
        var activeCoverage = 0
        var protectedTotal = 0L
        var deductibleTotal = 0L
        val safeToday = clampEpochDay(todayEpochDay)

        items.forEach { item ->
            val summary = summarize(item, safeToday)
            if ((summary.daysUntilReturn ?: -1L) >= 0L) openReturns++
            when (summary.urgency) {
                DeadlineUrgency.URGENT_7D -> {
                    urgent7d++
                    activeCoverage++
                    protectedTotal += item.totalMinor.coerceAtLeast(0L)
                }
                DeadlineUrgency.EXPIRING_30D -> {
                    expiring30d++
                    activeCoverage++
                    protectedTotal += item.totalMinor.coerceAtLeast(0L)
                }
                DeadlineUrgency.RETURN_OPEN, DeadlineUrgency.PROTECTED -> {
                    activeCoverage++
                    protectedTotal += item.totalMinor.coerceAtLeast(0L)
                }
                DeadlineUrgency.EXPIRED -> Unit
            }
            if (item.isTaxDeductible) deductibleTotal += item.totalMinor.coerceAtLeast(0L)
        }

        return VaultRadarSummary(
            totalItems = items.size,
            openReturnsCount = openReturns,
            urgent7dCount = urgent7d,
            expiring30dCount = expiring30d,
            activeCoverageCount = activeCoverage,
            protectedTotalMinor = protectedTotal,
            deductibleTotalMinor = deductibleTotal,
            currencyCode = defaultCurrency,
        )
    }

    fun findPendingAlerts(
        items: List<VaultItem>,
        todayEpochDay: Long = todayEpochDay(),
        enable30d: Boolean = true,
        enable7d: Boolean = true,
    ): List<PendingAlertCandidate> {
        val safeToday = clampEpochDay(todayEpochDay)
        return items
            .flatMap { DeadlineSummaryFormatter.collectItemAlerts(it, safeToday, enable30d, enable7d) }
            .sortedBy { it.daysRemaining }
    }
}
