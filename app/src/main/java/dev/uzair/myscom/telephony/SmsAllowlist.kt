package dev.uzair.myscom.telephony

object SmsAllowlist {

    private val senders = setOf("1234", "SCOM", "SCO")

    fun isAllowed(address: String?): Boolean {
        val clean = address
            ?.trim()
            ?.replace(" ", "")
            ?.replace("-", "")
            ?: return false
        return senders.any { clean.equals(it, ignoreCase = true) }
    }
}
