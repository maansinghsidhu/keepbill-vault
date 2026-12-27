package io.appfactory.keepbill

import io.appfactory.keepbill.domain.demo.DemoDocumentId
import io.appfactory.keepbill.domain.demo.DemoReceiptBench
import io.appfactory.keepbill.domain.export.VaultBackupSerializer
import io.appfactory.keepbill.domain.math.MoneyFormatter
import io.appfactory.keepbill.domain.math.WarrantyDeadlineCalculator
import io.appfactory.keepbill.domain.model.ClaimStatus
import io.appfactory.keepbill.domain.model.DeadlineUrgency
import io.appfactory.keepbill.domain.model.ItemCategory
import io.appfactory.keepbill.domain.model.VaultItem
import io.appfactory.keepbill.domain.model.VaultLineItem
import io.appfactory.keepbill.domain.parser.StructuredReceiptParser
import io.appfactory.keepbill.domain.search.SemanticSearchEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private fun buildDomainTestItem(
    id: Long = 0L,
    title: String = "Test Item",
    purchaseDay: Long = 20000L,
    returnDay: Long? = null,
    warrantyDay: Long? = null,
): VaultItem = VaultItem(
    id = id,
    title = title,
    merchant = "Test Store",
    category = ItemCategory.OTHER,
    subtotalMinor = 9200L,
    taxMinor = 800L,
    totalMinor = 10000L,
    purchaseEpochDay = purchaseDay,
    returnDeadlineEpochDay = returnDay,
    warrantyExpiryEpochDay = warrantyDay,
    claimStatus = ClaimStatus.NONE,
)

class KeepBillDomainUnitTest {
    @Test
    fun parseReceipt_bestBuyMixer_extractsAllFields() {
        val raw = DemoReceiptBench.find(DemoDocumentId.BEST_BUY_MIXER).rawText
        val parsed = StructuredReceiptParser.parseReceipt(raw)

        assertEquals("Best Buy", parsed.merchant)
        assertEquals(45464L, parsed.totalMinor)
        assertEquals(3465L, parsed.taxMinor)
        assertEquals(41999L, parsed.subtotalMinor)
        assertEquals("KSM150PSER", parsed.modelNumber)
        assertEquals("WB94827104", parsed.serialNumber)
        assertEquals("6412890", parsed.sku)
        assertEquals(15, parsed.returnWindowDays)
        assertEquals(12, parsed.warrantyMonths)
        assertEquals(ItemCategory.KITCHEN_APPLIANCE, parsed.inferredCategory)
    }

    @Test
    fun parseReceipt_homeDepotMulti_extractsThreeLineItemsAndWarranty() {
        val raw = DemoReceiptBench.find(DemoDocumentId.HOME_DEPOT_MULTI).rawText
        val parsed = StructuredReceiptParser.parseReceipt(raw)

        assertEquals("Home Depot", parsed.merchant)
        assertEquals(3, parsed.lineItems.size)
        assertEquals(90, parsed.returnWindowDays)
        assertEquals(36, parsed.warrantyMonths)
        assertEquals(43956L, parsed.totalMinor)
    }

    @Test
    fun parseSerialPlate_boschPlate_extractsModelSerialAndYear() {
        val raw = DemoReceiptBench.find(DemoDocumentId.BOSCH_SERIAL_PLATE).rawText
        val parsed = StructuredReceiptParser.parseSerialPlate(raw)

        assertEquals("Bosch", parsed.manufacturer)
        assertEquals("SHP78CM5N/01", parsed.modelNumber)
        assertEquals("FD890421007482", parsed.serialNumber)
        assertEquals(2025, parsed.manufactureYear)
    }

