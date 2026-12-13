package io.github.search4asraful.urpwallet.ffi

import android.content.Context
import io.github.search4asraful.urpwallet.data.model.Account
import io.github.search4asraful.urpwallet.data.model.Category
import io.github.search4asraful.urpwallet.data.model.Debt
import io.github.search4asraful.urpwallet.data.model.Goal
import io.github.search4asraful.urpwallet.data.model.ShoppingItem
import io.github.search4asraful.urpwallet.data.model.Tag
import kotlinx.serialization.json.Json
import uniffi.app_core.UrpWalletCore
import uniffi.app_core.convertCurrency
import uniffi.app_core.coreVersion
import uniffi.app_core.formatCurrency
import uniffi.app_core.formatDateDisplay
import uniffi.app_core.getCurrencySymbol
import uniffi.app_core.setExchangeRatesJson

/**
 * Thin Kotlin bridge wrapping the UniFFI-generated [UrpWalletCore] Rust engine.
 * Provides a single shared SQLite database + business logic core across Android & Desktop.
 */
class AppCoreBridge private constructor(val core: UrpWalletCore) {

    val json: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    // --- Typed Read Helpers ---
    fun listAccounts(includeArchived: Boolean = true): List<Account> =
        json.decodeFromString(core.listAccountsJson(includeArchived))

    fun getAccount(id: String): Account =
        json.decodeFromString(core.getAccountJson(id))

    fun recalculateAccountBalance(id: String): Account =
        json.decodeFromString(core.recalculateAccountBalanceJson(id))

    fun listCategories(catType: String? = null): List<Category> =
        json.decodeFromString(core.listCategoriesJson(catType))

    fun listTags(includeArchived: Boolean = true): List<Tag> =
        json.decodeFromString(core.listTagsJson(includeArchived))

    fun listDebts(activeOnly: Boolean = false): List<Debt> =
        json.decodeFromString(core.listDebtsJson(activeOnly))

    fun recordDebtPayment(id: String, amount: Double, accountId: String?): Debt =
        json.decodeFromString(core.recordDebtPaymentJson(id, amount, accountId))

    fun listGoals(status: String? = null): List<Goal> =
        json.decodeFromString(core.listGoalsJson(status))

    fun listShoppingItems(): List<ShoppingItem> =
        json.decodeFromString(core.listShoppingItemsJson())

    fun listPayees(): List<String> =
        json.decodeFromString(core.listPayeesJson())

    // --- Settings & Master PIN ---
    fun getSetting(key: String): String? = core.getSetting(key)
    fun setSetting(key: String, value: String) = core.setSetting(key, value)
    fun isPinEnabled(): Boolean = core.isPinEnabled()
    fun setMasterPin(pin: String) = core.setMasterPin(pin)
    fun verifyMasterPin(pin: String): Boolean = core.verifyMasterPin(pin)
    fun disableMasterPin(currentPin: String) = core.disableMasterPin(currentPin)

    // --- Backup & Export ---
    fun exportFullBackupJson(): String = core.exportFullBackupJson()
    fun importFullBackupJson(backupJson: String) = core.importFullBackupJson(backupJson)
    fun exportTransactionsCsv(): String = core.exportTransactionsCsv()
    fun getDashboardMetricsJson(baseCurrency: String): String =
        core.getDashboardMetricsJson(baseCurrency)

    fun getReportsMetricsJson(
        year: Int,
        month: Int,
        accountId: String?,
        baseCurrency: String
    ): String = core.getReportsMetricsJson(year, month.toUInt(), accountId, baseCurrency)

    companion object {
        @Volatile
        private var instance: AppCoreBridge? = null

        fun getOrCreate(context: Context, dbName: String = "wallet.db"): AppCoreBridge {
            return instance ?: synchronized(this) {
                instance ?: run {
                    val dbFile = context.getDatabasePath(dbName)
                    dbFile.parentFile?.mkdirs()
                    AppCoreBridge(UrpWalletCore.open(dbFile.absolutePath)).also { instance = it }
                }
            }
        }

        fun openInMemory(): AppCoreBridge = AppCoreBridge(UrpWalletCore.openInMemory())

        fun version(): String = coreVersion()

        fun formatAmount(amount: Double, currency: String, privacyMode: Boolean = false): String =
            formatCurrency(amount, currency, privacyMode)

        fun convert(amount: Double, fromCurrency: String, toCurrency: String): Double =
            convertCurrency(amount, fromCurrency, toCurrency)

        fun currencySymbol(currency: String): String = getCurrencySymbol(currency)

        fun formatDate(isoDate: String, format: String): String =
            formatDateDisplay(isoDate, format)

        fun updateExchangeRates(updateTimeUnix: ULong, ratesJson: String) {
            setExchangeRatesJson(updateTimeUnix, ratesJson)
        }
    }
}
