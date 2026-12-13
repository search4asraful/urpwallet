package io.github.search4asraful.urpwallet.data.repository

import android.content.ContentValues
import android.database.Cursor
import io.github.search4asraful.urpwallet.data.db.WalletDbHelper
import io.github.search4asraful.urpwallet.data.model.Account
import io.github.search4asraful.urpwallet.data.model.AccountType
import io.github.search4asraful.urpwallet.data.model.CreateAccountInput
import io.github.search4asraful.urpwallet.data.model.UpdateAccountInput
import io.github.search4asraful.urpwallet.logic.CurrencyManager
import java.time.Instant
import java.util.UUID

class AccountRepository(private val dbHelper: WalletDbHelper) {

    fun mapAccount(c: Cursor): Account = Account(
        id = c.getString(c.getColumnIndexOrThrow("id")),
        name = c.getString(c.getColumnIndexOrThrow("name")),
        accountType = AccountType.fromDb(c.getString(c.getColumnIndexOrThrow("type"))),
        currency = c.getString(c.getColumnIndexOrThrow("currency")),
        balance = c.getDouble(c.getColumnIndexOrThrow("balance")),
        initialBalance = c.getDouble(c.getColumnIndexOrThrow("initial_balance")),
        color = c.getString(c.getColumnIndexOrThrow("color")),
        icon = c.getString(c.getColumnIndexOrThrow("icon")),
        isArchived = c.getInt(c.getColumnIndexOrThrow("is_archived")) != 0,
        createdAt = c.getString(c.getColumnIndexOrThrow("created_at")),
        updatedAt = c.getString(c.getColumnIndexOrThrow("updated_at"))
    )

    fun createAccount(input: CreateAccountInput): Account {
        require(input.name.isNotBlank()) { "Account name cannot be empty" }
        val db = dbHelper.writableDatabase
        val id = input.id ?: "acc_${UUID.randomUUID().toString().take(8)}"
        val now = Instant.now().toString()
        val initialBal = CurrencyManager.roundToTwoDecimals(input.initialBalance ?: input.balance ?: 0.0)
        val currentBal = CurrencyManager.roundToTwoDecimals(input.balance ?: input.initialBalance ?: 0.0)
        val cv = ContentValues().apply {
            put("id", id)
            put("name", input.name.trim())
            put("type", input.accountType.dbValue)
            put("currency", input.currency ?: "BDT")
            put("balance", currentBal)
            put("initial_balance", initialBal)
            put("color", input.color ?: "#10B981")
            put("icon", input.icon ?: "Wallet")
            put("is_archived", 0)
            put("created_at", now)
            put("updated_at", now)
        }
        db.insertOrThrow("accounts", null, cv)
        return getAccount(id)
    }

    fun getAccount(id: String): Account {
        val db = dbHelper.readableDatabase
        return db.rawQuery(
            "SELECT id, name, type, currency, balance, initial_balance, color, icon, is_archived, created_at, updated_at FROM accounts WHERE id = ?",
            arrayOf(id)
        ).use { c ->
            if (!c.moveToFirst()) throw NoSuchElementException("Account not found: $id")
            mapAccount(c)
        }
    }

    fun listAccounts(includeArchived: Boolean = false): List<Account> {
        val db = dbHelper.readableDatabase
        val sql = if (includeArchived) {
            "SELECT id, name, type, currency, balance, initial_balance, color, icon, is_archived, created_at, updated_at FROM accounts ORDER BY is_archived ASC, name ASC"
        } else {
            "SELECT id, name, type, currency, balance, initial_balance, color, icon, is_archived, created_at, updated_at FROM accounts WHERE is_archived = 0 ORDER BY name ASC"
        }
        return db.rawQuery(sql, null).use { c ->
            buildList {
                while (c.moveToNext()) add(mapAccount(c))
            }
        }
    }

    fun updateAccount(id: String, input: UpdateAccountInput): Account {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            val current = getAccount(id)
            val (newInitial, newBalance) = when {
                input.initialBalance != null && input.balance == null -> {
                    val delta = calculateTransactionDelta(db, id)
                    val init = CurrencyManager.roundToTwoDecimals(input.initialBalance)
                    init to CurrencyManager.roundToTwoDecimals(init + delta)
                }
                input.balance != null && input.initialBalance == null -> {
                    val delta = calculateTransactionDelta(db, id)
                    val bal = CurrencyManager.roundToTwoDecimals(input.balance)
                    CurrencyManager.roundToTwoDecimals(bal - delta) to bal
                }
                else -> {
                    CurrencyManager.roundToTwoDecimals(input.initialBalance ?: current.initialBalance) to
                        CurrencyManager.roundToTwoDecimals(input.balance ?: current.balance)
                }
            }
            val now = Instant.now().toString()
            val cv = ContentValues().apply {
                put("name", input.name?.trim() ?: current.name)
                put("type", (input.accountType ?: current.accountType).dbValue)
                put("currency", input.currency ?: current.currency)
                put("balance", newBalance)
                put("initial_balance", newInitial)
                put("color", input.color ?: current.color)
                put("icon", input.icon ?: current.icon)
                put("is_archived", if (input.isArchived ?: current.isArchived) 1 else 0)
                put("updated_at", now)
            }
            db.update("accounts", cv, "id = ?", arrayOf(id))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return getAccount(id)
    }

    fun deleteAccount(id: String) {
        val db = dbHelper.writableDatabase
        val rows = db.delete("accounts", "id = ?", arrayOf(id))
        if (rows == 0) throw NoSuchElementException("Account not found: $id")
    }

    private fun calculateTransactionDelta(db: android.database.sqlite.SQLiteDatabase, id: String): Double {
        return db.rawQuery(
            """
            SELECT
                COALESCE(SUM(CASE
                    WHEN type = 'income' AND account_id = ? THEN amount
                    WHEN type = 'expense' AND account_id = ? THEN -amount
                    WHEN type = 'transfer' AND account_id = ? THEN -amount
                    ELSE 0.0
                END), 0.0)
                +
                COALESCE(SUM(CASE
                    WHEN type = 'transfer' AND to_account_id = ? THEN amount
                    ELSE 0.0
                END), 0.0)
            FROM transactions
            WHERE account_id = ? OR to_account_id = ?
            """.trimIndent(),
            arrayOf(id, id, id, id, id, id)
        ).use { c ->
            if (c.moveToFirst()) c.getDouble(0) else 0.0
        }
    }

    /**
     * Recalculates and updates the account's current balance from its initial_balance
     * plus the net effect of all transactions involving this account.
     */
    fun recalculateBalance(id: String, initialBalance: Double? = null): Account {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            val account = getAccount(id)
            val effectiveInitial = CurrencyManager.roundToTwoDecimals(initialBalance ?: account.initialBalance)
            val txDelta = calculateTransactionDelta(db, id)

            val newBalance = CurrencyManager.roundToTwoDecimals(effectiveInitial + txDelta)
            val now = Instant.now().toString()
            val cv = ContentValues().apply {
                if (initialBalance != null) {
                    put("initial_balance", effectiveInitial)
                }
                put("balance", newBalance)
                put("updated_at", now)
            }
            db.update("accounts", cv, "id = ?", arrayOf(id))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return getAccount(id)
    }
}
