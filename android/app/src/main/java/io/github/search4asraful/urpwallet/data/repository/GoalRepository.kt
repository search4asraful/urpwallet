package io.github.search4asraful.urpwallet.data.repository

import android.content.ContentValues
import android.database.Cursor
import io.github.search4asraful.urpwallet.data.db.WalletDbHelper
import io.github.search4asraful.urpwallet.data.model.CreateGoalInput
import io.github.search4asraful.urpwallet.data.model.Goal
import io.github.search4asraful.urpwallet.data.model.GoalStatus
import io.github.search4asraful.urpwallet.data.model.UpdateGoalInput
import java.time.Instant
import java.util.UUID

class GoalRepository(private val dbHelper: WalletDbHelper) {

    fun mapGoal(c: Cursor): Goal {
        fun optStr(col: String): String? {
            val idx = c.getColumnIndex(col)
            return if (idx < 0 || c.isNull(idx)) null else c.getString(idx)?.takeIf { it.isNotBlank() }
        }
        return Goal(
            id = c.getString(c.getColumnIndexOrThrow("id")),
            name = c.getString(c.getColumnIndexOrThrow("name")),
            targetAmount = c.getDouble(c.getColumnIndexOrThrow("target_amount")),
            currentAmount = c.getDouble(c.getColumnIndexOrThrow("current_amount")),
            currency = optStr("currency"),
            deadline = optStr("deadline"),
            color = optStr("color") ?: "#10B981",
            icon = optStr("icon") ?: "Flag",
            note = optStr("note"),
            status = GoalStatus.fromDb(c.getString(c.getColumnIndexOrThrow("status"))),
            createdAt = c.getString(c.getColumnIndexOrThrow("created_at")),
            updatedAt = c.getString(c.getColumnIndexOrThrow("updated_at"))
        )
    }

    fun listGoals(status: GoalStatus? = null): List<Goal> {
        val db = dbHelper.readableDatabase
        val sql = if (status != null) {
            "SELECT id, name, target_amount, current_amount, currency, deadline, color, icon, note, status, created_at, updated_at FROM goals WHERE status = ? ORDER BY created_at DESC"
        } else {
            "SELECT id, name, target_amount, current_amount, currency, deadline, color, icon, note, status, created_at, updated_at FROM goals ORDER BY CASE status WHEN 'active' THEN 0 WHEN 'paused' THEN 1 ELSE 2 END, created_at DESC"
        }
        val args = status?.let { arrayOf(it.dbValue) }
        return db.rawQuery(sql, args).use { c ->
            buildList {
                while (c.moveToNext()) add(mapGoal(c))
            }
        }
    }

    fun getGoal(id: String): Goal {
        val db = dbHelper.readableDatabase
        return db.rawQuery(
            "SELECT id, name, target_amount, current_amount, currency, deadline, color, icon, note, status, created_at, updated_at FROM goals WHERE id = ?",
            arrayOf(id)
        ).use { c ->
            if (!c.moveToFirst()) throw NoSuchElementException("Goal not found: $id")
            mapGoal(c)
        }
    }

    fun createGoal(input: CreateGoalInput): Goal {
        require(input.name.isNotBlank()) { "Goal name cannot be empty" }
        require(input.targetAmount > 0.0) { "Target amount must be greater than zero" }
        require(input.currentAmount >= 0.0) { "Current amount cannot be negative" }
        val db = dbHelper.writableDatabase
        val id = input.id ?: "goal_${UUID.randomUUID().toString().take(8)}"
        val now = Instant.now().toString()
        val resolvedStatus = if (input.currentAmount >= input.targetAmount) GoalStatus.COMPLETED else input.status
        val cv = ContentValues().apply {
            put("id", id)
            put("name", input.name.trim())
            put("target_amount", input.targetAmount)
            put("current_amount", input.currentAmount)
            put("currency", input.currency?.takeIf { it.isNotBlank() })
            put("deadline", input.deadline?.takeIf { it.isNotBlank() })
            put("color", input.color?.takeIf { it.isNotBlank() } ?: "#10B981")
            put("icon", input.icon?.takeIf { it.isNotBlank() } ?: "Flag")
            put("note", input.note?.trim()?.takeIf { it.isNotEmpty() })
            put("status", resolvedStatus.dbValue)
            put("created_at", now)
            put("updated_at", now)
        }
        db.insertOrThrow("goals", null, cv)
        return getGoal(id)
    }

    fun updateGoal(id: String, input: UpdateGoalInput): Goal {
        val old = getGoal(id)
        val newName = (input.name ?: old.name).trim()
        require(newName.isNotEmpty()) { "Goal name cannot be empty" }
        val newTarget = input.targetAmount ?: old.targetAmount
        require(newTarget > 0.0) { "Target amount must be greater than zero" }
        val newCurrent = (input.currentAmount ?: old.currentAmount).coerceAtLeast(0.0)
        val resolvedStatus = input.status ?: if (newCurrent >= newTarget) GoalStatus.COMPLETED else old.status
        val now = Instant.now().toString()

        val db = dbHelper.writableDatabase
        val cv = ContentValues().apply {
            put("name", newName)
            put("target_amount", newTarget)
            put("current_amount", newCurrent)
            put("currency", if (input.updateCurrency) input.currency?.takeIf { it.isNotBlank() } else old.currency)
            put("deadline", if (input.updateDeadline) input.deadline?.takeIf { it.isNotBlank() } else old.deadline)
            put("color", input.color?.takeIf { it.isNotBlank() } ?: old.color)
            put("icon", input.icon?.takeIf { it.isNotBlank() } ?: old.icon)
            put("note", if (input.updateNote) input.note?.trim()?.takeIf { it.isNotEmpty() } else old.note)
            put("status", resolvedStatus.dbValue)
            put("updated_at", now)
        }
        db.update("goals", cv, "id = ?", arrayOf(id))
        return getGoal(id)
    }

    fun addContribution(id: String, amount: Double): Goal {
        require(amount > 0.0) { "Contribution amount must be greater than zero" }
        val old = getGoal(id)
        val newCurrent = old.currentAmount + amount
        val newStatus = if (newCurrent >= old.targetAmount) GoalStatus.COMPLETED else GoalStatus.ACTIVE
        return updateGoal(id, UpdateGoalInput(currentAmount = newCurrent, status = newStatus))
    }

    fun deleteGoal(id: String) {
        val db = dbHelper.writableDatabase
        val rows = db.delete("goals", "id = ?", arrayOf(id))
        if (rows == 0) throw NoSuchElementException("Goal not found: $id")
    }
}
