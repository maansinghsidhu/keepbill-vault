package io.appfactory.keepbill.ui

import io.appfactory.keepbill.data.repository.VaultRepository
import io.appfactory.keepbill.domain.math.WarrantyDeadlineCalculator
import io.appfactory.keepbill.domain.model.DeadlineUrgency
import io.appfactory.keepbill.domain.model.VaultItem
import io.appfactory.keepbill.platform.AppTier
import io.appfactory.keepbill.ui.screens.vault.KeepBillUiState

internal object VaultSearchFilter {
    suspend fun computeVisible(
        state: KeepBillUiState,
        vaultRepository: VaultRepository,
    ): Pair<List<VaultItem>, Map<Long, List<String>>> {
        val query = state.searchQuery.trim()
        val reasons = mutableMapOf<Long, List<String>>()

        val baseMatches: List<VaultItem> =
            when {
                query.isEmpty() -> state.allItems
                state.tier == AppTier.PRO && state.useSemanticSearch -> {
                    val semanticHits = vaultRepository.searchSemantic(query)
                    semanticHits.forEach { hit ->
                        if (hit.matchedConcepts.isNotEmpty()) {
                            reasons[hit.item.id] = hit.matchedConcepts
                        }
                    }
                    if (semanticHits.isNotEmpty()) {
                        semanticHits.map { it.item }
                    } else {
                        vaultRepository.searchFtsKeywords(query)
                    }
                }
                else -> vaultRepository.searchFtsKeywords(query)
            }

        val today = WarrantyDeadlineCalculator.todayEpochDay()
        val filtered =
            baseMatches.filter { item ->
                val catOk = state.activeCategoryFilter == null || item.category == state.activeCategoryFilter
                val summary = WarrantyDeadlineCalculator.summarize(item, today)
                catOk && matchesChip(state.activeFilterChip, item, summary.daysUntilReturn, summary.urgency)
            }
        return filtered to reasons
    }

    private fun matchesChip(
        chip: VaultFilterChip,
        item: VaultItem,
        daysUntilReturn: Long?,
        urgency: DeadlineUrgency,
    ): Boolean = when (chip) {
        VaultFilterChip.ALL -> true
        VaultFilterChip.RETURN_OPEN -> (daysUntilReturn ?: -1L) >= 0L
        VaultFilterChip.EXPIRING_SOON ->
            urgency == DeadlineUrgency.URGENT_7D || urgency == DeadlineUrgency.EXPIRING_30D
        VaultFilterChip.PROTECTED -> urgency != DeadlineUrgency.EXPIRED
        VaultFilterChip.TAX_DEDUCTIBLE -> item.isTaxDeductible
    }
}
