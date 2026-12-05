package com.example.data.remote

import java.text.NumberFormat
import java.util.Locale
import java.util.UUID

object BankPaymentConfig {
    const val BANK_NAME = "Moniepoint MFB"
    const val ACCOUNT_NAME = "Debels ICT Solutions"
    const val ACCOUNT_NUMBER = "8224910078"
    const val CURRENCY = "NGN"

    const val CHANNEL_BANK_TRANSFER = "BANK_TRANSFER"
    const val CHANNEL_DIRECT_DEPOSIT = "DIRECT_BANK_DEPOSIT"

    fun generateTransferReference(): String =
        "DTA-TRF-${UUID.randomUUID().toString().replace("-", "").take(10).uppercase(Locale.US)}"

    fun formatNgn(amount: Long): String {
        val formatter = NumberFormat.getNumberInstance(Locale("en", "NG"))
        return "₦${formatter.format(amount)}"
    }
}
