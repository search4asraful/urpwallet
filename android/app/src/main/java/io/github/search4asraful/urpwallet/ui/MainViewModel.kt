package io.github.search4asraful.urpwallet.ui

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.search4asraful.urpwallet.UrpWalletApp
import io.github.search4asraful.urpwallet.data.model.Account
import io.github.search4asraful.urpwallet.data.model.BillWithDetails
import io.github.search4asraful.urpwallet.data.model.BudgetWithProgress
import io.github.search4asraful.urpwallet.data.model.Category
import io.github.search4asraful.urpwallet.data.model.CreateAccountInput
import io.github.search4asraful.urpwallet.data.model.CreateBillInput
import io.github.search4asraful.urpwallet.data.model.CreateBudgetInput
import io.github.search4asraful.urpwallet.data.model.CreateCategoryInput
import io.github.search4asraful.urpwallet.data.model.CreateDebtInput
import io.github.search4asraful.urpwallet.data.model.CreateGoalInput
import io.github.search4asraful.urpwallet.data.model.CreateShoppingItemInput
import io.github.search4asraful.urpwallet.data.model.CreateTagInput
import io.github.search4asraful.urpwallet.data.model.CreateTransactionInput
import io.github.search4asraful.urpwallet.data.model.Debt
import io.github.search4asraful.urpwallet.data.model.Goal
import io.github.search4asraful.urpwallet.data.model.ShoppingItem
import io.github.search4asraful.urpwallet.data.model.Tag
import io.github.search4asraful.urpwallet.data.model.TransactionFilter
import io.github.search4asraful.urpwallet.data.model.TransactionWithDetails
import io.github.search4asraful.urpwallet.data.model.UpdateAccountInput
import io.github.search4asraful.urpwallet.data.model.UpdateBillInput
import io.github.search4asraful.urpwallet.data.model.UpdateBudgetInput
import io.github.search4asraful.urpwallet.data.model.UpdateCategoryInput
import io.github.search4asraful.urpwallet.data.model.UpdateDebtInput
import io.github.search4asraful.urpwallet.data.model.UpdateGoalInput
import io.github.search4asraful.urpwallet.data.model.UpdateShoppingItemInput
import io.github.search4asraful.urpwallet.data.model.UpdateTagInput
import io.github.search4asraful.urpwallet.data.model.UpdateTransactionInput
import io.github.search4asraful.urpwallet.logic.CashFlowSummary
import io.github.search4asraful.urpwallet.logic.CategorySpendingItem
import io.github.search4asraful.urpwallet.logic.CurrencyManager
import io.github.search4asraful.urpwallet.logic.MetricsCalculator
import io.github.search4asraful.urpwallet.logic.MonthlyTrend
import io.github.search4asraful.urpwallet.logic.SafeToSpendCalculator
import io.github.search4asraful.urpwallet.logic.SafeToSpendResult
import io.github.search4asraful.urpwallet.logic.WeeklyFlow
import io.github.search4asraful.urpwallet.sync.BackupFileInfo
import io.github.search4asraful.urpwallet.sync.GDriveSettings
import io.github.search4asraful.urpwallet.sync.UpdateCheckResult
import io.github.search4asraful.urpwallet.sync.UpdateChecker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset

data class ToastState(val message: String, val isError: Boolean = false)

