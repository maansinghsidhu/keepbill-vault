package io.appfactory.keepbill.ui

enum class KeepBillDestination(
    val route: String,
    val label: String,
) {
    VAULT("vault", "Vault"),
    CAPTURE("capture", "Snap"),
    CLAIMS_TAX("claims", "Claims & Tax"),
    SETTINGS("settings", "Settings"),
}

enum class VaultFilterChip(val label: String) {
    ALL("All"),
    RETURN_OPEN("Return Open"),
    EXPIRING_SOON("Expiring <=30d"),
    PROTECTED("Protected"),
    TAX_DEDUCTIBLE("Tax Deductible"),
}

enum class CaptureMode(val label: String) {
    RECEIPT("Receipt / Invoice"),
    SERIAL_PLATE("Serial Plate"),
    BATCH_SHOEBOX("Batch Shoebox"),
}
