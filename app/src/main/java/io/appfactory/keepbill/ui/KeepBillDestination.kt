package io.appfactory.keepbill.ui

import androidx.annotation.StringRes
import io.appfactory.keepbill.R

enum class KeepBillDestination(
    val route: String,
    val label: String,
) {
    VAULT("vault", "Vault"),
    CAPTURE("capture", "Snap"),
    CLAIMS_TAX("claims", "Claims & Tax"),
    SETTINGS("settings", "Settings"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                VAULT -> R.string.nav_vault
                CAPTURE -> R.string.nav_capture
                CLAIMS_TAX -> R.string.nav_claims_tax
                SETTINGS -> R.string.nav_settings
            }
}

enum class VaultFilterChip(val label: String) {
    ALL("All"),
    RETURN_OPEN("Return Open"),
    EXPIRING_SOON("Expiring <=30d"),
    PROTECTED("Protected"),
    TAX_DEDUCTIBLE("Tax Deductible"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                ALL -> R.string.filter_all
                RETURN_OPEN -> R.string.filter_return_open
                EXPIRING_SOON -> R.string.filter_expiring_soon
                PROTECTED -> R.string.filter_protected
                TAX_DEDUCTIBLE -> R.string.filter_tax_deductible
            }
}

enum class CaptureMode(val label: String) {
    RECEIPT("Receipt / Invoice"),
    SERIAL_PLATE("Serial Plate"),
    BATCH_SHOEBOX("Batch Shoebox"),
    ;

    @get:StringRes
    val labelRes: Int
        get() =
            when (this) {
                RECEIPT -> R.string.capture_mode_receipt
                SERIAL_PLATE -> R.string.capture_mode_serial_plate
                BATCH_SHOEBOX -> R.string.capture_mode_batch_shoebox
            }
}