    @Test
    fun parseReceipt_discountTireWinter_extractsTireWarrantyAndTotal() {
        val raw = DemoReceiptBench.find(DemoDocumentId.DISCOUNT_TIRE_WINTER).rawText
        val parsed = StructuredReceiptParser.parseReceipt(raw)

        assertEquals("Discount Tire", parsed.merchant)
        assertEquals(60, parsed.warrantyMonths)
        assertEquals(86167L, parsed.totalMinor)
        assertEquals(ItemCategory.AUTO_TIRES, parsed.inferredCategory)
    }

    @Test
    fun parseReceipt_appleOfficeLaptop_suggestsTaxDeductible() {
        val raw = DemoReceiptBench.find(DemoDocumentId.APPLE_OFFICE_LAPTOP).rawText
        val parsed = StructuredReceiptParser.parseReceipt(raw)

        assertEquals("Apple Store", parsed.merchant)
        assertTrue(parsed.isTaxDeductibleSuggested)
        assertEquals("A3112", parsed.modelNumber)
        assertEquals("C02ZQ94XMD6R", parsed.serialNumber)
    }

    @Test
    fun parseReceiptAndSerialPlate_emptyOrCorruptedInput_returnsCleanDefaults() {
        val emptyReceipt = StructuredReceiptParser.parseReceipt("")
        val blankReceipt = StructuredReceiptParser.parseReceipt("   \n\t  ")
        val corruptReceipt = StructuredReceiptParser.parseReceipt("@@@ ### ??? 999999999999999")
        val emptyPlate = StructuredReceiptParser.parseSerialPlate("")

        assertEquals(0L, emptyReceipt.totalMinor)
        assertEquals(0L, blankReceipt.totalMinor)
        assertEquals(0L, corruptReceipt.totalMinor)
        assertEquals("", emptyPlate.modelNumber)
        assertEquals("", emptyPlate.serialNumber)
    }

    @Test
    fun semanticSearch_matchesConceptualQueriesWithoutExactKeywords() {
        val items =
            listOf(
                VaultItem(
                    id = 1L,
                    title = "KitchenAid KSM150 Stand Mixer",
                    merchant = "Best Buy",
                    category = ItemCategory.KITCHEN_APPLIANCE,
                    purchaseEpochDay = 20000L,
                    notes = "Countertop baking mixer in empire red",
                ),
                VaultItem(
                    id = 2L,
                    title = "Michelin X-Ice 225/55R17",
                    merchant = "Auto Shop",
                    category = ItemCategory.AUTO_TIRES,
                    purchaseEpochDay = 20000L,
                    notes = "Cold weather set of four for sedan",
                ),
                VaultItem(
                    id = 3L,
                    title = "DeWalt 20V Brushless Drill",
                    merchant = "Home Depot",
                    category = ItemCategory.TOOLS_HARDWARE,
                    purchaseEpochDay = 20000L,
                    notes = "Cordless driver kit with charger",
                ),
                VaultItem(
                    id = 4L,
                    title = "MacBook Pro M4",
                    merchant = "Apple Store",
                    category = ItemCategory.OFFICE_DEDUCTIBLE,
                    purchaseEpochDay = 20000L,
                    notes = "Workstation for client engineering",
                ),
            )

        val kitchenHits = SemanticSearchEngine.search("kitchen appliance", items)
        val tireHits = SemanticSearchEngine.search("winter tires", items)
        val toolHits = SemanticSearchEngine.search("power tools drill", items)

        assertTrue(kitchenHits.isNotEmpty())
        assertEquals(1L, kitchenHits.first().item.id)
        assertTrue(tireHits.isNotEmpty())
        assertEquals(2L, tireHits.first().item.id)
        assertTrue(toolHits.isNotEmpty())
        assertEquals(3L, toolHits.first().item.id)
    }

    @Test
    fun semanticSearch_emptyOrBlankQuery_returnsEmptyList() {
        val items = listOf(buildDomainTestItem(id = 1L, title = "DeWalt 20V Brushless Drill"))

        assertTrue(SemanticSearchEngine.search("", items).isEmpty())
        assertTrue(SemanticSearchEngine.search("   ", items).isEmpty())
    }
}

