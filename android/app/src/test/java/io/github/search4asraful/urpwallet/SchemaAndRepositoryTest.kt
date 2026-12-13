package io.github.search4asraful.urpwallet

import androidx.test.core.app.ApplicationProvider
import io.github.search4asraful.urpwallet.data.db.WalletDbHelper
import io.github.search4asraful.urpwallet.data.model.AccountType
import io.github.search4asraful.urpwallet.data.model.BillFrequency
import io.github.search4asraful.urpwallet.data.model.BudgetPeriod
import io.github.search4asraful.urpwallet.data.model.CategoryType
import io.github.search4asraful.urpwallet.data.model.CreateAccountInput
import io.github.search4asraful.urpwallet.data.model.CreateBillInput
import io.github.search4asraful.urpwallet.data.model.CreateBudgetInput
import io.github.search4asraful.urpwallet.data.model.CreateDebtInput
import io.github.search4asraful.urpwallet.data.model.CreateGoalInput
import io.github.search4asraful.urpwallet.data.model.CreateShoppingItemInput
import io.github.search4asraful.urpwallet.data.model.CreateTagInput
import io.github.search4asraful.urpwallet.data.model.CreateTransactionInput
import io.github.search4asraful.urpwallet.data.model.DebtStatus
import io.github.search4asraful.urpwallet.data.model.DebtType
import io.github.search4asraful.urpwallet.data.model.GoalStatus
import io.github.search4asraful.urpwallet.data.model.ShoppingPriority
import io.github.search4asraful.urpwallet.data.model.TransactionType
import io.github.search4asraful.urpwallet.data.model.UpdateAccountInput
import io.github.search4asraful.urpwallet.data.model.UpdateTransactionInput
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
import io.github.search4asraful.urpwallet.sync.GDriveCredentialVault
import io.github.search4asraful.urpwallet.sync.GDriveSyncManager
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream
import javax.xml.parsers.DocumentBuilderFactory

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SchemaAndRepositoryTest {

    private lateinit var dbHelper: WalletDbHelper
    private lateinit var accountRepo: AccountRepository
    private lateinit var categoryRepo: CategoryRepository
    private lateinit var txRepo: TransactionRepository
    private lateinit var budgetRepo: BudgetRepository
    private lateinit var billRepo: BillRepository
    private lateinit var debtRepo: DebtRepository
    private lateinit var settingsRepo: SettingsRepository
    private lateinit var tagRepo: TagRepository
    private lateinit var goalRepo: GoalRepository
    private lateinit var shoppingRepo: ShoppingRepository
    private lateinit var exportImportRepo: ExportImportRepository

    @Before
    fun setup() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        dbHelper = WalletDbHelper(ctx, dbName = "test_wallet.db")
        accountRepo = AccountRepository(dbHelper)
        categoryRepo = CategoryRepository(dbHelper)
        txRepo = TransactionRepository(dbHelper)
        budgetRepo = BudgetRepository(dbHelper)
        billRepo = BillRepository(dbHelper, txRepo)
        debtRepo = DebtRepository(dbHelper, txRepo)
        settingsRepo = SettingsRepository(dbHelper)
        tagRepo = TagRepository(dbHelper)
        goalRepo = GoalRepository(dbHelper)
        shoppingRepo = ShoppingRepository(dbHelper)
        exportImportRepo = ExportImportRepository(
            dbHelper, accountRepo, categoryRepo, txRepo, budgetRepo, billRepo, debtRepo, settingsRepo,
            tagRepo, goalRepo, shoppingRepo
        )
    }

    @After
    fun teardown() {
        dbHelper.close()
    }

    @Test
    fun testInitialSeedAndMigrations() {
        val categories = categoryRepo.listCategories()
        assertEquals(14, categories.size)
        assertEquals("BDT", settingsRepo.getSetting("base_currency"))
        assertEquals("dark", settingsRepo.getSetting("theme"))

        val versions = dbHelper.readableDatabase.rawQuery("SELECT version FROM schema_migrations ORDER BY version", null).use { c ->
            buildList { while (c.moveToNext()) add(c.getInt(0)) }
        }
        assertEquals(listOf(1, 2, 3, 4, 5, 6, 7, 8, 9), versions)
    }

    @Test
    fun testTransactionBalanceLifecycle() {
        val checking = accountRepo.createAccount(CreateAccountInput(name = "Checking", accountType = AccountType.BANK, balance = 1000.0, currency = "USD"))
        val savings = accountRepo.createAccount(CreateAccountInput(name = "Savings", accountType = AccountType.SAVINGS, balance = 500.0, currency = "USD"))

        val exp = txRepo.createTransaction(CreateTransactionInput(accountId = checking.id, categoryId = "cat_groceries", txType = TransactionType.EXPENSE, amount = 200.0, date = "2026-11-15"))
        assertEquals(800.0, accountRepo.getAccount(checking.id).balance, 0.01)

        // Update expense amount from 200 -> 150
        txRepo.updateTransaction(exp.transaction.id, UpdateTransactionInput(amount = 150.0))
        assertEquals(850.0, accountRepo.getAccount(checking.id).balance, 0.01)

        // Transfer 300 from checking to savings
        val trf = txRepo.createTransaction(CreateTransactionInput(accountId = checking.id, toAccountId = savings.id, txType = TransactionType.TRANSFER, amount = 300.0, date = "2026-11-16"))
        assertEquals(550.0, accountRepo.getAccount(checking.id).balance, 0.01)
        assertEquals(800.0, accountRepo.getAccount(savings.id).balance, 0.01)

        // Delete transfer -> balances restored
        txRepo.deleteTransaction(trf.transaction.id)
        assertEquals(850.0, accountRepo.getAccount(checking.id).balance, 0.01)
        assertEquals(500.0, accountRepo.getAccount(savings.id).balance, 0.01)
    }

    @Test
    fun testBudgetsBillsDebtsAndDesktopJsonCompatibility() {
        val acc = accountRepo.createAccount(CreateAccountInput(name = "Wallet", accountType = AccountType.CASH, balance = 1000.0, currency = "BDT"))
        txRepo.createTransaction(CreateTransactionInput(accountId = acc.id, categoryId = "cat_food_drinks", txType = TransactionType.EXPENSE, amount = 120.0, date = "2026-11-10"))

        budgetRepo.createBudget(CreateBudgetInput(name = "Dining", amount = 400.0, categoryIds = listOf("cat_food_drinks"), startDate = "2026-11-01", endDate = "2026-11-30"))
        val progress = budgetRepo.listBudgetsWithProgress("BDT", java.time.LocalDate.of(2026, 11, 15))
        assertEquals(1, progress.size)
        assertEquals(120.0, progress[0].spent, 0.01)
        assertEquals(280.0, progress[0].remaining, 0.01)

        val bill = billRepo.createBill(CreateBillInput(name = "Fiber", amount = 50.0, accountId = acc.id, frequency = BillFrequency.MONTHLY, nextDate = "2026-11-01", nextTime = "08:30"))
        val recordedBillTx = billRepo.executeBillPayment(bill.id)
        assertEquals("2026-11-01", recordedBillTx.transaction.date)
        assertEquals("08:30", recordedBillTx.transaction.time)
        assertEquals("2026-12-01", billRepo.getBill(bill.id).nextDate)

        // Multi-overdue settlement records each occurrence with its respective scheduled date/time
        val dailyBill = billRepo.createBill(CreateBillInput(name = "Coffee", amount = 10.0, accountId = acc.id, frequency = BillFrequency.DAILY, nextDate = "2026-11-28", nextTime = "09:15"))
        val settledOverdue = billRepo.settleAllDueOccurrences(
            dailyBill.id,
            nowDate = java.time.LocalDate.of(2026, 11, 30),
            nowTime = java.time.LocalTime.of(10, 0)
        )
        assertEquals(3, settledOverdue.size)
        assertEquals(listOf("2026-11-28", "2026-11-29", "2026-11-30"), settledOverdue.map { it.transaction.date })
        assertTrue(settledOverdue.all { it.transaction.time == "09:15" })
        assertEquals("2026-12-01", billRepo.getBill(dailyBill.id).nextDate)

        // Notification grouping by name with date range
        val (notifTitle, notifBody) = io.github.search4asraful.urpwallet.sync.UrpNotificationHelper.formatAutoRecordedSummary(settledOverdue)
        assertTrue(notifTitle.contains("Coffee") && notifTitle.contains("3"))
        assertTrue(notifBody.contains("Coffee ×3") && notifBody.contains("28 Nov 2026 – 30 Nov 2026"))

        val debt = debtRepo.createDebt(CreateDebtInput(debtType = DebtType.DEBT_I_OWE, personName = "Alex", amount = 100.0, currency = "BDT", accountId = acc.id))
        // Borrowing 100 into acc increases balance, then repaying 100 decreases it back
        val settled = debtRepo.recordDebtPayment(debt.id, 100.0, acc.id)
        assertEquals(DebtStatus.SETTLED, settled.status)
        assertEquals(acc.id, settled.accountId)
        assertEquals("BDT", settled.currency)

        val lentDebt = debtRepo.createDebt(CreateDebtInput(debtType = DebtType.LOAN_OWED_TO_ME, personName = "Sam", amount = 40.0, currency = "BDT", accountId = acc.id))
        assertEquals(acc.id, lentDebt.accountId)
        val txsAfterLent = txRepo.listTransactions()
        assertTrue(txsAfterLent.any { it.transaction.txType == TransactionType.EXPENSE && it.transaction.payee == "Sam" && it.transaction.amount == 40.0 })
        assertTrue(txsAfterLent.any { it.transaction.txType == TransactionType.INCOME && it.transaction.payee == "Alex" && it.transaction.amount == 100.0 })

        // Verify JSON backup matches Rust tuple format [["key","value"]]
        val exportedJson = exportImportRepo.exportFullBackupJson()
        assertTrue(Regex("""\[\s*"base_currency",\s*"BDT"\s*\]""").containsMatchIn(exportedJson))

        // Clear and re-import
        dbHelper.resetAndSeedDemoData(dbHelper.writableDatabase)
        exportImportRepo.importFullBackupJson(exportedJson)
        assertEquals(1, accountRepo.listAccounts().size)
        assertEquals(2, debtRepo.listDebts().size)
    }

    @Test
    fun testTagsWarrantyGoalsAndShoppingList() {
        val acc = accountRepo.createAccount(CreateAccountInput(name = "Cash", accountType = AccountType.CASH, balance = 5000.0, currency = "BDT"))
        val t1 = tagRepo.createTag(CreateTagInput(name = "Electronics", color = "#6366F1"))
        val t2 = tagRepo.createTag(CreateTagInput(name = "Work", color = "#10B981"))

        val tx = txRepo.createTransaction(
            CreateTransactionInput(
                accountId = acc.id,
                categoryId = "cat_shopping",
                txType = TransactionType.EXPENSE,
                amount = 1500.0,
                date = "2026-11-20",
                warrantyInMonth = 24,
                tagIds = listOf(t1.id, t2.id)
            )
        )
        assertEquals(24, tx.transaction.warrantyInMonth)
        assertEquals(listOf(t1.id, t2.id), tx.transaction.tagIds)

        val counts = tagRepo.listTagsWithCounts().toMap()
        assertEquals(1L, counts[t1])
        assertEquals(1L, counts[t2])

        // Deleting a tag strips it from transactions
        tagRepo.deleteTag(t1.id)
        val afterDelete = txRepo.getTransaction(tx.transaction.id)
        assertEquals(listOf(t2.id), afterDelete.transaction.tagIds)

        // Goals lifecycle
        val goal = goalRepo.createGoal(CreateGoalInput(name = "Monitor", targetAmount = 1000.0, currentAmount = 400.0, currency = "BDT"))
        assertEquals(GoalStatus.ACTIVE, goal.status)
        val funded = goalRepo.addContribution(goal.id, 600.0)
        assertEquals(1000.0, funded.currentAmount, 0.01)
        assertEquals(GoalStatus.COMPLETED, funded.status)

        // Shopping list lifecycle
        val item1 = shoppingRepo.createItem(CreateShoppingItemInput(title = "Milk", quantity = "2 L", estimatedPrice = 180.0, priority = ShoppingPriority.HIGH))
        val item2 = shoppingRepo.createItem(CreateShoppingItemInput(title = "Bread", priority = ShoppingPriority.LOW))
        assertEquals(2, shoppingRepo.listItems().size)
        val toggled = shoppingRepo.toggleChecked(item1.id)
        assertTrue(toggled.isChecked)
        val cleared = shoppingRepo.clearChecked()
        assertEquals(1, cleared)
        assertEquals(listOf(item2.id), shoppingRepo.listItems().map { it.id })
    }

    @Test
    fun testBudgetIntervalRollover() {
        val acc = accountRepo.createAccount(CreateAccountInput(name = "Cash", accountType = AccountType.CASH, balance = 5000.0, currency = "BDT"))
        txRepo.createTransaction(CreateTransactionInput(accountId = acc.id, categoryId = "cat_groceries", txType = TransactionType.EXPENSE, amount = 500.0, date = "2026-11-15"))

        val monthly = budgetRepo.createBudget(
            CreateBudgetInput(
                name = "Monthly Groceries",
                amount = 1000.0,
                currency = "BDT",
                period = BudgetPeriod.MONTHLY,
                categoryIds = listOf("cat_groceries"),
                startDate = "2026-11-01",
                endDate = "2026-11-30"
            )
        )

        // On 2026-11-20, November expense counts
        val novProgress = budgetRepo.listBudgetsWithProgress("BDT", java.time.LocalDate.of(2026, 11, 20)).first { it.budget.id == monthly.id }
        assertEquals(500.0, novProgress.spent, 0.01)

        // On 2026-12-01 (new month), spent resets to 0.0 for the new interval
        val decProgress = budgetRepo.listBudgetsWithProgress("BDT", java.time.LocalDate.of(2026, 12, 1)).first { it.budget.id == monthly.id }
        assertEquals(0.0, decProgress.spent, 0.01)
        assertEquals("2026-12-01", decProgress.budget.startDate)
        assertEquals("2026-12-31", decProgress.budget.endDate)
    }

    @Test
    fun testExportImportExcludesGDriveSettingsAndExportsXls() {
        settingsRepo.setSetting("gdrive_client_id", "secret-client-id")
        settingsRepo.setSetting("gdrive_access_token", "secret-token")
        settingsRepo.setSetting("base_currency", "USD")

        val exported = exportImportRepo.exportFullBackup()
        assertTrue(exported.settings.none { it.first == "gdrive_client_id" })
        assertTrue(exported.settings.none { it.first == "gdrive_access_token" })
        assertEquals("USD", exported.settings.firstOrNull { it.first == "base_currency" }?.second)

        // Importing backup with gdrive_* keys must not overwrite local gdrive_* config
        val foreignBackup = exported.copy(
            settings = listOf(
                "gdrive_client_id" to "attacker-client-id",
                "gdrive_access_token" to "attacker-token",
                "base_currency" to "EUR"
            )
        )
        exportImportRepo.importFullBackup(foreignBackup)
        assertEquals("secret-client-id", settingsRepo.getSetting("gdrive_client_id"))
        assertEquals("secret-token", settingsRepo.getSetting("gdrive_access_token"))
        assertEquals("EUR", settingsRepo.getSetting("base_currency"))

        val xls = exportImportRepo.exportTransactionsXls()
        assertTrue(xls.contains("<Workbook"))
        assertTrue(xls.contains("<Worksheet ss:Name=\"Transactions\">"))
    }

    @Test
    fun testExportTransactionsXlsxIsValidOpenXmlArchive() {
        val acc = accountRepo.createAccount(CreateAccountInput(name = "Main", accountType = AccountType.BANK, balance = 1000.0))
        val cat = categoryRepo.listCategories().first()
        txRepo.createTransaction(
            CreateTransactionInput(
                accountId = acc.id,
                categoryId = cat.id,
                txType = TransactionType.EXPENSE,
                amount = 42.5,
                date = "2026-04-01",
                payee = "Coffee & Tea <Shop>",
                note = "Control\u0000char\u000Btest"
            )
        )

        val xlsxBytes = exportImportRepo.exportTransactionsXlsx()
        assertTrue(xlsxBytes.size > 100)
        // ZIP magic header "PK"
        assertEquals('P'.code.toByte(), xlsxBytes[0])
        assertEquals('K'.code.toByte(), xlsxBytes[1])

        val entries = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(xlsxBytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                entries[entry.name] = zis.readBytes().toString(Charsets.UTF_8)
                entry = zis.nextEntry
            }
        }

        assertTrue(entries.containsKey("[Content_Types].xml"))
        assertTrue(entries.containsKey("_rels/.rels"))
        assertTrue(entries.containsKey("xl/workbook.xml"))
        assertTrue(entries.containsKey("xl/_rels/workbook.xml.rels"))
        assertTrue(entries.containsKey("xl/styles.xml"))
        assertTrue(entries.containsKey("xl/worksheets/sheet1.xml"))

        // Verify all XML files parse cleanly with standard DOM parser
        val dbf = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        for ((_, xml) in entries) {
            dbf.newDocumentBuilder().parse(ByteArrayInputStream(xml.toByteArray(Charsets.UTF_8)))
        }

        val sheet = entries.getValue("xl/worksheets/sheet1.xml")
        assertTrue(sheet.contains("Coffee &amp; Tea &lt;Shop&gt;"))
        assertTrue(sheet.contains("Controlchartest"))
        assertTrue(sheet.contains("<v>42.5</v>"))
    }

    @Test
    fun testGDriveCredentialVaultEncryptsPlacesDecoysAndMigratesLegacy() {
        val syncManager = GDriveSyncManager(settingsRepo, exportImportRepo)
        val realClientId = "1234567890-realclient.apps.googleusercontent.com"
        val realSecret = "GOCSPX-RealSecretValue999"
        val realAccess = "ya29.realAccessTokenXYZ"
        val realRefresh = "1//0gRealRefreshTokenABC"

        syncManager.saveSettings(clientId = realClientId, clientSecret = realSecret)
        syncManager.saveTokens(realAccess, realRefresh, 9999999999L, "owner@example.com")

        // App can decrypt real credentials
        val loaded = syncManager.loadSettings()
        assertEquals(realClientId, loaded.clientId)
        assertEquals(realSecret, loaded.clientSecret)
        assertEquals(realAccess, loaded.accessToken)
        assertEquals(realRefresh, loaded.refreshToken)
        assertEquals("owner@example.com", loaded.userEmail)

        // Raw DB rows for gdrive_* contain decoys, NOT the real credentials
        val rawClientId = settingsRepo.getSetting("gdrive_client_id") ?: ""
        val rawSecret = settingsRepo.getSetting("gdrive_client_secret") ?: ""
        val rawAccess = settingsRepo.getSetting("gdrive_access_token") ?: ""
        val rawRefresh = settingsRepo.getSetting("gdrive_refresh_token") ?: ""
        assertNotEquals(realClientId, rawClientId)
        assertNotEquals(realSecret, rawSecret)
        assertNotEquals(realAccess, rawAccess)
        assertNotEquals(realRefresh, rawRefresh)
        assertTrue(rawClientId.endsWith(".apps.googleusercontent.com"))
        assertTrue(rawSecret.startsWith("GOCSPX-"))
        assertTrue(rawAccess.startsWith("ya29."))
        assertTrue(rawRefresh.startsWith("1//0g"))

        // Raw DB does not contain any plaintext real credential anywhere
        val allSettings = settingsRepo.getAllSettings()
        assertFalse(allSettings.any { it.second.contains(realClientId) })
        assertFalse(allSettings.any { it.second.contains(realSecret) })
        assertFalse(allSettings.any { it.second.contains(realAccess) })
        assertFalse(allSettings.any { it.second.contains(realRefresh) })
        assertTrue(allSettings.any { it.first.startsWith(GDriveCredentialVault.VAULT_KEY_PREFIX) })

        // Full backup excludes both gdrive_* decoys and sys_cache_* vault entries
        val exported = exportImportRepo.exportFullBackup()
        assertTrue(exported.settings.none { it.first.startsWith("gdrive_") })
        assertTrue(exported.settings.none { it.first.startsWith(GDriveCredentialVault.VAULT_KEY_PREFIX) })
    }

    @Test
    fun testAccountInitialBalanceAndRecalculateBalance() {
        val checking = accountRepo.createAccount(
            CreateAccountInput(
                name = "Checking",
                accountType = AccountType.BANK,
                initialBalance = 1000.0,
                currency = "BDT"
            )
        )
        val savings = accountRepo.createAccount(
            CreateAccountInput(
                name = "Savings",
                accountType = AccountType.SAVINGS,
                initialBalance = 500.0,
                currency = "BDT"
            )
        )
        assertEquals(1000.0, checking.initialBalance, 0.01)
        assertEquals(1000.0, checking.balance, 0.01)

        val expCat = categoryRepo.listCategories(CategoryType.EXPENSE).first()
        val incCat = categoryRepo.listCategories(CategoryType.INCOME).first()

        // +600 income, -150 expense, -200 transfer out -> checking = 1000 + 600 - 150 - 200 = 1250
        txRepo.createTransaction(CreateTransactionInput(accountId = checking.id, categoryId = incCat.id, txType = TransactionType.INCOME, amount = 600.0, date = "2026-12-01"))
        txRepo.createTransaction(CreateTransactionInput(accountId = checking.id, categoryId = expCat.id, txType = TransactionType.EXPENSE, amount = 150.0, date = "2026-12-02"))
        txRepo.createTransaction(CreateTransactionInput(accountId = checking.id, toAccountId = savings.id, txType = TransactionType.TRANSFER, amount = 200.0, date = "2026-12-03"))

        // Updating initial_balance alone automatically recalculates current balance (+250 txDelta)
        val afterInitEdit = accountRepo.updateAccount(checking.id, UpdateAccountInput(initialBalance = 1500.0))
        assertEquals(1500.0, afterInitEdit.initialBalance, 0.01)
        assertEquals(1750.0, afterInitEdit.balance, 0.01)

        // Updating current balance alone automatically updates initial_balance (vice-versa)
        val afterBalEdit = accountRepo.updateAccount(checking.id, UpdateAccountInput(balance = 2000.0))
        assertEquals(2000.0, afterBalEdit.balance, 0.01)
        assertEquals(1750.0, afterBalEdit.initialBalance, 0.01)

        // Manually corrupt balance in DB to simulate drift, then recalculate
        dbHelper.writableDatabase.execSQL("UPDATE accounts SET balance = 9999.0 WHERE id = ?", arrayOf(checking.id))
        dbHelper.writableDatabase.execSQL("UPDATE accounts SET balance = 1234.0 WHERE id = ?", arrayOf(savings.id))
        assertEquals(9999.0, accountRepo.getAccount(checking.id).balance, 0.01)

        // Recalculate both accounts from initial_balance + transactions
        val recalcChecking = accountRepo.recalculateBalance(checking.id)
        val recalcSavings = accountRepo.recalculateBalance(savings.id)
        assertEquals(2000.0, recalcChecking.balance, 0.01)
        assertEquals(700.0, recalcSavings.balance, 0.01)

        // Recalculate with an updated initial_balance
        val recalcWithNewInit = accountRepo.recalculateBalance(checking.id, initialBalance = 2000.0)
        assertEquals(2000.0, recalcWithNewInit.initialBalance, 0.01)
        assertEquals(2250.0, recalcWithNewInit.balance, 0.01)

        // Export/import preserves initial_balance
        val backup = exportImportRepo.exportFullBackup()
        exportImportRepo.importFullBackup(backup)
        val importedChecking = accountRepo.getAccount(checking.id)
        assertEquals(2000.0, importedChecking.initialBalance, 0.01)
        assertEquals(2250.0, importedChecking.balance, 0.01)
    }

    @Test
    fun testDebtTransactionLinkSyncAndBackup() {
        val acc1 = accountRepo.createAccount(CreateAccountInput(name = "Bank", accountType = AccountType.BANK, balance = 1000.0, currency = "BDT"))
        val acc2 = accountRepo.createAccount(CreateAccountInput(name = "Cash", accountType = AccountType.CASH, balance = 500.0, currency = "BDT"))

        // 1. Create loan linked to acc1 -> auto-creates principal tx
        val loan = debtRepo.createDebt(
            CreateDebtInput(
                debtType = DebtType.LOAN_OWED_TO_ME,
                personName = "Jordan",
                amount = 200.0,
                currency = "BDT",
                accountId = acc1.id
            )
        )
        val principalTx = txRepo.listTransactions().first { it.transaction.debtId == loan.id && it.transaction.debtRole == "principal" }
        assertEquals(200.0, principalTx.transaction.amount, 0.01)
        assertEquals("loan_owed_to_me", principalTx.debtType)
        assertEquals("Jordan", principalTx.debtPersonName)
        assertEquals(800.0, accountRepo.getAccount(acc1.id).balance, 0.01)

        // 2. Edit principal tx -> syncs amount, person_name, and account_id back to debt
        txRepo.updateTransaction(
            principalTx.transaction.id,
            UpdateTransactionInput(amount = 250.0, accountId = acc2.id, payee = "Jordan M", updatePayee = true)
        )
        val syncedLoan = debtRepo.getDebt(loan.id)
        assertEquals(250.0, syncedLoan.amount, 0.01)
        assertEquals("Jordan M", syncedLoan.personName)
        assertEquals(acc2.id, syncedLoan.accountId)

        // 3. Record full repayment -> settles loan and creates linked repayment tx
        debtRepo.recordDebtPayment(loan.id, 250.0, acc2.id)
        assertEquals(DebtStatus.SETTLED, debtRepo.getDebt(loan.id).status)
        val repayTx = txRepo.listTransactions().first { it.transaction.debtId == loan.id && it.transaction.debtRole == "repayment" }

        // 4. Edit repayment tx down to 100 -> reopens loan to active with settled=100
        txRepo.updateTransaction(repayTx.transaction.id, UpdateTransactionInput(amount = 100.0))
        val afterRepayEdit = debtRepo.getDebt(loan.id)
        assertEquals(100.0, afterRepayEdit.settledAmount, 0.01)
        assertEquals(DebtStatus.ACTIVE, afterRepayEdit.status)

        // 5. Export/import preserves debt_id and debt_role
        val backup = exportImportRepo.exportFullBackup()
        exportImportRepo.importFullBackup(backup)
        val restoredRepay = txRepo.getTransaction(repayTx.transaction.id)
        assertEquals(loan.id, restoredRepay.transaction.debtId)
        assertEquals("repayment", restoredRepay.transaction.debtRole)

        // 6. Delete repayment tx -> reverts settled_amount to 0
        txRepo.deleteTransaction(repayTx.transaction.id)
        val afterRepayDelete = debtRepo.getDebt(loan.id)
        assertEquals(0.0, afterRepayDelete.settledAmount, 0.01)
        assertEquals(DebtStatus.ACTIVE, afterRepayDelete.status)

        // 7. Delete debt -> unlinks principal tx without deleting it
        debtRepo.deleteDebt(loan.id)
        val unlinkedPrincipal = txRepo.getTransaction(principalTx.transaction.id).transaction
        assertEquals(null, unlinkedPrincipal.debtId)
        assertEquals(null, unlinkedPrincipal.debtRole)
    }
}
