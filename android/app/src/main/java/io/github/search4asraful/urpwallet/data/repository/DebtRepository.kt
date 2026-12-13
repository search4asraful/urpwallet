package io.github.search4asraful.urpwallet.data.repository

import android.content.ContentValues
import android.database.Cursor
import io.github.search4asraful.urpwallet.data.db.WalletDbHelper
import io.github.search4asraful.urpwallet.data.model.CreateDebtInput
import io.github.search4asraful.urpwallet.data.model.CreateTransactionInput
import io.github.search4asraful.urpwallet.data.model.Debt
import io.github.search4asraful.urpwallet.data.model.DebtStatus
import io.github.search4asraful.urpwallet.data.model.DebtType
import io.github.search4asraful.urpwallet.data.model.TransactionType
import io.github.search4asraful.urpwallet.data.model.UpdateDebtInput
import io.github.search4asraful.urpwallet.logic.CurrencyManager
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.UUID

class DebtRepository(
    private val dbHelper: WalletDbHelper,
    private val transactionRepository: TransactionRepository
) {

    fun mapDebt(c: Cursor): Debt {
        val dueIdx = c.getColumnIndexOrThrow("due_date")
        val notesIdx = c.getColumnIndexOrThrow("notes")
        val currIdx = c.getColumnIndex("currency")
        val accIdx = c.getColumnIndex("account_id")
        return Debt(
            id = c.getString(c.getColumnIndexOrThrow("id")),
            debtType = DebtType.fromDb(c.getString(c.getColumnIndexOrThrow("type"))),
            personName = c.getString(c.getColumnIndexOrThrow("person_name")),
            amount = c.getDouble(c.getColumnIndexOrThrow("amount")),
            currency = if (currIdx < 0 || c.isNull(currIdx)) null else c.getString(currIdx)?.takeIf { it.isNotBlank() },
            accountId = if (accIdx < 0 || c.isNull(accIdx)) null else c.getString(accIdx)?.takeIf { it.isNotBlank() },
            settledAmount = c.getDouble(c.getColumnIndexOrThrow("settled_amount")),
            dueDate = if (c.isNull(dueIdx)) null else c.getString(dueIdx),
            notes = if (c.isNull(notesIdx)) null else c.getString(notesIdx),
            status = DebtStatus.fromDb(c.getString(c.getColumnIndexOrThrow("status"))),
            createdAt = c.getString(c.getColumnIndexOrThrow("created_at"))
        )
    }

    fun createDebt(input: CreateDebtInput): Debt {
        require(input.personName.isNotBlank()) { "Person name cannot be empty" }
        require(input.amount > 0.0) { "Debt amount must be greater than zero" }
        val db = dbHelper.writableDatabase
        val id = input.id ?: "d_${UUID.randomUUID().toString().take(8)}"
        val now = Instant.now().toString()
        val status = if (input.settledAmount >= input.amount) DebtStatus.SETTLED else DebtStatus.ACTIVE
        val attachedAccountId = input.accountId?.takeIf { it.isNotBlank() }

        db.beginTransaction()
        try {
            val cv = ContentValues().apply {
                put("id", id)
                put("type", input.debtType.dbValue)
                put("person_name", input.personName.trim())
                put("amount", input.amount)
                put("currency", input.currency?.takeIf { it.isNotBlank() })
                put("account_id", attachedAccountId)
                put("settled_amount", input.settledAmount)
                put("due_date", input.dueDate)
                put("notes", input.notes)
                put("status", status.dbValue)
                put("created_at", now)
            }
            db.insertOrThrow("debts", null, cv)

            if (attachedAccountId != null) {
                val accCurrency = db.rawQuery(
                    "SELECT currency FROM accounts WHERE id = ?",
                    arrayOf(attachedAccountId)
                ).use { c ->
                    if (!c.moveToFirst()) throw NoSuchElementException("Account not found: $attachedAccountId")
                    c.getString(0)
                }
                val debtCurr = input.currency?.takeIf { it.isNotBlank() } ?: accCurrency
                val txAmount = if (debtCurr != accCurrency) {
                    CurrencyManager.convertCurrency(input.amount, debtCurr, accCurrency)
                } else {
                    input.amount
                }
                val isLent = input.debtType == DebtType.LOAN_OWED_TO_ME
                val txType = if (isLent) TransactionType.EXPENSE else TransactionType.INCOME
                val notePrefix = if (isLent) "Loan lent to" else "Loan borrowed from"
                val nowDate = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
                val nowTime = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))

                transactionRepository.createTransaction(
                    CreateTransactionInput(
                        accountId = attachedAccountId,
                        txType = txType,
                        amount = txAmount,
                        currency = accCurrency,
                        date = nowDate,
                        time = nowTime,
                        payee = input.personName.trim(),
                        note = "$notePrefix ${input.personName.trim()}",
                        debtId = id,
                        debtRole = "principal"
                    )
                )
            }

            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return getDebt(id)
    }

    fun getDebt(id: String): Debt {
        val db = dbHelper.readableDatabase
        return db.rawQuery(
            "SELECT id, type, person_name, amount, currency, account_id, settled_amount, due_date, notes, status, created_at FROM debts WHERE id = ?",
            arrayOf(id)
        ).use { c ->
            if (!c.moveToFirst()) throw NoSuchElementException("Debt not found: $id")
            mapDebt(c)
        }
    }

    fun listDebts(activeOnly: Boolean = false): List<Debt> {
        val db = dbHelper.readableDatabase
        val sql = if (activeOnly) {
            "SELECT id, type, person_name, amount, currency, account_id, settled_amount, due_date, notes, status, created_at FROM debts WHERE status = 'active' ORDER BY due_date ASC, created_at DESC"
        } else {
            "SELECT id, type, person_name, amount, currency, account_id, settled_amount, due_date, notes, status, created_at FROM debts ORDER BY status ASC, due_date ASC, created_at DESC"
        }
        return db.rawQuery(sql, null).use { c ->
            buildList {
                while (c.moveToNext()) add(mapDebt(c))
            }
        }
    }

    fun updateDebt(id: String, input: UpdateDebtInput): Debt {
        val current = getDebt(id)
        val db = dbHelper.writableDatabase
        val newAmount = input.amount ?: current.amount
        val newSettled = input.settledAmount ?: current.settledAmount
        val newStatus = input.status ?: if (newSettled >= newAmount) DebtStatus.SETTLED else DebtStatus.ACTIVE
        val cv = ContentValues().apply {
            put("type", (input.debtType ?: current.debtType).dbValue)
            put("person_name", input.personName?.trim() ?: current.personName)
            put("amount", newAmount)
            put("currency", input.currency?.takeIf { it.isNotBlank() } ?: current.currency)
            put("account_id", if (input.updateAccountId) input.accountId?.takeIf { it.isNotBlank() } else current.accountId)
            put("settled_amount", newSettled)
            put("due_date", if (input.updateDueDate) input.dueDate else current.dueDate)
            put("notes", if (input.updateNotes) input.notes else current.notes)
            put("status", newStatus.dbValue)
        }
        db.update("debts", cv, "id = ?", arrayOf(id))
        return getDebt(id)
    }

    fun deleteDebt(id: String) {
        val db = dbHelper.writableDatabase
        db.execSQL("UPDATE transactions SET debt_id = NULL, debt_role = NULL WHERE debt_id = ?", arrayOf(id))
        val rows = db.delete("debts", "id = ?", arrayOf(id))
        if (rows == 0) throw NoSuchElementException("Debt not found: $id")
    }

    fun recordDebtPayment(id: String, payAmount: Double, accountId: String?): Debt {
        require(payAmount > 0.0) { "Payment amount must be greater than zero" }
        val debt = getDebt(id)
        val newSettled = debt.settledAmount + payAmount
        val newStatus = if (newSettled >= debt.amount) DebtStatus.SETTLED else DebtStatus.ACTIVE

        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            db.execSQL(
                "UPDATE debts SET settled_amount = ?, status = ? WHERE id = ?",
                arrayOf(newSettled, newStatus.dbValue, id)
            )

            if (!accountId.isNullOrBlank()) {
                val accCurrency = db.rawQuery(
                    "SELECT currency FROM accounts WHERE id = ?",
                    arrayOf(accountId)
                ).use { c ->
                    if (!c.moveToFirst()) throw NoSuchElementException("Account not found: $accountId")
                    c.getString(0)
                }
                val debtCurr = debt.currency?.takeIf { it.isNotBlank() } ?: accCurrency
                val txAmount = if (debtCurr != accCurrency) {
                    CurrencyManager.convertCurrency(payAmount, debtCurr, accCurrency)
                } else {
                    payAmount
                }
                val isIncome = debt.debtType == DebtType.LOAN_OWED_TO_ME
                val txType = if (isIncome) TransactionType.INCOME else TransactionType.EXPENSE
                val action = if (isIncome) "Collected from" else "Paid to"
                val nowDate = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
                val nowTime = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))

                transactionRepository.createTransaction(
                    CreateTransactionInput(
                        accountId = accountId,
                        txType = txType,
                        amount = txAmount,
                        currency = accCurrency,
                        date = nowDate,
                        time = nowTime,
                        payee = debt.personName,
                        note = "Debt repayment ($action ${debt.personName})",
                        debtId = id,
                        debtRole = "repayment"
                    )
                )
            }

            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        return getDebt(id)
    }
}
