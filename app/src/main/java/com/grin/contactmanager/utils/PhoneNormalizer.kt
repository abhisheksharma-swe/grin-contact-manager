package com.grin.contactmanager.utils

/**
 * Produces the key used to detect duplicate contacts.
 *
 * "+91 98765-43210", "0091 (98765) 43210" and "+919876543210" all become "+919876543210".
 * On a phone from India, mobile numbers written locally ("98765 43210", "098765 43210", "91 98765 43210")
 * become "+919876543210" too. Other numbers without a country code keep their digits only.
 */
object PhoneNormalizer {
    /** ISO country code of this phone, set once at startup. */
    @Volatile var defaultRegion: String = ""

    private const val MIN_DIGITS = 7
    private const val MAX_DIGITS = 15
    private val indianLocal = Regex("^(?:0|91)?([6-9][0-9]{9})$")
    private val indianKey = Regex("^\\+91([6-9][0-9]{9})$")

    /** Ids a contact with this key may have been saved under before local numbers were mapped to +91. */
    fun legacyKeys(key: String): List<String> {
        if (defaultRegion != "IN") return emptyList()
        val local = indianKey.matchEntire(key)?.groupValues?.get(1) ?: return emptyList()
        return listOf(local, "0$local", "91$local")
    }

    fun normalize(raw: String): String? {
        val withoutExtension = raw.trim().takeWhile { it !in "xX,;" }
        val international = withoutExtension.startsWith("+") || withoutExtension.startsWith("00")
        val digits = withoutExtension.filter(Char::isDigit).let { if (withoutExtension.startsWith("00")) it.drop(2) else it }
        if (digits.length !in MIN_DIGITS..MAX_DIGITS) return null
        if (international) return "+$digits"
        if (defaultRegion != "IN") return digits
        val indian = indianLocal.matchEntire(digits) ?: return digits
        return "+91" + indian.groupValues[1]
    }
}
