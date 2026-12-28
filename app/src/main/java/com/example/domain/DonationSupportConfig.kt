package com.example.domain

import java.net.URLEncoder
import java.nio.charset.StandardCharsets

/**
 * Single source of truth for voluntary indie support (UPI) details across the app.
 */
object DonationSupportConfig {
    const val UPI_ID = "ayush..badmosh@fam"
    const val PAYEE_NAME = "Ayush"
    const val DEFAULT_NOTE = "Support Cadence"
    const val PLAY_CONSOLE_GOAL_USD = 25
    const val PLAY_CONSOLE_GOAL_INR = 2100

    const val MIN_CUSTOM_AMOUNT_INR = 1
    const val MAX_CUSTOM_AMOUNT_INR = 100_000

    val PRESET_AMOUNTS_INR: List<Int> = listOf(49, 99, 199, 499)

    /**
     * Parses a user-entered custom INR amount string safely.
     * Returns null for empty, non-numeric, zero, negative, or out-of-range inputs.
     */
    fun parseCustomAmount(raw: String): Int? {
        val cleaned = raw.trim().replace(",", "").replace("₹", "").trim()
        if (cleaned.isEmpty()) return null
        val value = cleaned.toIntOrNull() ?: return null
        return value.takeIf { it in MIN_CUSTOM_AMOUNT_INR..MAX_CUSTOM_AMOUNT_INR }
    }

    private fun encode(value: String): String =
        URLEncoder.encode(value, StandardCharsets.UTF_8.name()).replace("+", "%20")

    /**
     * Builds a standards-compliant `upi://pay` URI compatible with GPay, PhonePe, Paytm,
     * FamPay, BHIM, and other Indian UPI apps.
     */
    fun buildUpiPaymentUri(
        amountInr: Int? = null,
        note: String = DEFAULT_NOTE
    ): String {
        val params = mutableListOf(
            "pa=${encode(UPI_ID)}",
            "pn=${encode(PAYEE_NAME)}",
            "cu=INR"
        )
        val cleanNote = note.trim().take(60)
        if (cleanNote.isNotEmpty()) {
            params.add("tn=${encode(cleanNote)}")
        }
        val validAmount = amountInr?.takeIf { it in MIN_CUSTOM_AMOUNT_INR..MAX_CUSTOM_AMOUNT_INR }
        if (validAmount != null) {
            params.add("am=$validAmount.00")
        }
        return "upi://pay?${params.joinToString("&")}"
    }
}
