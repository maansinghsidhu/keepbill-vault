package io.appfactory.keepbill.domain.demo

import androidx.annotation.StringRes
import io.appfactory.keepbill.R

/**
 * Identifiers for built-in realistic OCR benchmark documents.
 */
enum class DemoDocumentId {
    BEST_BUY_MIXER,
    HOME_DEPOT_MULTI,
    BOSCH_SERIAL_PLATE,
    DISCOUNT_TIRE_WINTER,
    APPLE_OFFICE_LAPTOP,
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                BEST_BUY_MIXER -> R.string.demo_best_buy_label
                HOME_DEPOT_MULTI -> R.string.demo_home_depot_label
                BOSCH_SERIAL_PLATE -> R.string.demo_bosch_label
                DISCOUNT_TIRE_WINTER -> R.string.demo_discount_tire_label
                APPLE_OFFICE_LAPTOP -> R.string.demo_apple_laptop_label
            }

    @get:StringRes
    val subtitleRes: Int
        get() =
            when (this) {
                BEST_BUY_MIXER -> R.string.demo_best_buy_subtitle
                HOME_DEPOT_MULTI -> R.string.demo_home_depot_subtitle
                BOSCH_SERIAL_PLATE -> R.string.demo_bosch_subtitle
                DISCOUNT_TIRE_WINTER -> R.string.demo_discount_tire_subtitle
                APPLE_OFFICE_LAPTOP -> R.string.demo_apple_laptop_subtitle
            }
}

/**
 * Built-in demo receipt or serial-plate OCR text fixture for instant offline evaluation.
 */
data class DemoDocumentSample(
    val id: DemoDocumentId,
    val label: String,
    val subtitle: String,
    val isSerialPlate: Boolean,
    val rawText: String,
    val defaultMerchant: String,
)

/**
 * Curated suite of realistic receipts and appliance rating plates for parser benchmarking and onboarding.
 */
object DemoReceiptBench {

    val samples: List<DemoDocumentSample> = listOf(
        DemoDocumentSample(
            id = DemoDocumentId.BEST_BUY_MIXER,
            label = "Best Buy · Stand Mixer",
            subtitle = "KitchenAid Artisan · 15-day return + 1Y warranty",
            isSerialPlate = false,
            defaultMerchant = "Best Buy",
            rawText = """
                BEST BUY #0412
                1045 GALLERIA BLVD
                Date: 2026-11-12  14:28
                Receipt #: BBY-88419204
                KitchenAid KSM150PSER Artisan Stand Mixer
                Model: KSM150PSER
                Serial: WB94827104
                SKU: 6412890
                Subtotal $419.99
                Tax $34.65
                Total $454.64
                VISA **** 4821 APPROVED
                Return Window: 15 Days
                1 Year Manufacturer Warranty
            """.trimIndent(),
        ),
        DemoDocumentSample(
            id = DemoDocumentId.HOME_DEPOT_MULTI,
            label = "Home Depot · Multi-Tool",
            subtitle = "3 hardware line items · 90-day return + 36M warranty",
            isSerialPlate = false,
            defaultMerchant = "Home Depot",
            rawText = """
                THE HOME DEPOT #6514
                Date: 2026-11-08  09:14
                Register: 07  Trans: 49201
                1x DeWalt 20V MAX Brushless Drill Kit SKU 10048219 179.00
                1x Milwaukee Packout Rolling Toolbox SKU 10059210 139.00
                2x Husky Torque Wrench Set SKU 10029188 89.00
                Subtotal 407.00
                Tax 32.56
                Total 439.56
                90-Day Return Policy
                36 Month Limited Tool Warranty
            """.trimIndent(),
        ),
        DemoDocumentSample(
            id = DemoDocumentId.BOSCH_SERIAL_PLATE,
            label = "Bosch · Serial Plate",
            subtitle = "800 Series Dishwasher rating label · E-Nr & S/N",
            isSerialPlate = true,
            defaultMerchant = "Bosch Home Appliances",
            rawText = """
                BOSCH HOME APPLIANCES
                Product: 800 Series Dishwasher
                E-Nr / Model: SHP78CM5N/01
                FD 0409
                S/N: FD890421007482
                Type: SD6P1B  120V ~ 60Hz 12A
                Manufactured: 2025
                24 Months Factory Warranty
            """.trimIndent(),
        ),
        DemoDocumentSample(
            id = DemoDocumentId.DISCOUNT_TIRE_WINTER,
            label = "Discount Tire · Winter Set",
            subtitle = "4x Michelin X-Ice Snow · 60M treadwear warranty",
            isSerialPlate = false,
            defaultMerchant = "Discount Tire",
            rawText = """
                DISCOUNT TIRE #TX-204
                Invoice: DT-992041
                Date: 2026-10-28  11:40
                4x Michelin X-Ice Snow 225/55R17
                Model: MXI-2255517
                Serial/DOT: B3KL-9921-4426
                Subtotal $796.00
                Tax $65.67
                Total $861.67
                30-Day Ride Guarantee
                60 Month Treadwear Warranty
            """.trimIndent(),
        ),
        DemoDocumentSample(
            id = DemoDocumentId.APPLE_OFFICE_LAPTOP,
            label = "Apple Store · MacBook Pro",
            subtitle = "Tax-deductible workstation · 14-day return + 12M",
            isSerialPlate = false,
            defaultMerchant = "Apple Store",
            rawText = """
                APPLE STORE #R184
                Date: 2026-11-02  16:05
                Order: W918472051
                MacBook Pro 14 M4 Work Station
                Model: A3112
                Serial: C02ZQ94XMD6R
                Tax Deductible Office Equipment
                Subtotal $1,599.00
                Tax $131.92
                Total $1,730.92
                14-Day Return
                12 Month Apple Limited Warranty
            """.trimIndent(),
        ),
    )

    /**
     * Returns the demo sample matching [id].
     */
    fun find(id: DemoDocumentId): DemoDocumentSample = samples.first { it.id == id }
}
