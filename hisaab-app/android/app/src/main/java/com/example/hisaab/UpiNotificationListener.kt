package com.example.hisaab

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import java.util.regex.Pattern

/**
 * Listens for notifications from known UPI apps, extracts payment details,
 * and forwards them to the backend (see ApiClient.kt) for storage + AI categorization.
 *
 * This only reads notification title/text — it never has access to PINs,
 * passwords, OTPs, or full account numbers.
 *
 * The user must manually enable this once: Settings > Notifications >
 * Special app access > Notification access > Hisaab. MainActivity has a
 * button that deep-links there (see openNotificationAccessSettings()).
 */
class UpiNotificationListener : NotificationListenerService() {

    private val upiPackages = setOf(
        "com.google.android.apps.nbu.paisa.user", // Google Pay
        "com.phonepe.app",                         // PhonePe
        "net.one97.paytm",                         // Paytm
        "in.org.npci.upiapp",                      // BHIM
        "com.dreamplug.androidapp"                 // CRED
    )

    private val amountPattern = Pattern.compile(
        "(?:₹|rs\\.?|inr)\\s?([0-9,]+(?:\\.[0-9]{1,2})?)",
        Pattern.CASE_INSENSITIVE
    )

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val packageName = sbn.packageName
        if (packageName !in upiPackages) return

        val extras = sbn.notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString() ?: ""
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString() ?: ""
        val fullText = "$title $text".trim()
        if (fullText.isBlank()) return

        val looksLikePayment = Regex(
            "paid|debited|sent|payment|received|credited",
            RegexOption.IGNORE_CASE
        ).containsMatchIn(fullText)
        if (!looksLikePayment) return

        val isCredit = Regex("received|credited", RegexOption.IGNORE_CASE).containsMatchIn(fullText)
        if (isCredit) return // only track outgoing spends

        val amount = extractAmount(fullText) ?: return
        val merchant = extractMerchant(fullText)

        ApiClient.postRawTransaction(
            amount = amount,
            merchant = merchant,
            rawText = fullText,
            sourceApp = packageName
        )
    }

    private fun extractAmount(text: String): Double? {
        val matcher = amountPattern.matcher(text)
        if (matcher.find()) {
            return matcher.group(1)?.replace(",", "")?.toDoubleOrNull()
        }
        return null
    }

    private fun extractMerchant(text: String): String {
        val toMatch = Regex("to\\s+([A-Za-z0-9 &._-]{2,40})", RegexOption.IGNORE_CASE).find(text)
        return toMatch?.groupValues?.get(1)?.trim()?.take(40) ?: "Unknown merchant"
    }
}
