package com.balkancami.app.domain.model

/**
 * Immutable, centralised bank details for voluntary support of the mosque.
 *
 * The values are fixed data supplied by the mosque and must never be translated, reformatted or
 * replaced by a third-party lookup. Only the surrounding UI labels are localised; the account
 * type is a label, not part of the bank data, so it is translated in the string resources.
 */
data class DonationBankDetails(
    val accountHolderName: String,
    val iban: String,
    val bicSwift: String,
    val bankName: String,
) {
    /** IBAN without spaces, the exact value written to the clipboard. */
    val ibanCompact: String get() = iban.replace(" ", "")

    /** Structural MOD-97 check; validity does not prove account ownership. */
    fun isIbanValid(): Boolean = isValidIban(ibanCompact)

    companion object {
        val INSTANCE = DonationBankDetails(
            accountHolderName = "ILIM VE HIZMETTE BIRLESME",
            iban = "BE04 0019 9611 7631",
            bicSwift = "GEBABEBBXXX",
            bankName = "BNP PARIBAS FORTIS (FORTIS BANK SA/NV)",
        )

        /** ISO 13616 / MOD-97 validation (letters map to 10..35). */
        fun isValidIban(iban: String): Boolean {
            val compact = iban.filterNot { it.isWhitespace() }.uppercase()
            if (compact.length < 5 || compact.length > 34) return false
            if (!compact.all { it in '0'..'9' || it in 'A'..'Z' }) return false
            val rearranged = compact.substring(4) + compact.substring(0, 4)
            var remainder = 0
            for (character in rearranged) {
                val numeric = if (character in '0'..'9') {
                    character.digitToInt()
                } else {
                    character - 'A' + 10
                }
                remainder = if (numeric >= 10) {
                    (remainder * 100 + numeric) % 97
                } else {
                    (remainder * 10 + numeric) % 97
                }
            }
            return remainder == 1
        }
    }
}
