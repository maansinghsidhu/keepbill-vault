package io.appfactory.keepbill.domain.math

import io.appfactory.keepbill.domain.model.AlertWindowKind
import io.appfactory.keepbill.domain.model.DeadlineUrgency
import io.appfactory.keepbill.domain.model.PendingAlertCandidate
import io.appfactory.keepbill.domain.model.VaultItem
import io.appfactory.keepbill.domain.model.WarrantyTimelineSummary
import java.time.LocalDate
import java.time.temporal.ChronoUnit

internal object DeadlineSummaryFormatter {
    fun buildSummary(
        item: VaultItem,
        todayEpochDay: Long,
    ): WarrantyTimelineSummary {
        val daysToReturn = item.returnDeadlineEpochDay?.let { it - todayEpochDay }
        val daysToWarranty = item.warrantyExpiryEpochDay?.let { it - todayEpochDay }
        val urgency = resolveUrgency(daysToReturn, daysToWarranty)
        val in7d = inWindow(daysToReturn, 0L..7L) || inWindow(daysToWarranty, 0L..7L)
        val in30d = inWindow(daysToReturn, 8L..30L) || inWindow(daysToWarranty, 8L..30L)

        return WarrantyTimelineSummary(
            daysUntilReturn = daysToReturn,
            daysUntilWarrantyExpiry = daysToWarranty,
            returnFractionRemaining =
            remainingFraction(item.purchaseEpochDay, item.returnDeadlineEpochDay, todayEpochDay),
            warrantyFractionRemaining =
            remainingFraction(item.purchaseEpochDay, item.warrantyExpiryEpochDay, todayEpochDay),
            urgency = urgency,
            primaryStatusLabel = primaryStatusLabel(daysToReturn, daysToWarranty),
            secondaryStatusLabel = secondaryStatusLabel(item, daysToReturn, daysToWarranty),
            isIn30dAlertWindow = in30d,
            isIn7dAlertWindow = in7d,
        )
    }

    fun collectItemAlerts(
        item: VaultItem,
        todayEpochDay: Long,
        enable30d: Boolean,
        enable7d: Boolean,
    ): List<PendingAlertCandidate> {
        val windows =
            listOfNotNull(
                item.returnDeadlineEpochDay?.let {
                    Triple("Return Deadline", AlertWindowKind.RETURN_7D to AlertWindowKind.RETURN_30D, it)
                },
                item.warrantyExpiryEpochDay?.let {
                    Triple("Warranty Expiry", AlertWindowKind.WARRANTY_7D to AlertWindowKind.WARRANTY_30D, it)
                },
            )
        val todayDate = LocalDate.ofEpochDay(WarrantyDeadlineCalculator.clampEpochDay(todayEpochDay))
        return windows.mapNotNull { (label, kinds, deadlineDay) ->
            val safeDeadline = WarrantyDeadlineCalculator.clampEpochDay(deadlineDay)
            val days = ChronoUnit.DAYS.between(todayDate, LocalDate.ofEpochDay(safeDeadline))
            val match =
                when {
                    enable7d && item.alert7dEnabled && days in 0..7 -> "$label (7d)" to kinds.first
                    enable30d && item.alert30dEnabled && days in 8..30 -> "$label (30d)" to kinds.second
                    else -> null
                }
            match?.let { (tag, windowKind) ->
                PendingAlertCandidate(
                    itemId = item.id,
                    title = item.title,
                    merchant = item.merchant,
                    alertKind = tag,
                    daysRemaining = days,
                    deadlineEpochDay = deadlineDay,
                    windowKind = windowKind,
                )
            }
        }
    }

    private fun inWindow(
        days: Long?,
        range: LongRange,
    ): Boolean = days != null && days in range

    private fun remainingFraction(
        purchaseEpochDay: Long,
        deadlineEpochDay: Long?,
        todayEpochDay: Long,
    ): Float {
        if (deadlineEpochDay == null) return 0f
        val totalSpan = (deadlineEpochDay - purchaseEpochDay).coerceAtLeast(1L)
        val remaining = (deadlineEpochDay - todayEpochDay).coerceIn(0L, totalSpan)
        return (remaining.toFloat() / totalSpan.toFloat()).coerceIn(0f, 1f)
    }

    private fun resolveUrgency(
        daysToReturn: Long?,
        daysToWarranty: Long?,
    ): DeadlineUrgency = when {
        inWindow(daysToReturn, 0L..7L) || inWindow(daysToWarranty, 0L..7L) -> DeadlineUrgency.URGENT_7D
        daysToReturn != null && daysToReturn > 7 -> DeadlineUrgency.RETURN_OPEN
        inWindow(daysToWarranty, 8L..30L) -> DeadlineUrgency.EXPIRING_30D
        daysToWarranty != null && daysToWarranty > 30 -> DeadlineUrgency.PROTECTED
        daysToWarranty == null && daysToReturn == null -> DeadlineUrgency.PROTECTED
        else -> DeadlineUrgency.EXPIRED
    }

    private fun primaryStatusLabel(
        daysToReturn: Long?,
        daysToWarranty: Long?,
    ): String = when {
        inWindow(daysToReturn, 0L..7L) -> "Return ends in ${daysToReturn}d"
        daysToReturn != null && daysToReturn > 7 -> "Return open: ${daysToReturn}d left"
        daysToWarranty != null && daysToWarranty < 0 -> "Warranty ended ${-daysToWarranty}d ago"
        daysToWarranty == 0L -> "Warranty expires today"
        inWindow(daysToWarranty, 1L..30L) -> "Warranty ends in ${daysToWarranty}d"
        daysToWarranty != null -> "${daysToWarranty}d warranty left"
        else -> "Archived receipt"
    }

    private fun secondaryStatusLabel(
        item: VaultItem,
        daysToReturn: Long?,
        daysToWarranty: Long?,
    ): String = when {
        daysToWarranty != null && daysToReturn != null && daysToReturn >= 0 ->
            "Warranty: ${WarrantyDeadlineCalculator.formatEpochDay(item.warrantyExpiryEpochDay!!)}"
        daysToReturn != null && daysToReturn < 0 ->
            "Return closed ${WarrantyDeadlineCalculator.formatEpochDay(item.returnDeadlineEpochDay!!)}"
        item.warrantyExpiryEpochDay != null ->
            "Expires ${WarrantyDeadlineCalculator.formatEpochDay(item.warrantyExpiryEpochDay)}"
        else ->
            "Purchased ${WarrantyDeadlineCalculator.formatEpochDay(item.purchaseEpochDay)}"
    }
}
