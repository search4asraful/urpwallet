package io.github.search4asraful.urpwallet.logic

import io.github.search4asraful.urpwallet.data.model.BudgetWithProgress
import java.time.LocalDate
import kotlin.math.round

data class BudgetPacing(
    val budgetId: String,
    val budgetName: String,
    val amount: Double,
    val spent: Double,
    val remaining: Double,
    val dailySafeToSpend: Double,
    val spentPercentage: Double,
    val isOverBudget: Boolean,
    val categoryName: String?,
    val categoryColor: String?,
    val categoryIcon: String?
)

data class SafeToSpendResult(
    val dailySafeToSpend: Double,
    val totalBudgeted: Double,
    val totalSpent: Double,
    val totalRemaining: Double,
    val daysLeftInMonth: Int,
    val daysInMonth: Int,
    val isOverBudget: Boolean,
    val budgetPacing: List<BudgetPacing>
)

object SafeToSpendCalculator {
    fun daysInMonth(date: LocalDate): Int = date.lengthOfMonth()

    fun daysRemainingInMonth(date: LocalDate): Int {
        val total = daysInMonth(date)
        val day = date.dayOfMonth
        return if (day <= total) (total - day) + 1 else 1
    }

    fun calculateSafeToSpend(
        budgets: List<BudgetWithProgress>,
        currentDate: LocalDate,
        baseCurrency: String? = null
    ): SafeToSpendResult {
        val totalDays = daysInMonth(currentDate)
        val daysLeft = daysRemainingInMonth(currentDate)

        var totalBudgeted = 0.0
        var totalSpent = 0.0
        val pacingList = mutableListOf<BudgetPacing>()

        for (b in budgets) {
            val budgetCurr = b.budget.currency?.takeIf { it.isNotBlank() } ?: baseCurrency
            val convAmount = if (baseCurrency != null && budgetCurr != null && budgetCurr != baseCurrency) {
                CurrencyManager.convertCurrency(b.budget.amount, budgetCurr, baseCurrency)
            } else {
                b.budget.amount
            }
            val convSpent = if (baseCurrency != null && budgetCurr != null && budgetCurr != baseCurrency) {
                CurrencyManager.convertCurrency(b.spent, budgetCurr, baseCurrency)
            } else {
                b.spent
            }
            totalBudgeted += convAmount
            totalSpent += convSpent

            val remaining = b.budget.amount - b.spent
            val isOver = b.spent > b.budget.amount
            val daily = if (isOver || remaining <= 0.0) 0.0 else remaining / daysLeft.toDouble()

            pacingList.add(
                BudgetPacing(
                    budgetId = b.budget.id,
                    budgetName = b.budget.name,
                    amount = b.budget.amount,
                    spent = b.spent,
                    remaining = remaining,
                    dailySafeToSpend = round(daily * 100.0) / 100.0,
                    spentPercentage = b.spentPercentage,
                    isOverBudget = isOver,
                    categoryName = b.categoryName,
                    categoryColor = b.categoryColor,
                    categoryIcon = b.categoryIcon
                )
            )
        }

        val totalRemaining = totalBudgeted - totalSpent
        val isOverBudget = totalRemaining < 0.0
        val dailySafeToSpend = if (isOverBudget || totalRemaining <= 0.0 || daysLeft == 0) {
            0.0
        } else {
            round((totalRemaining / daysLeft.toDouble()) * 100.0) / 100.0
        }

        return SafeToSpendResult(
            dailySafeToSpend = dailySafeToSpend,
            totalBudgeted = totalBudgeted,
            totalSpent = totalSpent,
            totalRemaining = totalRemaining,
            daysLeftInMonth = daysLeft,
            daysInMonth = totalDays,
            isOverBudget = isOverBudget,
            budgetPacing = pacingList
        )
    }
}
