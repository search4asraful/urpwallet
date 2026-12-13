package io.github.search4asraful.urpwallet

import android.app.Application
import android.content.Context
import io.github.search4asraful.urpwallet.data.db.WalletDbHelper
import io.github.search4asraful.urpwallet.data.repository.AccountRepository
import io.github.search4asraful.urpwallet.data.repository.BillRepository
import io.github.search4asraful.urpwallet.data.repository.BudgetRepository
import io.github.search4asraful.urpwallet.data.repository.CategoryRepository
import io.github.search4asraful.urpwallet.data.repository.DebtRepository
import io.github.search4asraful.urpwallet.data.repository.ExportImportRepository
import io.github.search4asraful.urpwallet.data.repository.GoalRepository
import io.github.search4asraful.urpwallet.data.repository.SettingsRepository
import io.github.search4asraful.urpwallet.data.repository.ShoppingRepository
import io.github.search4asraful.urpwallet.data.repository.TagRepository
import io.github.search4asraful.urpwallet.data.repository.TransactionRepository
import io.github.search4asraful.urpwallet.ffi.AppCoreBridge
import io.github.search4asraful.urpwallet.logic.CurrencyManager
import io.github.search4asraful.urpwallet.sync.DailyTransactionReminderWorker
import io.github.search4asraful.urpwallet.sync.ExchangeRateWorker
import io.github.search4asraful.urpwallet.sync.GDriveSyncManager
import io.github.search4asraful.urpwallet.sync.RecurringBillsWorker
import java.io.File

class AppContainer(context: Context) {
    val coreBridge: AppCoreBridge by lazy { AppCoreBridge.getOrCreate(context) }
    val dbHelper = WalletDbHelper(context)
    val accountRepository = AccountRepository(dbHelper)
    val categoryRepository = CategoryRepository(dbHelper)
    val transactionRepository = TransactionRepository(dbHelper)
    val budgetRepository = BudgetRepository(dbHelper)
    val billRepository = BillRepository(dbHelper, transactionRepository)
    val debtRepository = DebtRepository(dbHelper, transactionRepository)
    val tagRepository = TagRepository(dbHelper)
    val goalRepository = GoalRepository(dbHelper)
    val shoppingRepository = ShoppingRepository(dbHelper)
    val settingsRepository = SettingsRepository(dbHelper)
    val exportImportRepository = ExportImportRepository(
        dbHelper, accountRepository, categoryRepository, transactionRepository,
        budgetRepository, billRepository, debtRepository, settingsRepository,
        tagRepository, goalRepository, shoppingRepository
    )
    val gdriveSyncManager = GDriveSyncManager(settingsRepository, exportImportRepository)
    val exchangeRatesFile = File(context.filesDir, "exchange_rates.json")
}

class UrpWalletApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        CurrencyManager.loadCachedRates(container.exchangeRatesFile)
        RecurringBillsWorker.schedule(this)
        ExchangeRateWorker.scheduleNext(this)
        DailyTransactionReminderWorker.scheduleNext(this)
    }
}