class KeepBillMathAndExportUnitTest {
    @Test
    fun moneyFormatter_minLongAndFallbackCurrency_doNotOverflow() {
        val usdMin = MoneyFormatter.formatMinor(Long.MIN_VALUE, "USD")
        val jpyMin = MoneyFormatter.formatMinor(Long.MIN_VALUE, "JPY")
        val fallbackMin = MoneyFormatter.formatMinor(Long.MIN_VALUE, "XYZ")
        val plainMin = MoneyFormatter.formatMinorPlain(Long.MIN_VALUE)

        assertTrue(usdMin.isNotBlank())
        assertTrue(jpyMin.startsWith("-¥"))
        assertEquals("-XYZ 92233720368547758.07", fallbackMin)
        assertEquals("-92233720368547758.07", plainMin)
    }

    @Test
    fun warrantyCalculator_leapYearDatesAndZeroDurations_areAccurate() {
        val leapDay = WarrantyDeadlineCalculator.parseIsoDateToEpochDay("2024-02-29")!!
        val oneYearLater = WarrantyDeadlineCalculator.addWarrantyMonths(leapDay, 12)!!
        val ninetyDaysLater = WarrantyDeadlineCalculator.addReturnDays(leapDay, 90)!!

        assertEquals("2025-02-28", WarrantyDeadlineCalculator.formatEpochDay(oneYearLater))
        assertEquals("2024-05-29", WarrantyDeadlineCalculator.formatEpochDay(ninetyDaysLater))
        assertNull(WarrantyDeadlineCalculator.addReturnDays(leapDay, 0))
        assertNull(WarrantyDeadlineCalculator.addWarrantyMonths(leapDay, 0))
    }

    @Test
    fun warrantyCalculator_clampingAndInvalidDates_stayWithinEpochBounds() {
        assertEquals(
            WarrantyDeadlineCalculator.MIN_SAFE_EPOCH_DAY,
            WarrantyDeadlineCalculator.clampEpochDay(Long.MIN_VALUE),
        )
        assertEquals(
            WarrantyDeadlineCalculator.MAX_SAFE_EPOCH_DAY,
            WarrantyDeadlineCalculator.clampEpochDay(Long.MAX_VALUE),
        )
        assertEquals("1970-01-01", WarrantyDeadlineCalculator.formatEpochDay(-999999L))
        assertEquals("2100-12-31", WarrantyDeadlineCalculator.formatEpochDay(999999L))

        assertNull(WarrantyDeadlineCalculator.parseIsoDateToEpochDay("1969-12-31"))
        assertNull(WarrantyDeadlineCalculator.parseIsoDateToEpochDay("2101-01-01"))
        assertNull(WarrantyDeadlineCalculator.parseIsoDateToEpochDay("2024-02-30"))
        assertNull(WarrantyDeadlineCalculator.parseIsoDateToEpochDay("invalid"))

        assertEquals(
            WarrantyDeadlineCalculator.MAX_SAFE_EPOCH_DAY,
            WarrantyDeadlineCalculator.addReturnDays(WarrantyDeadlineCalculator.MAX_SAFE_EPOCH_DAY, 90),
        )
        assertEquals(
            WarrantyDeadlineCalculator.MAX_SAFE_EPOCH_DAY,
            WarrantyDeadlineCalculator.addWarrantyMonths(WarrantyDeadlineCalculator.MAX_SAFE_EPOCH_DAY, 24),
        )
    }

