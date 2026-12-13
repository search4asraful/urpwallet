package io.github.search4asraful.urpwallet.data.repository

import android.content.ContentValues
import android.database.Cursor
import io.github.search4asraful.urpwallet.data.db.WalletDbHelper
import io.github.search4asraful.urpwallet.data.model.Budget
import io.github.search4asraful.urpwallet.data.model.BudgetPeriod
import io.github.search4asraful.urpwallet.data.model.BudgetWithProgress
import io.github.search4asraful.urpwallet.data.model.CreateBudgetInput
import io.github.search4asraful.urpwallet.data.model.UpdateBudgetInput
import io.github.search4asraful.urpwallet.logic.CurrencyManager
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.TemporalAdjusters
import java.util.UUID
import kotlin.math.round

class BudgetRepository(private val dbHelper: WalletDbHelper) {

    fun mapBudget(c: Cursor): Budget {
        val period = BudgetPeriod.fromDb(c.getString(c.getColumnIndexOrThrow("period")))
        val catIdx = c.getColumnIndexOrThrow("category_id")
        val categoryId = if (c.isNull(catIdx)) null else c.getString(catIdx)

        val catsIdx = c.getColumnIndex("category_ids")
        val rawCats = if (catsIdx >= 0 && !c.isNull(catsIdx)) c.getString(catsIdx) else null
        val categoryIds = when {
            !rawCats.isNullOrBlank() -> {
                runCatching { Json.decodeFromString<List<String>>(rawCats) }
                    .getOrElse {
                        rawCats.split(',').map { it.trim() }.filter { it.isNotEmpty() }
                    }
            }
            categoryId != null -> listOf(categoryId)
            else -> emptyList()
        }

        val currIdx = c.getColumnIndex("currency")
        val currency = if (currIdx >= 0 && !c.isNull(currIdx)) c.getString(currIdx)?.takeIf { it.isNotBlank() } else null

        return Budget(
            id = c.getString(c.getColumnIndexOrThrow("id")),
            name = c.getString(c.getColumnIndexOrThrow("name")),
            amount = c.getDouble(c.getColumnIndexOrThrow("amount")),
            currency = currency,
            period = period,
            categoryId = categoryId,
            categoryIds = categoryIds,
            startDate = c.getString(c.getColumnIndexOrThrow("start_date")),
            endDate = c.getString(c.getColumnIndexOrThrow("end_date")),
            createdAt = c.getString(c.getColumnIndexOrThrow("created_at"))
        )
    }

    fun createBudget(input: CreateBudgetInput): Budget {
        require(input.name.isNotBlank()) { "Budget name cannot be empty" }
        require(input.amount > 0.0) { "Budget amount must be greater than zero" }
        val db = dbHelper.writableDatabase
        val id = input.id ?: "b_${UUID.randomUUID().toString().take(8)}"
        val now = Instant.now().toString()
        val categoryIdsJson = Json.encodeToString(input.categoryIds)
        val primaryCategoryId = input.categoryId ?: input.categoryIds.firstOrNull()

        val cv = ContentValues().apply {
            put("id", id)
            put("name", input.name.trim())
            put("amount", input.amount)
            put("currency", input.currency?.takeIf { it.isNotBlank() })
            put("period", input.period.dbValue)
            put("category_id", primaryCategoryId)
            put("category_ids", categoryIdsJson)
            put("start_date", input.startDate)
            put("end_date", input.endDate)
            put("created_at", now)
        }
        db.insertOrThrow("budgets", null, cv)
        return getBudget(id)
    }

    fun getBudget(id: String): Budget {
        val db = dbHelper.readableDatabase
        return db.rawQuery(
            "SELECT id, name, amount, currency, period, category_id, category_ids, start_date, end_date, created_at FROM budgets WHERE id = ?",
            arrayOf(id)
        ).use { c ->
            if (!c.moveToFirst()) throw NoSuchElementException("Budget not found: $id")
            mapBudget(c)
        }
    }

    fun listBudgets(): List<Budget> {
        val db = dbHelper.readableDatabase
        return db.rawQuery(
            "SELECT id, name, amount, currency, period, category_id, category_ids, start_date, end_date, created_at FROM budgets ORDER BY amount DESC, created_at ASC",
            null
        ).use { c ->
            buildList {
                while (c.moveToNext()) add(mapBudget(c))
            }
        }
    }

    fun effectiveDateRange(budget: Budget, today: LocalDate = LocalDate.now()): Pair<String, String> =
        when (budget.period) {
            BudgetPeriod.MONTHLY -> {
                val ym = YearMonth.from(today)
                ym.atDay(1).toString() to ym.atEndOfMonth().toString()
            }
            BudgetPeriod.WEEKLY -> {
                val start = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                start.toString() to start.plusDays(6).toString()
            }
            BudgetPeriod.YEARLY -> {
                LocalDate.of(today.year, 1, 1).toString() to LocalDate.of(today.year, 12, 31).toString()
            }
            BudgetPeriod.ONE_TIME -> budget.startDate to budget.endDate
        }

