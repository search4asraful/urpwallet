package io.github.search4asraful.urpwallet.logic

import io.github.search4asraful.urpwallet.data.model.Account
import io.github.search4asraful.urpwallet.data.model.TransactionType
import io.github.search4asraful.urpwallet.data.model.TransactionWithDetails
import kotlin.math.round

data class CashFlowSummary(
    val income: Double,
    val expense: Double,
    val netDelta: Double,
    val savingsRate: Double
)

data class CategorySpendingItem(
    val categoryId: String,
    val categoryName: String,
    val categoryColor: String,
    val categoryIcon: String,
    val total: Double,
    val percentage: Double
)

data class WeeklyFlow(
    val weekNumber: Int,
    val label: String,
    val dateRange: String,
    val income: Double,
    val expense: Double,
    val net: Double,
    val isPositive: Boolean,
    val incomeRatio: Double,
    val expenseRatio: Double
)

data class MonthlyTrend(
    val monthName: String,
    val monthPrefix: String,
    val income: Double,
    val expense: Double,
    val net: Double,
    val isPositive: Boolean,
    val incomeRatio: Double,
    val expenseRatio: Double
)

object MetricsCalculator {
    fun calculateNetWorth(accounts: List<Account>, baseCurrency: String): Double {
        var sum = 0.0
        for (acc in accounts) {
            if (!acc.isArchived) {
                sum += CurrencyManager.convertCurrency(acc.balance, acc.currency, baseCurrency)
            }
        }
        return round(sum * 100.0) / 100.0
    }

    fun calculateCashFlow(
        transactions: List<TransactionWithDetails>,
        monthPrefix: String,
        baseCurrency: String
    ): CashFlowSummary {
        var income = 0.0
        var expense = 0.0

        for (item in transactions) {
            val tx = item.transaction
            if (tx.date.startsWith(monthPrefix)) {
                val txCurr = item.accountCurrency ?: tx.currency
                val converted = CurrencyManager.convertCurrency(tx.amount, txCurr, baseCurrency)
                when (tx.txType) {
                    TransactionType.INCOME -> income += converted
                    TransactionType.EXPENSE -> expense += converted
                    TransactionType.TRANSFER -> {}
                }
            }
        }

        val netDelta = income - expense
        val savingsRate = if (income > 0.0 && netDelta > 0.0) {
            round((netDelta / income) * 100.0)
        } else {
            0.0
        }

        return CashFlowSummary(
            income = round(income * 100.0) / 100.0,
            expense = round(expense * 100.0) / 100.0,
            netDelta = round(netDelta * 100.0) / 100.0,
            savingsRate = savingsRate
        )
    }

    fun calculateCategoryBreakdown(
        transactions: List<TransactionWithDetails>,
        monthPrefix: String,
        baseCurrency: String
    ): List<CategorySpendingItem> {
        data class CatAcc(val name: String, val color: String, val icon: String, var total: Double = 0.0)

        val map = mutableMapOf<String, CatAcc>()
        var totalExpense = 0.0

        for (item in transactions) {
            val tx = item.transaction
            if (tx.date.startsWith(monthPrefix) && tx.txType == TransactionType.EXPENSE) {
                val catId = tx.categoryId ?: "uncategorized"
                val name = item.categoryName ?: "Other / Uncategorized"
                val color = item.categoryColor ?: "#64748B"
                val icon = item.categoryIcon ?: "CircleDollarSign"

                val txCurr = item.accountCurrency ?: tx.currency
                val converted = CurrencyManager.convertCurrency(tx.amount, txCurr, baseCurrency)
                totalExpense += converted

                val entry = map.getOrPut(catId) { CatAcc(name, color, icon) }
                entry.total += converted
            }
        }

        return map.entries.map { (catId, acc) ->
            val pct = if (totalExpense > 0.0) round((acc.total / totalExpense) * 100.0) else 0.0
            CategorySpendingItem(
                categoryId = catId,
                categoryName = acc.name,
                categoryColor = acc.color,
                categoryIcon = acc.icon,
                total = round(acc.total * 100.0) / 100.0,
                percentage = pct
            )
        }.sortedByDescending { it.total }
    }