    @Test
    fun warrantyCalculator_summarize_resolvesAllUrgencyBoundaries() {
        val baseDay = WarrantyDeadlineCalculator.parseIsoDateToEpochDay("2026-01-01")!!
        val today = baseDay + 100L

        val returnZeroDay =
            buildDomainTestItem(id = 1L, purchaseDay = baseDay, returnDay = today, warrantyDay = today + 200L)
        val returnSevenDay =
            buildDomainTestItem(id = 2L, purchaseDay = baseDay, returnDay = today + 7L, warrantyDay = today + 200L)
        val returnEightDay =
            buildDomainTestItem(id = 3L, purchaseDay = baseDay, returnDay = today + 8L, warrantyDay = today + 200L)
        val warrantyEightDay =
            buildDomainTestItem(id = 4L, purchaseDay = baseDay, returnDay = today - 1L, warrantyDay = today + 8L)
        val warrantyThirtyDay =
            buildDomainTestItem(id = 5L, purchaseDay = baseDay, returnDay = null, warrantyDay = today + 30L)
        val warrantyThirtyOneDay =
            buildDomainTestItem(id = 6L, purchaseDay = baseDay, returnDay = today - 1L, warrantyDay = today + 31L)
        val expiredBoth =
            buildDomainTestItem(id = 7L, purchaseDay = baseDay, returnDay = today - 1L, warrantyDay = today - 1L)

        assertEquals(DeadlineUrgency.URGENT_7D, WarrantyDeadlineCalculator.summarize(returnZeroDay, today).urgency)
        assertEquals(DeadlineUrgency.URGENT_7D, WarrantyDeadlineCalculator.summarize(returnSevenDay, today).urgency)
        assertEquals(DeadlineUrgency.RETURN_OPEN, WarrantyDeadlineCalculator.summarize(returnEightDay, today).urgency)
        assertEquals(
            DeadlineUrgency.EXPIRING_30D,
            WarrantyDeadlineCalculator.summarize(warrantyEightDay, today).urgency,
        )
        assertEquals(
            DeadlineUrgency.EXPIRING_30D,
            WarrantyDeadlineCalculator.summarize(warrantyThirtyDay, today).urgency,
        )
        assertEquals(
            DeadlineUrgency.PROTECTED,
            WarrantyDeadlineCalculator.summarize(warrantyThirtyOneDay, today).urgency,
        )
        assertEquals(DeadlineUrgency.EXPIRED, WarrantyDeadlineCalculator.summarize(expiredBoth, today).urgency)
    }

    @Test
    fun warrantyCalculator_findPendingAlerts_respectsWindowFlags() {
        val baseDay = WarrantyDeadlineCalculator.parseIsoDateToEpochDay("2026-01-01")!!
        val today = baseDay + 100L
        val items =
            listOf(
                buildDomainTestItem(id = 1L, purchaseDay = baseDay, returnDay = today + 5L, warrantyDay = today + 25L),
                buildDomainTestItem(id = 2L, purchaseDay = baseDay, returnDay = today + 40L, warrantyDay = today + 7L),
            )

        val both = WarrantyDeadlineCalculator.findPendingAlerts(items, today, enable30d = true, enable7d = true)
        val only7d = WarrantyDeadlineCalculator.findPendingAlerts(items, today, enable30d = false, enable7d = true)
        val only30d = WarrantyDeadlineCalculator.findPendingAlerts(items, today, enable30d = true, enable7d = false)

        assertEquals(3, both.size)
        assertEquals(listOf(5L, 7L, 25L), both.map { it.daysRemaining })
        assertEquals(2, only7d.size)
        assertTrue(only7d.all { it.daysRemaining <= 7L })
        assertEquals(1, only30d.size)
        assertEquals(25L, only30d.first().daysRemaining)
    }

