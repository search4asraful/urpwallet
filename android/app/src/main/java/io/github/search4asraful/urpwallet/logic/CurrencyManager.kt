package io.github.search4asraful.urpwallet.logic

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlin.math.round

@Serializable
data class StoredExchangeRates(
    @SerialName("time_last_update_unix") val timeLastUpdateUnix: Long,
    val rates: Map<String, Double>,
    @SerialName("last_fetch_date") val lastFetchDate: String? = null
)

data class CurrencyInfo(
    val code: String,
    val symbol: String,
    val label: String
)

object CurrencyManager {
    const val DEFAULT_CURRENCY = "BDT"

    val SUPPORTED_CURRENCIES = listOf(
        CurrencyInfo("BDT", "৳", "BDT (৳)"),
        CurrencyInfo("USD", "$", "USD ($)"),
        CurrencyInfo("EUR", "€", "EUR (€)"),
        CurrencyInfo("GBP", "£", "GBP (£)"),
        CurrencyInfo("INR", "₹", "INR (₹)"),
        CurrencyInfo("CAD", "CA$", "CAD (CA$)"),
        CurrencyInfo("AUD", "A$", "AUD (AU$)"),
        CurrencyInfo("JPY", "¥", "JPY (¥)")
    )

    @Volatile
    private var dynamicRates: StoredExchangeRates? = null

    private val json = Json { ignoreUnknownKeys = true; prettyPrint = true }
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    fun getCurrencySymbol(currency: String): String = when (currency) {
        "USD" -> "$"
        "EUR" -> "€"
        "GBP" -> "£"
        "JPY" -> "¥"
        "BDT" -> "৳"
        "INR" -> "₹"
        "CAD" -> "CA$"
        "AUD" -> "A$"
        "CHF" -> "CHF "
        "CNY" -> "¥"
        else -> "$"
    }

    fun roundToTwoDecimals(amount: Double): Double {
        if (!amount.isFinite()) return 0.0
        val rounded = round(amount * 100.0) / 100.0
        return if (rounded == -0.0) 0.0 else rounded
    }

    fun formatDecimal(amount: Double): String {
        val rounded = roundToTwoDecimals(amount)
        return String.format(java.util.Locale.US, "%.2f", rounded)
    }

    fun capDecimalString(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val parsed = trimmed.toDoubleOrNull() ?: return trimmed
        return formatDecimal(parsed)
    }

    fun formatCurrency(amount: Double, currency: String, privacyMode: Boolean): String {
        if (privacyMode) return "******"

        val rounded = roundToTwoDecimals(amount)
        val isNegative = rounded < 0.0
        val absAmount = abs(rounded)
        val formattedNumber = when (currency) {
            "JPY", "KRW" -> String.format(java.util.Locale.US, "%.0f", absAmount)
            else -> String.format(java.util.Locale.US, "%.2f", absAmount)
        }

        val withCommas = addThousandsSeparators(formattedNumber)
        val symbol = when (currency) {
            "USD" -> "$"
            "EUR" -> "€"
            "GBP" -> "£"
            "JPY" -> "¥"
            "BDT" -> "৳"
            "INR" -> "₹"
            "CAD" -> "CA$"
            "AUD" -> "A$"
            "CHF" -> "CHF "
            "CNY" -> "¥"
            else -> ""
        }

        return if (symbol.isEmpty()) {
            if (isNegative) "-$withCommas $currency" else "$withCommas $currency"
        } else if (isNegative) {
            "-$symbol$withCommas"
        } else {
            "$symbol$withCommas"
        }
    }

    private fun addThousandsSeparators(numStr: String): String {
        val parts = numStr.split('.', limit = 2)
        val intPart = parts[0]
        val decPart = parts.getOrNull(1)
        val sb = StringBuilder(intPart.length + intPart.length / 3 + 4)
        for (i in intPart.indices) {
            sb.append(intPart[i])
            val remaining = intPart.length - 1 - i
            if (remaining > 0 && remaining % 3 == 0) {
                sb.append(',')
            }
        }
        if (decPart != null) {
            sb.append('.').append(decPart)
        }
        return sb.toString()
    }

    fun getDefaultExchangeRateToUsd(currency: String): Double = when (currency) {
        "USD" -> 1.0
        "EUR" -> 1.08
        "GBP" -> 1.30
        "CAD" -> 0.72
        "AUD" -> 0.66
        "JPY" -> 0.0066
        "BDT" -> 0.0083
        "INR" -> 0.012
        "CHF" -> 1.15
        "CNY" -> 0.14
        else -> 1.0
    }

    fun getExchangeRateToUsd(currency: String): Double {
        if (currency == "USD") return 1.0
        val stored = dynamicRates
        val ratePerUsd = stored?.rates?.get(currency)
        if (ratePerUsd != null && ratePerUsd > 0.0) {
            return 1.0 / ratePerUsd
        }
        return getDefaultExchangeRateToUsd(currency)
    }

    fun convertCurrency(amount: Double, fromCurrency: String, toCurrency: String): Double {
        if (fromCurrency == toCurrency) return amount
        val fromToUsd = getExchangeRateToUsd(fromCurrency)
        val toToUsd = getExchangeRateToUsd(toCurrency)
        if (toToUsd == 0.0) return amount
        val inUsd = amount * fromToUsd
        val converted = inUsd / toToUsd
        return round(converted * 100.0) / 100.0
    }