data class WalletUiState(
    val themeMode: Int = 1, // 0: Light, 1: Dark Obsidian, 2: Midnight OLED, 3: Emerald Forest
    val baseCurrency: String = "BDT",
    val dateFormat: String = "YYYY-MM-DD",
    val privacyMode: Boolean = false,
    val pinEnabled: Boolean = false,
    val isLocked: Boolean = false,
    val pinError: String? = null,
    val failedPinAttempts: Int = 0,
    val pinLockoutRemainingSec: Int = 0,
    val screenSecurityEnabled: Boolean = false,
    val autoLockOnBackground: Boolean = true,
    val autoLockDelay: String = "instant", // "instant", "1m", "3m", "5m"
    val accounts: List<Account> = emptyList(),
    val categories: List<Category> = emptyList(),
    val categoryCounts: List<Pair<Category, Long>> = emptyList(),
    val transactions: List<TransactionWithDetails> = emptyList(),
    val filteredTransactions: List<TransactionWithDetails> = emptyList(),
    val txFilter: TransactionFilter = TransactionFilter(),
    val budgets: List<BudgetWithProgress> = emptyList(),
    val bills: List<BillWithDetails> = emptyList(),
    val debts: List<Debt> = emptyList(),
    val tags: List<Tag> = emptyList(),
    val tagCounts: List<Pair<Tag, Long>> = emptyList(),
    val goals: List<Goal> = emptyList(),
    val shoppingItems: List<ShoppingItem> = emptyList(),
    val netWorth: Double = 0.0,
    val totalAssets: Double = 0.0,
    val totalLiabilities: Double = 0.0,
    val cashFlow: CashFlowSummary = CashFlowSummary(0.0, 0.0, 0.0, 0.0),
    val safeToSpend: SafeToSpendResult = SafeToSpendCalculator.calculateSafeToSpend(emptyList(), LocalDate.now()),
    val categoryBreakdown: List<CategorySpendingItem> = emptyList(),
    val weeklyFlow: List<WeeklyFlow> = emptyList(),
    val monthlyTrends: List<MonthlyTrend> = emptyList(),
    val reportMonth: YearMonth = YearMonth.now(ZoneOffset.UTC),
    val gdriveSettings: GDriveSettings = GDriveSettings(),
    val gdriveBackups: List<BackupFileInfo> = emptyList(),
    val isSyncing: Boolean = false,
    val isCheckingUpdate: Boolean = false,
    val updateResult: UpdateCheckResult? = null,
    val toast: ToastState? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val container = (application as UrpWalletApp).container
    private val initialPinEnabled = runCatching { container.settingsRepository.isPinEnabled() }.getOrDefault(false)
    private val initialScreenSecurity = runCatching { container.settingsRepository.getSetting("screen_security") == "true" }.getOrDefault(false)
    private val _uiState = MutableStateFlow(
        WalletUiState(
            pinEnabled = initialPinEnabled,
            isLocked = initialPinEnabled,
            screenSecurityEnabled = initialScreenSecurity
        )
    )
    val uiState: StateFlow<WalletUiState> = _uiState.asStateFlow()
    private var lastBackgroundedAtMs: Long = 0L

    init {
        refreshAll(checkLock = true)
        refreshExchangeRatesIfNeeded()
        processDueAutoBills()
        checkReleaseSilently()
    }

    private fun currentAppVersion(): String {
        val app = getApplication<UrpWalletApp>()
        return runCatching {
            app.packageManager.getPackageInfo(app.packageName, 0).versionName
        }.getOrNull() ?: "0.2.0"
    }

    private fun checkReleaseSilently() {
        viewModelScope.launch(Dispatchers.IO) {
            val app = getApplication<UrpWalletApp>()
            UpdateChecker.checkLatestRelease(currentAppVersion()).onSuccess { res ->
                if (res.isUpdateAvailable) {
                    io.github.search4asraful.urpwallet.sync.UrpNotificationHelper.notifyNewRelease(
                        app,
                        res.latestVersion,
                        res.downloadUrl
                    )
                }
            }
        }
    }

    fun dismissToast() {
        _uiState.update { it.copy(toast = null) }
    }

    fun showToast(message: String, isError: Boolean = false) {
        _uiState.update { it.copy(toast = ToastState(message, isError)) }
    }

    private fun refreshExchangeRatesIfNeeded() {
        if (CurrencyManager.needsRatesUpdate()) {
            viewModelScope.launch(Dispatchers.IO) {
                val res = CurrencyManager.fetchAndUpdateExchangeRatesIfNeeded(container.exchangeRatesFile)
                if (res.getOrDefault(false)) {
                    io.github.search4asraful.urpwallet.sync.ExchangeRateWorker.scheduleNext(
                        getApplication(),
                        replace = true
                    )
                    withContext(Dispatchers.Main) { refreshAll() }
                }
            }
        }
    }

    private fun processDueAutoBills() {
        viewModelScope.launch(Dispatchers.IO) {
            val recorded = container.billRepository.processDueAutoBillsDetailed()
            if (recorded.isNotEmpty()) {
                io.github.search4asraful.urpwallet.sync.UrpNotificationHelper.notifyAutoRecordedBills(
                    getApplication(),
                    recorded
                )
                withContext(Dispatchers.Main) { refreshAll() }
            }
        }
    }

    fun refreshAll(checkLock: Boolean = false) {
        viewModelScope.launch(Dispatchers.IO) {
            val settingsMap = container.settingsRepository.getAllSettings().toMap()
            val baseCurr = settingsMap["base_currency"] ?: "BDT"
            val themeStr = settingsMap["theme"] ?: "dark"
            val themeMode = when (themeStr) {
                "light" -> 0
                "oled" -> 2
                "emerald" -> 3
                else -> 1
            }
            val dateFormat = settingsMap["date_format"] ?: "YYYY-MM-DD"
            val privacyMode = settingsMap["privacy_mode"] == "true"
            val pinEnabled = settingsMap["pin_enabled"]?.let {
                it.equals("true", ignoreCase = true) || it == "1"
            } ?: false
            val screenSecurity = settingsMap["screen_security"] == "true"
            val autoLockBg = (settingsMap["auto_lock_on_background"] ?: "true") == "true"
            val autoLockDelay = settingsMap["auto_lock_delay"] ?: "instant"

            val accounts = container.accountRepository.listAccounts(includeArchived = true)
            val categories = container.categoryRepository.listCategories(null)
            val categoryCounts = container.categoryRepository.listCategoriesWithCounts()
            val allTransactions = container.transactionRepository.listTransactions(TransactionFilter(limit = 5000))
            val currentFilter = _uiState.value.txFilter
            val filtered = if (currentFilter == TransactionFilter()) {
                allTransactions
            } else {
                container.transactionRepository.listTransactions(currentFilter)
            }
            val budgets = container.budgetRepository.listBudgetsWithProgress(baseCurr)
            val bills = container.billRepository.listBills(activeOnly = false)
            val debts = container.debtRepository.listDebts(activeOnly = false)
            val tags = container.tagRepository.listTags(null)
            val tagCounts = container.tagRepository.listTagsWithCounts()
            val goals = container.goalRepository.listGoals(null)
            val shoppingItems = container.shoppingRepository.listItems()

            val activeAccounts = accounts.filter { !it.isArchived }
            val netWorth = MetricsCalculator.calculateNetWorth(accounts, baseCurr)
            val totalAssets = activeAccounts.filter { it.balance >= 0 }
                .sumOf { CurrencyManager.convertCurrency(it.balance, it.currency, baseCurr) }
            val totalLiabilities = activeAccounts.filter { it.balance < 0 }
                .sumOf { CurrencyManager.convertCurrency(-it.balance, it.currency, baseCurr) }

            val today = LocalDate.now(ZoneOffset.UTC)
            val currentMonthPrefix = YearMonth.from(today).toString()
            val cashFlow = MetricsCalculator.calculateCashFlow(allTransactions, currentMonthPrefix, baseCurr)
            val safeToSpend = SafeToSpendCalculator.calculateSafeToSpend(budgets, today, baseCurr)

            val reportYm = _uiState.value.reportMonth
            val reportPrefix = reportYm.toString()
            val breakdown = MetricsCalculator.calculateCategoryBreakdown(allTransactions, reportPrefix, baseCurr)
            val weekly = MetricsCalculator.calculateWeeklyFlow(allTransactions, reportYm.year, reportYm.monthValue, baseCurr)
            val trends = MetricsCalculator.calculateMonthlyTrends(allTransactions, reportYm.year, reportYm.monthValue, 6, baseCurr)
            val gdrive = container.gdriveSyncManager.loadSettings()

            _uiState.update { state ->
                state.copy(
                    themeMode = themeMode,
                    baseCurrency = baseCurr,
                    dateFormat = dateFormat,
                    privacyMode = privacyMode,
                    pinEnabled = pinEnabled,
                    screenSecurityEnabled = screenSecurity,
                    autoLockOnBackground = autoLockBg,
                    autoLockDelay = autoLockDelay,
                    isLocked = if (checkLock) pinEnabled else state.isLocked,
                    accounts = accounts,
                    categories = categories,
                    categoryCounts = categoryCounts,
                    transactions = allTransactions,
                    filteredTransactions = filtered,
                    budgets = budgets,
                    bills = bills,
                    debts = debts,
                    tags = tags,
                    tagCounts = tagCounts,
                    goals = goals,
                    shoppingItems = shoppingItems,
                    netWorth = netWorth,
                    totalAssets = totalAssets,
                    totalLiabilities = totalLiabilities,
                    cashFlow = cashFlow,
                    safeToSpend = safeToSpend,
                    categoryBreakdown = breakdown,
                    weeklyFlow = weekly,
                    monthlyTrends = trends,
                    gdriveSettings = gdrive
                )
            }
        }
    }

    fun togglePrivacyMode() {
        val next = !_uiState.value.privacyMode
        viewModelScope.launch(Dispatchers.IO) {
            container.settingsRepository.setSetting("privacy_mode", next.toString())
            _uiState.update { it.copy(privacyMode = next) }
        }
    }

    fun lockApp() {
        if (_uiState.value.pinEnabled) {
            _uiState.update { it.copy(isLocked = true, pinError = null) }
        }
    }

    fun onAppBackgrounded() {
        val st = _uiState.value
        if (st.pinEnabled && st.autoLockOnBackground) {
            if (st.autoLockDelay == "instant") {
                _uiState.update { it.copy(isLocked = true, pinError = null) }
            } else {
                lastBackgroundedAtMs = android.os.SystemClock.elapsedRealtime()
            }
        }
    }

    fun onAppForegrounded() {
        val st = _uiState.value
        val bgAt = lastBackgroundedAtMs
        lastBackgroundedAtMs = 0L
        if (st.pinEnabled && st.autoLockOnBackground && !st.isLocked && bgAt > 0L) {
            val thresholdMs = when (st.autoLockDelay) {
                "1m" -> 60_000L
                "3m" -> 180_000L
                "5m" -> 300_000L
                else -> 0L
            }
            if (android.os.SystemClock.elapsedRealtime() - bgAt >= thresholdMs) {
                _uiState.update { it.copy(isLocked = true, pinError = null) }
            }
        }
    }

    fun setAutoLockDelay(delay: String) {
        viewModelScope.launch(Dispatchers.IO) {
            container.settingsRepository.setSetting("auto_lock_delay", delay)
            _uiState.update { it.copy(autoLockDelay = delay) }
        }
    }

    fun setScreenSecurity(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            container.settingsRepository.setSetting("screen_security", enabled.toString())
            _uiState.update { it.copy(screenSecurityEnabled = enabled) }
            showToast(if (enabled) "Screenshot & recents protection enabled" else "Screen protection disabled")
        }
    }

    fun setAutoLockOnBackground(enabled: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            container.settingsRepository.setSetting("auto_lock_on_background", enabled.toString())
            _uiState.update { it.copy(autoLockOnBackground = enabled) }
        }
    }

    fun unlockWithPin(pin: String) {
        if (_uiState.value.pinLockoutRemainingSec > 0) return
        viewModelScope.launch(Dispatchers.IO) {
            val ok = runCatching { container.settingsRepository.verifyMasterPin(pin) }.getOrDefault(false)
            if (ok) {
                _uiState.update {
                    it.copy(isLocked = false, pinError = null, failedPinAttempts = 0, pinLockoutRemainingSec = 0)
                }
            } else {
                val nextFails = _uiState.value.failedPinAttempts + 1
                if (nextFails >= 5) {
                    _uiState.update {
                        it.copy(
                            failedPinAttempts = nextFails,
                            pinLockoutRemainingSec = 30,
                            pinError = "Too many failed attempts. Wait 30s."
                        )
                    }
                    for (sec in 29 downTo 0) {
                        kotlinx.coroutines.delay(1000L)
                        _uiState.update { cur ->
                            if (!cur.isLocked) cur
                            else cur.copy(
                                pinLockoutRemainingSec = sec,
                                pinError = if (sec > 0) "Too many failed attempts. Wait ${sec}s." else null,
                                failedPinAttempts = if (sec == 0) 0 else cur.failedPinAttempts
                            )
                        }
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            failedPinAttempts = nextFails,
                            pinError = "Incorrect PIN (${5 - nextFails} attempts left)"
                        )
                    }
                }
            }
        }
    }

    fun unlockWithBiometric() {
        _uiState.update { it.copy(isLocked = false, pinError = null, failedPinAttempts = 0, pinLockoutRemainingSec = 0) }
    }

    fun setThemeMode(mode: Int) {
        val str = when (mode) {
            0 -> "light"
            2 -> "oled"
            3 -> "emerald"
            else -> "dark"
        }
        viewModelScope.launch(Dispatchers.IO) {
            container.settingsRepository.setSetting("theme", str)
            _uiState.update { it.copy(themeMode = mode) }
        }
    }

    fun setBaseCurrency(code: String) {
        viewModelScope.launch(Dispatchers.IO) {
            container.settingsRepository.setSetting("base_currency", code)
            refreshAll()
            showToast("Base currency updated to $code")
        }
    }

    fun setDateFormat(format: String) {
        viewModelScope.launch(Dispatchers.IO) {
            container.settingsRepository.setSetting("date_format", format)
            _uiState.update { it.copy(dateFormat = format) }
            showToast("Date format updated")
        }
    }

    fun setMasterPin(pin: String) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { container.settingsRepository.setMasterPin(pin) }
                .onSuccess {
                    refreshAll()
                    showToast("Master PIN enabled")
                }
                .onFailure { showToast(it.message ?: "Failed to set PIN", isError = true) }
        }
    }

    fun disableMasterPin(currentPin: String) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { container.settingsRepository.disableMasterPin(currentPin) }
                .onSuccess {
                    refreshAll()
                    showToast("Master PIN disabled")
                }
                .onFailure { showToast(it.message ?: "Invalid PIN", isError = true) }
        }
    }

    fun updateTxFilter(filter: TransactionFilter) {
        _uiState.update { it.copy(txFilter = filter) }
        viewModelScope.launch(Dispatchers.IO) {
            val filtered = if (filter == TransactionFilter()) {
                _uiState.value.transactions
            } else {
                container.transactionRepository.listTransactions(filter)
            }
            _uiState.update { it.copy(filteredTransactions = filtered) }
        }
    }

    fun setReportMonth(ym: YearMonth) {
        _uiState.update { it.copy(reportMonth = ym) }
        viewModelScope.launch(Dispatchers.IO) {
            val st = _uiState.value
            val prefix = ym.toString()
            val breakdown = MetricsCalculator.calculateCategoryBreakdown(st.transactions, prefix, st.baseCurrency)
            val weekly = MetricsCalculator.calculateWeeklyFlow(st.transactions, ym.year, ym.monthValue, st.baseCurrency)
            val trends = MetricsCalculator.calculateMonthlyTrends(st.transactions, ym.year, ym.monthValue, 6, st.baseCurrency)
            _uiState.update {
                it.copy(
                    categoryBreakdown = breakdown,
                    weeklyFlow = weekly,
                    monthlyTrends = trends
                )
            }
        }
    }

    // Account CRUD
    fun createAccount(input: CreateAccountInput) = runDbOp("Account created") {
        container.accountRepository.createAccount(input)
    }

    fun updateAccount(id: String, input: UpdateAccountInput) = runDbOp("Account updated") {
        container.accountRepository.updateAccount(id, input)
    }

    fun deleteAccount(id: String) = runDbOp("Account deleted") {
        container.accountRepository.deleteAccount(id)
    }

    fun recalculateAccountBalance(id: String, initialBalance: Double? = null) = runDbOp("Balance recalculated") {
        container.accountRepository.recalculateBalance(id, initialBalance)
    }

    // Category CRUD
    fun createCategory(input: CreateCategoryInput) = runDbOp("Category added") {
        container.categoryRepository.createCategory(input)
    }

    fun updateCategory(id: String, input: UpdateCategoryInput) = runDbOp("Category updated") {
        container.categoryRepository.updateCategory(id, input)
    }

    fun deleteCategory(id: String) = runDbOp("Category deleted") {
        container.categoryRepository.deleteCategory(id)
    }

    // Transaction CRUD
    fun createTransaction(input: CreateTransactionInput) = runDbOp("Transaction saved") {
        container.transactionRepository.createTransaction(input)
    }

    fun updateTransaction(id: String, input: UpdateTransactionInput) = runDbOp("Transaction updated") {
        container.transactionRepository.updateTransaction(id, input)
    }

    fun deleteTransaction(id: String) = runDbOp("Transaction deleted") {
        container.transactionRepository.deleteTransaction(id)
    }

    fun deleteTransactionsBulk(ids: List<String>) = runDbOp("Deleted ${ids.size} transactions") {
        container.transactionRepository.deleteTransactionsBulk(ids)
    }

    // Budget CRUD
    fun createBudget(input: CreateBudgetInput) = runDbOp("Budget created") {
        container.budgetRepository.createBudget(input)
    }

    fun updateBudget(id: String, input: UpdateBudgetInput) = runDbOp("Budget updated") {
        container.budgetRepository.updateBudget(id, input)
    }

    fun deleteBudget(id: String) = runDbOp("Budget deleted") {
        container.budgetRepository.deleteBudget(id)
    }

    // Bill CRUD
    fun createBill(input: CreateBillInput) = runDbOp("Bill created") {
        container.billRepository.createBill(input)
    }

    fun updateBill(id: String, input: UpdateBillInput) = runDbOp("Bill updated") {
        container.billRepository.updateBill(id, input)
    }

    fun deleteBill(id: String) = runDbOp("Bill deleted") {
        container.billRepository.deleteBill(id)
    }

    fun payBillNow(id: String) = runDbOp("Bill payment recorded") {
        container.billRepository.executeBillPayment(id)
    }

    fun settleBillOverdue(id: String) = runDbOp("Overdue bills settled") {
        container.billRepository.settleAllDueOccurrences(id)
    }

    // Debt CRUD
    fun createDebt(input: CreateDebtInput) = runDbOp("Debt recorded") {
        container.debtRepository.createDebt(input)
    }

    fun updateDebt(id: String, input: UpdateDebtInput) = runDbOp("Debt updated") {
        container.debtRepository.updateDebt(id, input)
    }

    fun deleteDebt(id: String) = runDbOp("Debt deleted") {
        container.debtRepository.deleteDebt(id)
    }

    fun recordDebtPayment(id: String, amount: Double, accountId: String?) = runDbOp("Repayment recorded") {
        container.debtRepository.recordDebtPayment(id, amount, accountId)
    }

    fun createTag(input: CreateTagInput) = runDbOp("Tag created") {
        container.tagRepository.createTag(input)
    }
    fun updateTag(id: String, input: UpdateTagInput) = runDbOp("Tag updated") {
        container.tagRepository.updateTag(id, input)
    }
    fun deleteTag(id: String) = runDbOp("Tag deleted") {
        container.tagRepository.deleteTag(id)
    }

    fun createGoal(input: CreateGoalInput) = runDbOp("Goal created") {
        container.goalRepository.createGoal(input)
    }
    fun updateGoal(id: String, input: UpdateGoalInput) = runDbOp("Goal updated") {
        container.goalRepository.updateGoal(id, input)
    }
    fun addGoalContribution(id: String, amount: Double) = runDbOp("Funds added to goal") {
        container.goalRepository.addContribution(id, amount)
    }
    fun deleteGoal(id: String) = runDbOp("Goal deleted") {
        container.goalRepository.deleteGoal(id)
    }

    fun createShoppingItem(input: CreateShoppingItemInput) = runDbOp("Item added") {
        container.shoppingRepository.createItem(input)
    }
    fun updateShoppingItem(id: String, input: UpdateShoppingItemInput) = runDbOp("Item updated") {
        container.shoppingRepository.updateItem(id, input)
    }
    fun toggleShoppingItem(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { container.shoppingRepository.toggleChecked(id) }
                .onSuccess { refreshAll() }
                .onFailure { e -> showToast(e.message ?: "Operation failed", isError = true) }
        }
    }
    fun deleteShoppingItem(id: String) = runDbOp("Item removed") {
        container.shoppingRepository.deleteItem(id)
    }
    fun clearCheckedShoppingItems() = runDbOp("Cleared completed items") {
        container.shoppingRepository.clearChecked()
    }

    // Seed / Export / Import
    fun resetAndSeedDemoData() = runDbOp("Demo data loaded") {
        container.dbHelper.resetAndSeedDemoData(container.dbHelper.writableDatabase)
    }

    fun exportJsonToUri(context: Context, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val jsonStr = container.exportImportRepository.exportFullBackupJson()
                context.contentResolver.openOutputStream(uri)?.use { it.write(jsonStr.toByteArray(Charsets.UTF_8)) }
                    ?: error("Could not open output stream")
            }.onSuccess { showToast("JSON backup exported") }
                .onFailure { showToast(it.message ?: "Export failed", isError = true) }
        }
    }

    fun importJsonFromUri(context: Context, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val jsonStr = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                    ?: error("Could not read file")
                container.exportImportRepository.importFullBackupJson(jsonStr)
            }.onSuccess {
                refreshAll()
                showToast("JSON backup imported")
            }.onFailure { showToast(it.message ?: "Import failed", isError = true) }
        }
    }

    fun exportXlsToUri(context: Context, uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                val xlsxBytes = container.exportImportRepository.exportTransactionsXlsx()
                context.contentResolver.openOutputStream(uri)?.use { it.write(xlsxBytes) }
                    ?: error("Could not open output stream")
            }.onSuccess { showToast("XLSX transactions exported") }
                .onFailure { showToast(it.message ?: "XLSX export failed", isError = true) }
        }
    }

    // Google Drive
    fun saveGDriveConfig(clientId: String, clientSecret: String, autoBackup: Boolean, frequency: String, retention: Int) {
        viewModelScope.launch(Dispatchers.IO) {
            container.gdriveSyncManager.saveSettings(clientId, clientSecret, autoBackup, frequency, retention)
            container.gdriveSyncManager.scheduleAutoBackup(getApplication())
            refreshAll()
            showToast("Google Drive settings saved")
        }
    }

    fun completeGDriveOAuth(accessToken: String, refreshToken: String?, expiresAtEpochSec: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            val email = runCatching {
                val req = okhttp3.Request.Builder()
                    .url("https://www.googleapis.com/oauth2/v2/userinfo")
                    .addHeader("Authorization", "Bearer $accessToken")
                    .build()
                okhttp3.OkHttpClient().newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@runCatching null
                    val body = resp.body?.string().orEmpty()
                    org.json.JSONObject(body).optString("email").takeIf { it.isNotBlank() }
                }
            }.getOrNull()
            container.gdriveSyncManager.saveTokens(accessToken, refreshToken, expiresAtEpochSec, email)
            container.gdriveSyncManager.scheduleAutoBackup(getApplication())
            refreshAll()
            showToast("Connected to Google Drive${email?.let { " ($it)" } ?: ""}")
        }
    }

    fun triggerGDriveBackupNow() {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isSyncing = true) }
            container.gdriveSyncManager.performBackup(force = true)
                .onSuccess { msg ->
                    refreshAll()
                    container.gdriveSyncManager.listBackups()
                        .onSuccess { list -> _uiState.update { it.copy(gdriveBackups = list) } }
                    showToast(msg)
                }
                .onFailure { err ->
                    refreshAll()
                    showToast(err.message ?: "Backup failed", isError = true)
                }
            _uiState.update { it.copy(isSyncing = false) }
        }
    }

    fun refreshGDriveBackups() {
        viewModelScope.launch(Dispatchers.IO) {
            container.gdriveSyncManager.listBackups()
                .onSuccess { list -> _uiState.update { it.copy(gdriveBackups = list) } }
                .onFailure { err -> showToast(err.message ?: "Failed to list backups", isError = true) }
        }
    }

    fun restoreGDriveBackup(fileId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isSyncing = true) }
            container.gdriveSyncManager.restoreBackup(fileId)
                .onSuccess {
                    refreshAll()
                    showToast("Restored from Google Drive")
                }
                .onFailure { err -> showToast(err.message ?: "Restore failed", isError = true) }
            _uiState.update { it.copy(isSyncing = false) }
        }
    }

    fun deleteGDriveBackup(fileId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isSyncing = true) }
            container.gdriveSyncManager.deleteBackup(fileId)
                .onSuccess {
                    _uiState.update { cur ->
                        cur.copy(gdriveBackups = cur.gdriveBackups.filterNot { it.id == fileId })
                    }
                    showToast("Backup deleted from Google Drive")
                }
                .onFailure { err -> showToast(err.message ?: "Delete failed", isError = true) }
            _uiState.update { it.copy(isSyncing = false) }
        }
    }

    fun disconnectGDrive() {
        viewModelScope.launch(Dispatchers.IO) {
            container.gdriveSyncManager.disconnect()
            container.gdriveSyncManager.scheduleAutoBackup(getApplication())
            _uiState.update { it.copy(gdriveBackups = emptyList()) }
            refreshAll()
            showToast("Disconnected Google Drive")
        }
    }

    fun checkForUpdates() {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(isCheckingUpdate = true) }
            UpdateChecker.checkLatestRelease(currentAppVersion())
                .onSuccess { res ->
                    _uiState.update { it.copy(isCheckingUpdate = false, updateResult = res) }
                    if (!res.isUpdateAvailable) {
                        showToast(res.message)
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isCheckingUpdate = false) }
                    showToast(err.message ?: "Update check failed", isError = true)
                }
        }
    }

    fun dismissUpdateDialog() {
        _uiState.update { it.copy(updateResult = null) }
    }

    private fun runDbOp(successMsg: String, block: () -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { block() }
                .onSuccess {
                    refreshAll()
                    showToast(successMsg)
                }
                .onFailure { err -> showToast(err.message ?: "Operation failed", isError = true) }
        }
    }
}