    @Test
    fun warrantyCalculator_summarizeRadar_totalsProtectedAndDeductibleItems() {
        val baseDay = WarrantyDeadlineCalculator.parseIsoDateToEpochDay("2026-01-01")!!
        val today = baseDay + 100L
        val items =
            listOf(
                buildDomainTestItem(id = 1L, purchaseDay = baseDay, returnDay = today + 10L, warrantyDay = today + 180L)
                    .copy(totalMinor = 20000L, isTaxDeductible = true),
                buildDomainTestItem(id = 2L, purchaseDay = baseDay, returnDay = today - 5L, warrantyDay = today + 20L)
                    .copy(totalMinor = 35000L, isTaxDeductible = false),
                buildDomainTestItem(id = 3L, purchaseDay = baseDay, returnDay = today - 20L, warrantyDay = today - 2L)
                    .copy(totalMinor = 15000L, isTaxDeductible = true),
            )

        val radar = WarrantyDeadlineCalculator.summarizeRadar(items, "USD", today)

        assertEquals(3, radar.totalItems)
        assertEquals(1, radar.openReturnsCount)
        assertEquals(1, radar.expiring30dCount)
        assertEquals(2, radar.activeCoverageCount)
        assertEquals(55000L, radar.protectedTotalMinor)
        assertEquals(35000L, radar.deductibleTotalMinor)
    }

    @Test
    fun backupSerializer_jsonRoundTrip_preservesItemsAndLineItems() {
        val line =
            VaultLineItem(
                id = 10L,
                itemId = 1L,
                name = "DeWalt 20V MAX Brushless Drill Kit",
                quantity = 1,
                totalPriceMinor = 17900L,
                category = ItemCategory.TOOLS_HARDWARE,
                warrantyMonths = 36,
                sku = "10048219",
            )
        val item =
            buildDomainTestItem(id = 1L, title = "Home Depot Tool Bundle")
                .copy(merchant = "Home Depot", totalMinor = 19332L, taxMinor = 1432L, lineItems = listOf(line))

        val encoded = VaultBackupSerializer.encodeJsonBackup(listOf(item), "USD", exportedAtMs = 1700000000000L)
        val decoded = VaultBackupSerializer.decodeJsonBackup(encoded)

        assertTrue(decoded.isSuccess)
        val payload = decoded.getOrThrow()
        assertEquals(1, payload.items.size)
        assertEquals(item.title, payload.items.first().title)
        assertEquals(1, payload.items.first().lineItems.size)
        assertEquals(line.name, payload.items.first().lineItems.first().name)
        assertEquals(line.sku, payload.items.first().lineItems.first().sku)
    }

    @Test
    fun backupSerializer_decodeJsonBackup_sanitizesOutOfBoundsAndFailsOnInvalid() {
        assertTrue(VaultBackupSerializer.decodeJsonBackup("").isFailure)
        assertTrue(VaultBackupSerializer.decodeJsonBackup("   ").isFailure)
        assertTrue(VaultBackupSerializer.decodeJsonBackup("{not valid json").isFailure)

        val wildLine = VaultLineItem(name = "Wild Line", quantity = 0, totalPriceMinor = -50L)
        val wildLineHigh = VaultLineItem(name = "Bulk Line", quantity = 50_000, totalPriceMinor = 5_000_000_000L)
        val wildItem =
            buildDomainTestItem(id = 9L, title = "   ", purchaseDay = -500_000L, warrantyDay = 999_999L).copy(
                merchant = "",
                currencyCode = "euro",
                subtotalMinor = -25L,
                taxMinor = 5_000_000_000L,
                totalMinor = 9_999_999_999L,
                lineItems = listOf(wildLine, wildLineHigh),
            )
        val json = VaultBackupSerializer.encodeJsonBackup(listOf(wildItem), exportedAtMs = 1700000000000L)
        val decoded = VaultBackupSerializer.decodeJsonBackup(json).getOrThrow().items.first()

        assertEquals("Imported Receipt", decoded.title)
        assertEquals("Store", decoded.merchant)
        assertEquals("EUR", decoded.currencyCode)
        assertEquals(WarrantyDeadlineCalculator.MIN_SAFE_EPOCH_DAY, decoded.purchaseEpochDay)
        assertEquals(WarrantyDeadlineCalculator.MAX_SAFE_EPOCH_DAY, decoded.warrantyExpiryEpochDay)
        assertEquals(0L, decoded.subtotalMinor)
        assertEquals(1_000_000_000L, decoded.taxMinor)
        assertEquals(1_000_000_000L, decoded.totalMinor)
        assertEquals(1, decoded.lineItems[0].quantity)
        assertEquals(0L, decoded.lineItems[0].totalPriceMinor)
        assertEquals(9999, decoded.lineItems[1].quantity)
        assertEquals(1_000_000_000L, decoded.lineItems[1].totalPriceMinor)
    }