    fun loadCachedRates(cacheFile: File) {
        if (cacheFile.exists()) {
            runCatching {
                val content = cacheFile.readText()
                dynamicRates = json.decodeFromString<StoredExchangeRates>(content)
            }.onSuccess { return }
        }
        val defaultMap = listOf("USD", "EUR", "GBP", "CAD", "AUD", "JPY", "BDT", "INR", "CHF", "CNY")
            .associateWith { code ->
                val r = getDefaultExchangeRateToUsd(code)
                if (r > 0.0) 1.0 / r else 1.0
            }
        val initial = StoredExchangeRates(
            timeLastUpdateUnix = 0L,
            rates = defaultMap,
            lastFetchDate = null
        )
        dynamicRates = initial
        runCatching {
            cacheFile.parentFile?.mkdirs()
            cacheFile.writeText(json.encodeToString(initial))
        }
    }

    fun needsRatesUpdate(now: LocalDateTime = LocalDateTime.now()): Boolean {
        val stored = dynamicRates ?: return true
        val lastDateStr = stored.lastFetchDate ?: return true
        val lastDate = runCatching { LocalDate.parse(lastDateStr) }.getOrNull() ?: return true
        val today = now.toLocalDate()
        if (!lastDate.isBefore(today)) return false
        return now.toLocalTime() >= LocalTime.of(3, 0) || lastDate.isBefore(today.minusDays(1))
    }

    fun computeNextUpdateDelayMillis(now: LocalDateTime = LocalDateTime.now()): Long {
        if (needsRatesUpdate(now)) return 0L
        val targetDate = if (now.toLocalTime() < LocalTime.of(3, 0)) {
            now.toLocalDate()
        } else {
            now.toLocalDate().plusDays(1)
        }
        val targetTime = targetDate.atTime(3, 0)
        return Duration.between(now, targetTime).toMillis().coerceAtLeast(0L)
    }

    @Synchronized
    fun fetchAndUpdateExchangeRatesIfNeeded(
        cacheFile: File,
        now: LocalDateTime = LocalDateTime.now()
    ): Result<Boolean> {
        if (!needsRatesUpdate(now)) return Result.success(false)
        return fetchAndUpdateExchangeRates(cacheFile).map { true }
    }

    @Serializable
    private data class OpenErApiResponse(
        val result: String = "",
        @SerialName("time_last_update_unix") val timeLastUpdateUnix: Long? = null,
        val rates: Map<String, Double> = emptyMap()
    )

    @Serializable
    private data class ExchangeRateApiV4Response(
        @SerialName("time_last_updated") val timeLastUpdated: Long? = null,
        val rates: Map<String, Double> = emptyMap()
    )

    @Serializable
    private data class FawazCurrencyResponse(
        val usd: Map<String, Double> = emptyMap()
    )

    fun fetchAndUpdateExchangeRates(cacheFile: File): Result<Unit> {
        val errors = mutableListOf<String>()

        // 1. Primary: open.er-api.com
        runCatching {
            val req = Request.Builder().url("https://open.er-api.com/v6/latest/USD").build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                val body = json.decodeFromString<OpenErApiResponse>(resp.body!!.string())
                if (body.result != "success" || body.rates.isEmpty()) error("Invalid response")
                val ts = body.timeLastUpdateUnix ?: (System.currentTimeMillis() / 1000L)
                StoredExchangeRates(ts, body.rates)
            }
        }.onSuccess {
            applyAndPersist(it, cacheFile)
            return Result.success(Unit)
        }.onFailure { errors.add(it.message ?: "open.er-api.com failed") }

        // 2. Secondary: api.exchangerate-api.com
        runCatching {
            val req = Request.Builder().url("https://api.exchangerate-api.com/v4/latest/USD").build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("HTTP ${resp.code}")
                val body = json.decodeFromString<ExchangeRateApiV4Response>(resp.body!!.string())
                if (body.rates.isEmpty()) error("Empty rates")
                val ts = body.timeLastUpdated ?: (System.currentTimeMillis() / 1000L)
                StoredExchangeRates(ts, body.rates)
            }
        }.onSuccess {
            applyAndPersist(it, cacheFile)
            return Result.success(Unit)
        }.onFailure { errors.add(it.message ?: "exchangerate-api.com failed") }

        // 3. Tertiary: fawaz currency-api
        val urls = listOf(
            "https://latest.currency-api.pages.dev/v1/currencies/usd.json",
            "https://cdn.jsdelivr.net/npm/@fawazahmed0/currency-api@latest/v1/currencies/usd.json"
        )
        for (url in urls) {
            runCatching {
                val req = Request.Builder().url(url).build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code}")
                    val body = json.decodeFromString<FawazCurrencyResponse>(resp.body!!.string())
                    if (body.usd.isEmpty()) error("Empty rates")
                    val upperRates = body.usd.mapKeys { it.key.uppercase() }
                    StoredExchangeRates(System.currentTimeMillis() / 1000L, upperRates)
                }
            }.onSuccess {
                applyAndPersist(it, cacheFile)
                return Result.success(Unit)
            }.onFailure { errors.add(it.message ?: "$url failed") }
        }

        return Result.failure(IllegalStateException("All exchange rate providers failed: ${errors.joinToString("; ")}"))
    }

    private fun applyAndPersist(stored: StoredExchangeRates, cacheFile: File) {
        val updated = stored.copy(lastFetchDate = LocalDate.now().toString())
        dynamicRates = updated
        runCatching {
            cacheFile.parentFile?.mkdirs()
            cacheFile.writeText(json.encodeToString(updated))
        }
    }
}