    fun listBudgetsWithProgress(
        baseCurrency: String? = null,
        today: LocalDate = LocalDate.now()
    ): List<BudgetWithProgress> {
        val db = dbHelper.readableDatabase
        val budgets = listBudgets().map { b ->
            val (effStart, effEnd) = effectiveDateRange(b, today)
            if (effStart != b.startDate || effEnd != b.endDate) {
                b.copy(startDate = effStart, endDate = effEnd)
            } else {
                b
            }
        }
        val targetCurr = baseCurrency ?: db.rawQuery(
            "SELECT value FROM settings WHERE key = 'base_currency'",
            null
        ).use { c -> if (c.moveToFirst()) c.getString(0) else "BDT" }

        val catMap = mutableMapOf<String, Triple<String, String, String>>()
        db.rawQuery("SELECT id, name, color, icon FROM categories", null).use { c ->
            while (c.moveToNext()) {
                catMap[c.getString(0)] = Triple(c.getString(1), c.getString(2), c.getString(3))
            }
        }

        val minStart = budgets.minOfOrNull { it.startDate } ?: return emptyList()
        val maxEnd = budgets.maxOfOrNull { it.endDate } ?: return emptyList()

        data class ExpenseRow(val amount: Double, val currency: String, val categoryId: String?, val date: String)
        val expenses = db.rawQuery(
            """
            SELECT t.amount, COALESCE(a.currency, t.currency) AS eff_currency, t.category_id, t.date
            FROM transactions t
            LEFT JOIN accounts a ON t.account_id = a.id
            WHERE t.type = 'expense' AND t.date >= ? AND t.date <= ?
            """.trimIndent(),
            arrayOf(minStart, maxEnd)
        ).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(
                        ExpenseRow(
                            amount = c.getDouble(0),
                            currency = c.getString(1),
                            categoryId = if (c.isNull(2)) null else c.getString(2),
                            date = c.getString(3)
                        )
                    )
                }
            }
        }

        return budgets.map { budget ->
            val targetIds = when {
                budget.categoryIds.isNotEmpty() -> budget.categoryIds
                budget.categoryId != null -> listOf(budget.categoryId)
                else -> emptyList()
            }

            val (catName, catColor, catIcon) = when {
                budget.categoryIds.isNotEmpty() -> {
                    val names = budget.categoryIds.mapNotNull { catMap[it]?.first }
                    val firstInfo = budget.categoryIds.firstNotNullOfOrNull { catMap[it] }
                    Triple(
                        if (names.isEmpty()) "Selected Categories" else names.joinToString(", "),
                        firstInfo?.second ?: "#10B981",
                        firstInfo?.third ?: "Target"
                    )
                }
                budget.categoryId != null -> {
                    val info = catMap[budget.categoryId]
                    Triple(
                        info?.first ?: "Category",
                        info?.second ?: "#10B981",
                        info?.third ?: "Target"
                    )
                }
                else -> Triple("All Expenses", "#10B981", "Target")
            }

            val budgetCurr = budget.currency?.takeIf { it.isNotBlank() } ?: targetCurr
            var spent = 0.0
            for (exp in expenses) {
                if (exp.date >= budget.startDate && exp.date <= budget.endDate) {
                    val matches = targetIds.isEmpty() || (exp.categoryId != null && targetIds.contains(exp.categoryId))
                    if (matches) {
                        spent += CurrencyManager.convertCurrency(exp.amount, exp.currency, budgetCurr)
                    }
                }
            }

            spent = round(spent * 100.0) / 100.0
            val remaining = round((budget.amount - spent) * 100.0) / 100.0
            val pct = if (budget.amount > 0.0) round((spent / budget.amount) * 1000.0) / 10.0 else 0.0

            BudgetWithProgress(
                budget = budget,
                spent = spent,
                remaining = remaining,
                spentPercentage = pct,
                categoryName = catName,
                categoryColor = catColor,
                categoryIcon = catIcon
            )
        }
    }

    fun updateBudget(id: String, input: UpdateBudgetInput): Budget {
        val current = getBudget(id)
        val db = dbHelper.writableDatabase
        val newCatIds = input.categoryIds ?: current.categoryIds
        val newCatId = when {
            input.updateCategoryId -> input.categoryId
            input.categoryIds != null -> newCatIds.firstOrNull()
            else -> current.categoryId
        }
        val cv = ContentValues().apply {
            put("name", input.name?.trim() ?: current.name)
            put("amount", input.amount ?: current.amount)
            put("currency", input.currency?.takeIf { it.isNotBlank() } ?: current.currency)
            put("period", (input.period ?: current.period).dbValue)
            put("category_id", newCatId)
            put("category_ids", Json.encodeToString(newCatIds))
            put("start_date", input.startDate ?: current.startDate)
            put("end_date", input.endDate ?: current.endDate)
        }
        db.update("budgets", cv, "id = ?", arrayOf(id))
        return getBudget(id)
    }

    fun deleteBudget(id: String) {
        val db = dbHelper.writableDatabase
        val rows = db.delete("budgets", "id = ?", arrayOf(id))
        if (rows == 0) throw NoSuchElementException("Budget not found: $id")
    }
}