    @Test
    fun backupSerializer_encodeCsvRegister_escapesFormulaPrefixes() {
        val maliciousItems =
            listOf(
                buildDomainTestItem(id = 1L, title = "=CMD|' /C calc'!A0").copy(merchant = "+SUM(A1:A2)"),
                buildDomainTestItem(id = 2L, title = "-1+1").copy(merchant = "@HYPERLINK(\"http://x\")"),
                buildDomainTestItem(id = 3L, title = "\t=EVIL()").copy(merchant = "  =SPACE_CMD()"),
            )

        val csv = VaultBackupSerializer.encodeCsvRegister(maliciousItems)

        assertTrue(csv.contains("\"'=CMD|' /C calc'!A0\""))
        assertTrue(csv.contains("\"'+SUM(A1:A2)\""))
        assertTrue(csv.contains("\"'-1+1\""))
        assertTrue(csv.contains("\"'@HYPERLINK(\"\"http://x\"\")\""))
        assertTrue(csv.contains("\"'\t=EVIL()\""))
        assertTrue(csv.contains("\"'  =SPACE_CMD()\""))
        assertFalse(csv.contains(",\"=CMD"))
    }

    @Test
    fun backupSerializer_decodeJsonBackup_rejectsOversizedOrMalformedCurrency() {
        val oversized = "a".repeat(10 * 1024 * 1024 + 1)
        assertTrue(VaultBackupSerializer.decodeJsonBackup(oversized).isFailure)

        val json =
            VaultBackupSerializer.encodeJsonBackup(
                listOf(buildDomainTestItem(id = 1L, title = "Item").copy(currencyCode = "12$")),
            )
        val decoded = VaultBackupSerializer.decodeJsonBackup(json).getOrThrow().items.first()
        assertEquals("USD", decoded.currencyCode)
    }

    @Test
    fun backupSerializer_buildTaxYearBundle_filtersByYearAndDeductible() {
        val y2026a = WarrantyDeadlineCalculator.parseIsoDateToEpochDay("2026-03-15")!!
        val y2026b = WarrantyDeadlineCalculator.parseIsoDateToEpochDay("2026-11-02")!!
        val y2025 = WarrantyDeadlineCalculator.parseIsoDateToEpochDay("2025-12-20")!!

        val items =
            listOf(
                buildDomainTestItem(id = 1L, purchaseDay = y2026a)
                    .copy(totalMinor = 10000L, taxMinor = 800L, isTaxDeductible = true),
                buildDomainTestItem(id = 2L, purchaseDay = y2026b)
                    .copy(totalMinor = 25000L, taxMinor = 2000L, isTaxDeductible = false),
                buildDomainTestItem(id = 3L, purchaseDay = y2025)
                    .copy(totalMinor = 50000L, taxMinor = 4000L, isTaxDeductible = true),
                buildDomainTestItem(id = 4L, purchaseDay = y2026b)
                    .copy(totalMinor = 30000L, taxMinor = 2400L, isTaxDeductible = true),
            )

        val bundle = VaultBackupSerializer.buildTaxYearBundle(items, taxYear = 2026, defaultCurrency = "USD")

        assertEquals(2026, bundle.taxYear)
        assertEquals(listOf(1L, 4L), bundle.items.map { it.id })
        assertEquals(40000L, bundle.totalSpendMinor)
        assertEquals(3200L, bundle.totalTaxMinor)
    }
}
