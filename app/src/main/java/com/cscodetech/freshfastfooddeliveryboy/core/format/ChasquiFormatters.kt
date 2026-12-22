package com.cscodetech.freshfastfooddeliveryboy.core.format

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

/**
 * Colombian Spanish (es-CO) currency and date formatters for CHASQUI Domiciliarios (M02-A09..A11).
 */
object ChasquiFormatters {

    private val localeCo: Locale = Locale.forLanguageTag("es-CO")

    fun formatCop(amount: Double, currencySymbol: String = "$"): String {
        val symbol = currencySymbol.trim().ifEmpty { "$" }
        val negative = amount < 0.0
        val absVal = kotlin.math.abs(amount)
        val nf = NumberFormat.getNumberInstance(localeCo).apply {
            isGroupingUsed = true
            minimumFractionDigits = 0
            maximumFractionDigits = if (absVal % 1.0 == 0.0) 0 else 2
        }
        val prefix = if (negative) "-$symbol" else symbol
        return "$prefix${nf.format(absVal)}"
    }

    fun formatDisplayDate(raw: String?): String {
        val value = raw?.trim().orEmpty()
        if (value.isEmpty()) return ""

        val utcPatterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'"
        )
        for (pattern in utcPatterns) {
            val parsed = runCatching {
                SimpleDateFormat(pattern, Locale.US).apply {
                    isLenient = false
                    timeZone = TimeZone.getTimeZone("UTC")
                }.parse(value)
            }.getOrNull()
            if (parsed != null) {
                return SimpleDateFormat("d MMM yyyy, h:mm a", localeCo).apply {
                    timeZone = TimeZone.getTimeZone("America/Bogota")
                }.format(parsed)
            }
        }

        val localDateTimePatterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss",
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd HH:mm"
        )
        for (pattern in localDateTimePatterns) {
            val parsed = runCatching {
                SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }.parse(value)
            }.getOrNull()
            if (parsed != null) {
                return SimpleDateFormat("d MMM yyyy, h:mm a", localeCo).format(parsed)
            }
        }

        val dateOnlyPatterns = listOf("yyyy-MM-dd", "dd-MM-yyyy")
        for (pattern in dateOnlyPatterns) {
            val parsed = runCatching {
                SimpleDateFormat(pattern, Locale.US).apply { isLenient = false }.parse(value)
            }.getOrNull()
            if (parsed != null) {
                return SimpleDateFormat("d MMM yyyy", localeCo).format(parsed)
            }
        }

        return value
    }
}