    fun calculateWeeklyFlow(
        transactions: List<TransactionWithDetails>,
        year: Int,
        month: Int,
        baseCurrency: String
    ): List<WeeklyFlow> {
        val daysInMonth = when (month) {
            2 -> if ((year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)) 29 else 28
            4, 6, 9, 11 -> 30
            else -> 31
        }
        val numWeeks = if (daysInMonth > 28) 5 else 4
        val weeklyIncome = DoubleArray(numWeeks)
        val weeklyExpense = DoubleArray(numWeeks)
        val prefix = String.format(java.util.Locale.US, "%04d-%02d-", year, month)

        for (item in transactions) {
            val tx = item.transaction
            if (tx.date.startsWith(prefix) && tx.date.length >= 10) {
                val day = tx.date.substring(8, 10).toIntOrNull() ?: continue
                val weekIdx = when (day) {
                    in 1..7 -> 0
                    in 8..14 -> 1
                    in 15..21 -> 2
                    in 22..28 -> 3
                    else -> 4
                }
                if (weekIdx < numWeeks) {
                    val txCurr = item.accountCurrency ?: tx.currency
                    val converted = CurrencyManager.convertCurrency(tx.amount, txCurr, baseCurrency)
                    when (tx.txType) {
                        TransactionType.INCOME -> weeklyIncome[weekIdx] += converted
                        TransactionType.EXPENSE -> weeklyExpense[weekIdx] += converted
                        TransactionType.TRANSFER -> {}
                    }
                }
            }
        }

        var maxVal = 0.0
        for (i in 0 until numWeeks) {
            if (weeklyIncome[i] > maxVal) maxVal = weeklyIncome[i]
            if (weeklyExpense[i] > maxVal) maxVal = weeklyExpense[i]
        }
        if (maxVal <= 0.0) maxVal = 1.0

        return (0 until numWeeks).map { i ->
            val dateRange = when (i) {
                0 -> "1st - 7th"
                1 -> "8th - 14th"
                2 -> "15th - 21st"
                3 -> "22nd - 28th"
                else -> "29th - ${daysInMonth}th"
            }
            val inc = round(weeklyIncome[i] * 100.0) / 100.0
            val exp = round(weeklyExpense[i] * 100.0) / 100.0
            val net = round((inc - exp) * 100.0) / 100.0
            WeeklyFlow(
                weekNumber = i + 1,
                label = "Week ${i + 1}",
                dateRange = dateRange,
                income = inc,
                expense = exp,
                net = net,
                isPositive = net >= 0.0,
                incomeRatio = (inc / maxVal).coerceIn(0.0, 1.0),
                expenseRatio = (exp / maxVal).coerceIn(0.0, 1.0)
            )
        }
    }

    fun calculateMonthlyTrends(
        transactions: List<TransactionWithDetails>,
        currentYear: Int,
        currentMonth: Int,
        monthsCount: Int,
        baseCurrency: String
    ): List<MonthlyTrend> {
        val months = mutableListOf<Pair<Int, Int>>()
        var y = currentYear
        var m = currentMonth
        repeat(monthsCount) {
            months.add(y to m)
            m -= 1
            if (m < 1) {
                m = 12
                y -= 1
            }
        }
        months.reverse()

        val monthNames = arrayOf("", "Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")
        var maxVal = 0.0
        val raw = months.map { (yr, mo) ->
            val prefix = String.format(java.util.Locale.US, "%04d-%02d", yr, mo)
            val cf = calculateCashFlow(transactions, prefix, baseCurrency)
            if (cf.income > maxVal) maxVal = cf.income
            if (cf.expense > maxVal) maxVal = cf.expense
            val label = "${monthNames.getOrElse(mo) { "" }} '${String.format(java.util.Locale.US, "%02d", yr % 100)}"
            Triple(label, prefix, cf)
        }
        if (maxVal <= 0.0) maxVal = 1.0

        return raw.map { (label, prefix, cf) ->
            MonthlyTrend(
                monthName = label,
                monthPrefix = prefix,
                income = cf.income,
                expense = cf.expense,
                net = cf.netDelta,
                isPositive = cf.netDelta >= 0.0,
                incomeRatio = (cf.income / maxVal).coerceIn(0.0, 1.0),
                expenseRatio = (cf.expense / maxVal).coerceIn(0.0, 1.0)
            )
        }
    }
}
