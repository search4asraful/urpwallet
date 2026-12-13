package io.github.search4asraful.urpwallet

import io.github.search4asraful.urpwallet.data.model.Account
import io.github.search4asraful.urpwallet.data.model.AccountType
import io.github.search4asraful.urpwallet.data.model.Budget
import io.github.search4asraful.urpwallet.data.model.BudgetPeriod
import io.github.search4asraful.urpwallet.data.model.BudgetWithProgress
import io.github.search4asraful.urpwallet.data.model.PaymentType
import io.github.search4asraful.urpwallet.data.model.Transaction
import io.github.search4asraful.urpwallet.data.model.TransactionStatus
import io.github.search4asraful.urpwallet.data.model.TransactionType
import io.github.search4asraful.urpwallet.data.model.TransactionWithDetails
import io.github.search4asraful.urpwallet.logic.CurrencyManager
import io.github.search4asraful.urpwallet.logic.DateFormatUtils
import io.github.search4asraful.urpwallet.logic.MetricsCalculator
import io.github.search4asraful.urpwallet.logic.SafeToSpendCalculator
import io.github.search4asraful.urpwallet.sync.UpdateChecker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class LogicUnitTests {

    @Test
    fun testDaysInMonthAndRemaining() {
        val oct25 = LocalDate.of(2026, 10, 25)
        assertEquals(31, SafeToSpendCalculator.daysInMonth(oct25))
        assertEquals(7, SafeToSpendCalculator.daysRemainingInMonth(oct25))

        val oct31 = LocalDate.of(2026, 10, 31)
        assertEquals(1, SafeToSpendCalculator.daysRemainingInMonth(oct31))

        val febLeap = LocalDate.of(2024, 2, 10)
        assertEquals(29, SafeToSpendCalculator.daysInMonth(febLeap))
        assertEquals(20, SafeToSpendCalculator.daysRemainingInMonth(febLeap))

        val febNonLeap = LocalDate.of(2025, 2, 1)
        assertEquals(28, SafeToSpendCalculator.daysInMonth(febNonLeap))
        assertEquals(28, SafeToSpendCalculator.daysRemainingInMonth(febNonLeap))
    }

    @Test
    fun testSafeToSpendCalculation() {
        val oct25 = LocalDate.of(2026, 10, 25)
        val budgets = listOf(
            BudgetWithProgress(
                budget = Budget("b1", "Food", 500.0, null, BudgetPeriod.MONTHLY, null, emptyList(), "2026-10-01", "2026-10-31", ""),
                spent = 220.0, remaining = 280.0, spentPercentage = 44.0, categoryName = "Food"
            ),
            BudgetWithProgress(
                budget = Budget("b2", "Entertainment", 140.0, null, BudgetPeriod.MONTHLY, null, emptyList(), "2026-10-01", "2026-10-31", ""),
                spent = 70.0, remaining = 70.0, spentPercentage = 50.0, categoryName = "Fun"
            )
        )

        val result = SafeToSpendCalculator.calculateSafeToSpend(budgets, oct25)
        assertEquals(640.0, result.totalBudgeted, 0.001)
        assertEquals(290.0, result.totalSpent, 0.001)
        assertEquals(350.0, result.totalRemaining, 0.001)
        assertEquals(7, result.daysLeftInMonth)
        assertEquals(50.0, result.dailySafeToSpend, 0.001)
        assertFalse(result.isOverBudget)
        assertEquals(40.0, result.budgetPacing[0].dailySafeToSpend, 0.001)
        assertEquals(10.0, result.budgetPacing[1].dailySafeToSpend, 0.001)
    }

    @Test
    fun testSafeToSpendOverBudget() {
        val oct25 = LocalDate.of(2026, 10, 25)
        val budgets = listOf(
            BudgetWithProgress(
                budget = Budget("b1", "Shopping", 200.0, null, BudgetPeriod.MONTHLY, null, emptyList(), "2026-10-01", "2026-10-31", ""),
                spent = 250.0, remaining = -50.0, spentPercentage = 125.0
            )
        )
        val result = SafeToSpendCalculator.calculateSafeToSpend(budgets, oct25)
        assertEquals(0.0, result.dailySafeToSpend, 0.001)
        assertTrue(result.isOverBudget)
        assertEquals(-50.0, result.totalRemaining, 0.001)
    }

    @Test
    fun testCurrencyFormattingAndPrivacy() {
        assertEquals("$1,250.50", CurrencyManager.formatCurrency(1250.50, "USD", false))
        assertEquals("-$385.40", CurrencyManager.formatCurrency(-385.40, "USD", false))
        assertEquals("€0.00", CurrencyManager.formatCurrency(0.0, "EUR", false))
        assertEquals("¥15,000", CurrencyManager.formatCurrency(15000.0, "JPY", false))
        assertEquals("৳450.00", CurrencyManager.formatCurrency(450.0, "BDT", false))
        assertEquals("99.99 XYZ", CurrencyManager.formatCurrency(99.99, "XYZ", false))
        assertEquals("******", CurrencyManager.formatCurrency(5240.50, "USD", true))
        assertEquals(108.0, CurrencyManager.convertCurrency(100.0, "EUR", "USD"), 0.01)
    }

    @Test
    fun testDateFormattingAndParsing() {
        assertEquals("2026-10-29", DateFormatUtils.formatDate("2026-10-29", "YYYY-MM-DD"))
        assertEquals("29/10/2026", DateFormatUtils.formatDate("2026-10-29", "DD/MM/YYYY"))
        assertEquals("10/29/2026", DateFormatUtils.formatDate("2026-10-29", "MM/DD/YYYY"))
        assertEquals("", DateFormatUtils.formatDate("", "DD/MM/YYYY"))

        assertEquals(LocalDate.of(2026, 10, 29), DateFormatUtils.parseDateInput("29/10/2026", "DD/MM/YYYY").getOrNull())
        assertEquals(LocalDate.of(2026, 10, 29), DateFormatUtils.parseDateInput("2026-10-29", "DD/MM/YYYY").getOrNull())
        assertTrue(DateFormatUtils.parseDateInput("invalid", "YYYY-MM-DD").isFailure)
    }

    @Test
    fun testMetricsNetWorthAndCashFlow() {
        val accounts = listOf(
            Account("a1", "Checking", AccountType.BANK, "USD", 5200.0, "", "", false, "", ""),
            Account("a2", "Credit", AccountType.CREDIT_CARD, "USD", -350.0, "", "", false, "", ""),
            Account("a3", "Old", AccountType.SAVINGS, "USD", 2000.0, "", "", true, "", "")
        )
        assertEquals(4850.0, MetricsCalculator.calculateNetWorth(accounts, "USD"), 0.01)

        val txs = listOf(
            TransactionWithDetails(
                Transaction("tx1", "a1", null, "c1", TransactionType.INCOME, 4000.0, "USD", "2026-10-01", "14:30", null, null, TransactionStatus.CLEARED, PaymentType.TRANSFER, createdAt = "")
            ),
            TransactionWithDetails(
                Transaction("tx2", "a1", null, "c2", TransactionType.EXPENSE, 1000.0, "USD", "2026-10-05", null, null, null, TransactionStatus.CLEARED, PaymentType.DEBIT_CARD, createdAt = "")
            )
        )
        val cf = MetricsCalculator.calculateCashFlow(txs, "2026-10", "USD")
        assertEquals(4000.0, cf.income, 0.01)
        assertEquals(1000.0, cf.expense, 0.01)
        assertEquals(3000.0, cf.netDelta, 0.01)
        assertEquals(75.0, cf.savingsRate, 0.01)

        assertNotNull(txs[0].transaction.localDateTime())
        assertNull(txs[0].transaction.copy(date = "bad").localDateTime())
    }

    @Test
    fun testUpdateVersionComparison() {
        assertTrue(UpdateChecker.isNewerVersion("v0.1.8", "0.1.7"))
        assertTrue(UpdateChecker.isNewerVersion("v0.2.0", "0.1.9"))
        assertFalse(UpdateChecker.isNewerVersion("v0.1.7", "0.1.7"))
        assertFalse(UpdateChecker.isNewerVersion("v0.1.6", "0.1.7"))
    }

    @Test
    fun testTime12hFormatting() {
        assertEquals("12:05 AM", DateFormatUtils.formatTime12h("00:05"))
        assertEquals("9:15 AM", DateFormatUtils.formatTime12h("09:15"))
        assertEquals("12:00 PM", DateFormatUtils.formatTime12h("12:00"))
        assertEquals("2:30 PM", DateFormatUtils.formatTime12h("14:30"))
        assertEquals("", DateFormatUtils.formatTime12h(""))
    }

    @Test
    fun testExchangeRateScheduleAndOncePerDay() {
        val tempDir = java.nio.file.Files.createTempDirectory("urp_rates_test").toFile()
        try {
            val freshFile = java.io.File(tempDir, "fresh_rates.json")
            CurrencyManager.loadCachedRates(freshFile)
            assertTrue(CurrencyManager.needsRatesUpdate(java.time.LocalDateTime.of(2026, 11, 30, 1, 0)))
            assertEquals(0L, CurrencyManager.computeNextUpdateDelayMillis(java.time.LocalDateTime.of(2026, 11, 30, 1, 0)))

            val fetchedFile = java.io.File(tempDir, "fetched_rates.json")
            fetchedFile.writeText("""{"time_last_update_unix":1796000000,"rates":{"USD":1.0,"BDT":120.0},"last_fetch_date":"2026-11-30"}""")
            CurrencyManager.loadCachedRates(fetchedFile)

            // Same day: never fetch twice
            assertFalse(CurrencyManager.needsRatesUpdate(java.time.LocalDateTime.of(2026, 11, 30, 3, 5)))
            assertFalse(CurrencyManager.needsRatesUpdate(java.time.LocalDateTime.of(2026, 11, 30, 23, 59)))

            // Next day before 03:00: wait until 03:00
            val before3Am = java.time.LocalDateTime.of(2026, 12, 1, 1, 30)
            assertFalse(CurrencyManager.needsRatesUpdate(before3Am))
            assertEquals(90L * 60L * 1000L, CurrencyManager.computeNextUpdateDelayMillis(before3Am))

            // Next day at/after 03:00: fetch immediately
            assertTrue(CurrencyManager.needsRatesUpdate(java.time.LocalDateTime.of(2026, 12, 1, 3, 0)))

            // Missed a day (last fetch 2026-11-28, now 2026-11-30 01:00): fetch once immediately
            assertTrue(CurrencyManager.needsRatesUpdate(java.time.LocalDateTime.of(2026, 12, 2, 1, 0)))
        } finally {
            tempDir.deleteRecursively()
        }
    }

    @Test
    fun testTwoDecimalCapping() {
        assertEquals("0.00", CurrencyManager.formatDecimal(0.0))
        assertEquals("0.00", CurrencyManager.formatDecimal(-0.0000001))
        assertEquals("49.90", CurrencyManager.formatDecimal(100.1 - 50.2))
        assertEquals("123.46", CurrencyManager.formatDecimal(123.456789))
        assertEquals("0.00", CurrencyManager.capDecimalString("0.000000"))
        assertEquals("42.50", CurrencyManager.capDecimalString("42.500000"))
        assertEquals("", CurrencyManager.capDecimalString(""))
        assertEquals(49.9, CurrencyManager.roundToTwoDecimals(100.1 - 50.2), 0.0001)
    }

    @Test
    fun testDailyTransactionReminderDelayCalculation() {
        val beforeNine = java.time.LocalDateTime.of(2026, 12, 13, 18, 0)
        val delayBefore = io.github.search4asraful.urpwallet.sync.DailyTransactionReminderWorker.computeDelayMillis(beforeNine)
        assertEquals(3 * 60 * 60 * 1000L, delayBefore)

        val atNine = java.time.LocalDateTime.of(2026, 12, 13, 21, 0)
        val delayAt = io.github.search4asraful.urpwallet.sync.DailyTransactionReminderWorker.computeDelayMillis(atNine)
        assertEquals(24 * 60 * 60 * 1000L, delayAt)

        val afterNine = java.time.LocalDateTime.of(2026, 12, 13, 22, 30)
        val delayAfter = io.github.search4asraful.urpwallet.sync.DailyTransactionReminderWorker.computeDelayMillis(afterNine)
        assertEquals(22 * 60 * 60 * 1000L + 30 * 60 * 1000L, delayAfter)

        val forcedTomorrow = io.github.search4asraful.urpwallet.sync.DailyTransactionReminderWorker.computeDelayMillis(beforeNine, forceTomorrow = true)
        assertEquals(27 * 60 * 60 * 1000L, forcedTomorrow)

        val (zeroTitle, zeroBody) = io.github.search4asraful.urpwallet.sync.UrpNotificationHelper.formatDailyReminderContent(0)
        assertEquals("Log today's transactions", zeroTitle)
        assertTrue(zeroBody.contains("haven't recorded"))

        val (oneTitle, oneBody) = io.github.search4asraful.urpwallet.sync.UrpNotificationHelper.formatDailyReminderContent(1)
        assertEquals("1 transaction logged today", oneTitle)
        assertTrue(oneBody.contains("missed"))

        val (manyTitle, manyBody) = io.github.search4asraful.urpwallet.sync.UrpNotificationHelper.formatDailyReminderContent(5)
        assertEquals("5 transactions logged today", manyTitle)
        assertTrue(manyBody.contains("missed"))
    }
}
