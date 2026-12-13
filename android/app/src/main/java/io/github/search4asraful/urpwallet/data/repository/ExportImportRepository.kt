package io.github.search4asraful.urpwallet.data.repository

import android.content.ContentValues
import io.github.search4asraful.urpwallet.data.db.WalletDbHelper
import io.github.search4asraful.urpwallet.data.model.FullBackupData
import io.github.search4asraful.urpwallet.data.model.Transaction
import io.github.search4asraful.urpwallet.data.model.TransactionFilter
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.time.Instant
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class ExportImportRepository(
    private val dbHelper: WalletDbHelper,
    private val accountRepo: AccountRepository,
    private val categoryRepo: CategoryRepository,
    private val transactionRepo: TransactionRepository,
    private val budgetRepo: BudgetRepository,
    private val billRepo: BillRepository,
    private val debtRepo: DebtRepository,
    private val settingsRepo: SettingsRepository,
    private val tagRepo: TagRepository = TagRepository(dbHelper),
    private val goalRepo: GoalRepository = GoalRepository(dbHelper),
    private val shoppingRepo: ShoppingRepository = ShoppingRepository(dbHelper)
) {
    @OptIn(ExperimentalSerializationApi::class)
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
        allowTrailingComma = true
    }

    fun exportFullBackup(): FullBackupData {
        val db = dbHelper.readableDatabase
        val accounts = accountRepo.listAccounts(includeArchived = true)
        val categories = categoryRepo.listCategories(null)
        val tags = tagRepo.listTags(null)

        val transactions = db.rawQuery(
            """
            SELECT id, account_id, to_account_id, category_id, type, amount, currency,
                   date, time, payee, note, status, payment_type, warranty_in_month, tag_ids,
                   debt_id, debt_role, created_at
            FROM transactions ORDER BY date DESC, time DESC, created_at DESC
            """.trimIndent(),
            null
        ).use { c ->
            buildList<Transaction> {
                while (c.moveToNext()) add(transactionRepo.mapTransaction(c))
            }
        }

        val budgets = budgetRepo.listBudgets()
        val bills = billRepo.listBills(activeOnly = false).map { it.bill }
        val debts = debtRepo.listDebts(activeOnly = false)
        val goals = goalRepo.listGoals(null)
        val shoppingList = shoppingRepo.listItems()
        val settings = settingsRepo.getAllSettings().filterNot { isExcludedSettingKey(it.first) }

        return FullBackupData(
            exportedAt = Instant.now().toString(),
            accounts = accounts,
            categories = categories,
            transactions = transactions,
            tags = tags,
            budgets = budgets,
            billsSubscriptions = bills,
            debts = debts,
            goals = goals,
            shoppingList = shoppingList,
            settings = settings
        )
    }

    fun exportFullBackupJson(): String = json.encodeToString(exportFullBackup())

    fun importFullBackupJson(rawJson: String) {
        val backup = json.decodeFromString<FullBackupData>(rawJson)
        importFullBackup(backup)
    }

    fun importFullBackup(backup: FullBackupData) {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            db.execSQL("DELETE FROM transactions")
            db.execSQL("DELETE FROM tags")
            db.execSQL("DELETE FROM budgets")
            db.execSQL("DELETE FROM bills_subscriptions")
            db.execSQL("DELETE FROM debts")
            db.execSQL("DELETE FROM goals")
            db.execSQL("DELETE FROM shopping_items")
            db.execSQL("DELETE FROM accounts")
            db.execSQL("DELETE FROM categories")

            backup.categories.forEach { c ->
                val cv = ContentValues().apply {
                    put("id", c.id)
                    put("name", c.name)
                    put("type", c.categoryType.dbValue)
                    put("icon", c.icon)
                    put("color", c.color)
                    put("parent_id", c.parentId)
                    put("created_at", c.createdAt)
                }
                db.insertOrThrow("categories", null, cv)
            }

            backup.accounts.forEach { a ->
                val cv = ContentValues().apply {
                    put("id", a.id)
                    put("name", a.name)
                    put("type", a.accountType.dbValue)
                    put("currency", a.currency)
                    put("balance", a.balance)
                    put("initial_balance", a.initialBalance)
                    put("color", a.color)
                    put("icon", a.icon)
                    put("is_archived", if (a.isArchived) 1 else 0)
                    put("created_at", a.createdAt)
                    put("updated_at", a.updatedAt)
                }
                db.insertOrThrow("accounts", null, cv)
            }

            backup.transactions.forEach { t ->
                val cv = ContentValues().apply {
                    put("id", t.id)
                    put("account_id", t.accountId)
                    put("to_account_id", t.toAccountId)
                    put("category_id", t.categoryId)
                    put("type", t.txType.dbValue)
                    put("amount", t.amount)
                    put("currency", t.currency)
                    put("date", t.date)
                    put("time", t.time)
                    put("payee", t.payee)
                    put("note", t.note)
                    put("status", t.status.dbValue)
                    put("payment_type", t.paymentType.dbValue)
                    put("warranty_in_month", t.warrantyInMonth.coerceAtLeast(0))
                    put("tag_ids", Json.encodeToString(t.tagIds))
                    put("debt_id", t.debtId)
                    put("debt_role", t.debtRole)
                    put("created_at", t.createdAt)
                }
                db.insertOrThrow("transactions", null, cv)
            }

            backup.tags.forEach { tag ->
                val cv = ContentValues().apply {
                    put("id", tag.id)
                    put("name", tag.name)
                    put("color", tag.color)
                    put("note", tag.note)
                    put("status", tag.status.dbValue)
                    put("created_at", tag.createdAt)
                }
                db.insertOrThrow("tags", null, cv)
            }

            backup.budgets.forEach { b ->
                val cv = ContentValues().apply {
                    put("id", b.id)
                    put("name", b.name)
                    put("amount", b.amount)
                    put("currency", b.currency)
                    put("period", b.period.dbValue)
                    put("category_id", b.categoryId)
                    put("category_ids", Json.encodeToString(b.categoryIds))
                    put("start_date", b.startDate)
                    put("end_date", b.endDate)
                    put("created_at", b.createdAt)
                }
                db.insertOrThrow("budgets", null, cv)
            }

            backup.billsSubscriptions.forEach { b ->
                val cv = ContentValues().apply {
                    put("id", b.id)
                    put("name", b.name)
                    put("amount", b.amount)
                    put("currency", b.currency)
                    put("type", b.billType.dbValue)
                    put("account_id", b.accountId)
                    put("category_id", b.categoryId)
                    put("payee", b.payee)
                    put("frequency", b.frequency.dbValue)
                    put("next_date", b.nextDate)
                    put("next_time", b.nextTime)
                    put("auto_record", if (b.autoRecord) 1 else 0)
                    put("is_active", if (b.isActive) 1 else 0)
                    put("tag_ids", Json.encodeToString(b.tagIds))
                    put("created_at", b.createdAt)
                }
                db.insertOrThrow("bills_subscriptions", null, cv)
            }

            backup.debts.forEach { d ->
                val cv = ContentValues().apply {
                    put("id", d.id)
                    put("type", d.debtType.dbValue)
                    put("person_name", d.personName)
                    put("amount", d.amount)
                    put("currency", d.currency)
                    put("account_id", d.accountId)
                    put("settled_amount", d.settledAmount)
                    put("due_date", d.dueDate)
                    put("notes", d.notes)
                    put("status", d.status.dbValue)
                    put("created_at", d.createdAt)
                }
                db.insertOrThrow("debts", null, cv)
            }

            backup.goals.forEach { g ->
                val cv = ContentValues().apply {
                    put("id", g.id)
                    put("name", g.name)
                    put("target_amount", g.targetAmount)
                    put("current_amount", g.currentAmount)
                    put("currency", g.currency)
                    put("deadline", g.deadline)
                    put("color", g.color)
                    put("icon", g.icon)
                    put("note", g.note)
                    put("status", g.status.dbValue)
                    put("created_at", g.createdAt)
                    put("updated_at", g.updatedAt)
                }
                db.insertOrThrow("goals", null, cv)
            }

            backup.shoppingList.forEach { s ->
                val cv = ContentValues().apply {
                    put("id", s.id)
                    put("title", s.title)
                    put("quantity", s.quantity)
                    if (s.estimatedPrice != null) put("estimated_price", s.estimatedPrice) else putNull("estimated_price")
                    put("currency", s.currency)
                    put("category", s.category)
                    put("note", s.note)
                    put("is_checked", if (s.isChecked) 1 else 0)
                    put("priority", s.priority.dbValue)
                    put("created_at", s.createdAt)
                    put("updated_at", s.updatedAt)
                }
                db.insertOrThrow("shopping_items", null, cv)
            }

            backup.settings.filterNot { isExcludedSettingKey(it.first) }.forEach { (k, v) ->
                val cv = ContentValues().apply {
                    put("key", k)
                    put("value", v)
                }
                db.insertWithOnConflict("settings", null, cv, android.database.sqlite.SQLiteDatabase.CONFLICT_REPLACE)
            }

            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun exportTransactionsCsv(): String {
        val transactions = transactionRepo.listTransactions(TransactionFilter(limit = 1_000_000))
        val sb = StringBuilder()
        sb.appendLine("id,date,time,type,amount,currency,account,to_account,category,payee,note,payment_type,status")
        for (item in transactions) {
            val tx = item.transaction
            val fields = listOf(
                tx.id,
                tx.date,
                tx.time ?: "",
                tx.txType.dbValue,
                tx.amount.toString(),
                tx.currency,
                item.accountName ?: tx.accountId,
                item.toAccountName ?: "",
                item.categoryName ?: "",
                tx.payee ?: "",
                tx.note ?: "",
                tx.paymentType.dbValue,
                tx.status.dbValue
            )
            sb.appendLine(fields.joinToString(",") { escapeCsv(it) })
        }
        return sb.toString()
    }

    /**
     * Generates a valid Office Open XML (.xlsx) workbook containing all transactions.
     */
    fun exportTransactionsXlsx(): ByteArray {
        val transactions = transactionRepo.listTransactions(TransactionFilter(limit = 1_000_000))
        val headers = listOf(
            "id", "date", "time", "type", "amount", "currency",
            "account", "to_account", "category", "payee", "note", "payment_type", "status"
        )

        val sheetXml = StringBuilder()
        sheetXml.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sheetXml.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">""")
        sheetXml.append("<sheetData>")

        // Header row (row 1, bold style s="1")
        sheetXml.append("""<row r="1">""")
        headers.forEachIndexed { colIdx, h ->
            val ref = "${colRef(colIdx)}1"
            sheetXml.append("""<c r="$ref" s="1" t="inlineStr"><is><t xml:space="preserve">${escapeXml(h)}</t></is></c>""")
        }
        sheetXml.append("</row>")

        // Data rows
        transactions.forEachIndexed { idx, item ->
            val rowNum = idx + 2
            val tx = item.transaction
            sheetXml.append("""<row r="$rowNum">""")
            val safeAmount = if (tx.amount.isFinite()) tx.amount else 0.0
            val cells: List<Pair<Boolean, String>> = listOf(
                false to tx.id,
                false to tx.date,
                false to (tx.time ?: ""),
                false to tx.txType.dbValue,
                true to safeAmount.toString(),
                false to tx.currency,
                false to (item.accountName ?: tx.accountId),
                false to (item.toAccountName ?: ""),
                false to (item.categoryName ?: ""),
                false to (tx.payee ?: ""),
                false to (tx.note ?: ""),
                false to tx.paymentType.dbValue,
                false to tx.status.dbValue
            )
            cells.forEachIndexed { colIdx, (isNumeric, value) ->
                val ref = "${colRef(colIdx)}$rowNum"
                if (isNumeric) {
                    sheetXml.append("""<c r="$ref" t="n"><v>$value</v></c>""")
                } else {
                    sheetXml.append("""<c r="$ref" t="inlineStr"><is><t xml:space="preserve">${escapeXml(value)}</t></is></c>""")
                }
            }
            sheetXml.append("</row>")
        }
        sheetXml.append("</sheetData></worksheet>")

        val contentTypesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
</Types>""".trimIndent()

        val rootRelsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>""".trimIndent()

        val workbookRelsXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>""".trimIndent()

        val workbookXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="Transactions" sheetId="1" r:id="rId1"/>
  </sheets>
</workbook>""".trimIndent()

        val stylesXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="2">
    <font><sz val="11"/><name val="Calibri"/></font>
    <font><b/><sz val="11"/><name val="Calibri"/></font>
  </fonts>
  <fills count="2">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
  </fills>
  <borders count="1">
    <border><left/><right/><top/><bottom/><diagonal/></border>
  </borders>
  <cellStyleXfs count="1">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
  </cellStyleXfs>
  <cellXfs count="2">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0" applyFont="1"/>
  </cellXfs>
</styleSheet>""".trimIndent()

        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            fun putEntry(name: String, content: String) {
                zos.putNextEntry(ZipEntry(name))
                zos.write(content.toByteArray(Charsets.UTF_8))
                zos.closeEntry()
            }
            putEntry("[Content_Types].xml", contentTypesXml)
            putEntry("_rels/.rels", rootRelsXml)
            putEntry("xl/_rels/workbook.xml.rels", workbookRelsXml)
            putEntry("xl/workbook.xml", workbookXml)
            putEntry("xl/styles.xml", stylesXml)
            putEntry("xl/worksheets/sheet1.xml", sheetXml.toString())
        }
        return baos.toByteArray()
    }

    private fun colRef(index: Int): String {
        var n = index + 1
        val sb = StringBuilder()
        while (n > 0) {
            val rem = (n - 1) % 26
            sb.append(('A'.code + rem).toChar())
            n = (n - 1) / 26
        }
        return sb.reverse().toString()
    }

    fun exportTransactionsXls(): String {
        val transactions = transactionRepo.listTransactions(TransactionFilter(limit = 1_000_000))
        val headers = listOf(
            "id", "date", "time", "type", "amount", "currency",
            "account", "to_account", "category", "payee", "note", "payment_type", "status"
        )
        val sb = StringBuilder()
        sb.appendLine("""<?xml version="1.0" encoding="UTF-8"?>""")
        sb.appendLine("""<?mso-application progid="Excel.Sheet"?>""")
        sb.appendLine("""<Workbook xmlns="urn:schemas-microsoft-com:office:spreadsheet" xmlns:ss="urn:schemas-microsoft-com:office:spreadsheet">""")
        sb.appendLine("""<Worksheet ss:Name="Transactions"><Table>""")
        sb.append("<Row>")
        headers.forEach { h -> sb.append("""<Cell><Data ss:Type="String">${escapeXml(h)}</Data></Cell>""") }
        sb.appendLine("</Row>")
        for (item in transactions) {
            val tx = item.transaction
            sb.append("<Row>")
            val cells: List<Pair<String, String>> = listOf(
                "String" to tx.id,
                "String" to tx.date,
                "String" to (tx.time ?: ""),
                "String" to tx.txType.dbValue,
                "Number" to tx.amount.toString(),
                "String" to tx.currency,
                "String" to (item.accountName ?: tx.accountId),
                "String" to (item.toAccountName ?: ""),
                "String" to (item.categoryName ?: ""),
                "String" to (tx.payee ?: ""),
                "String" to (tx.note ?: ""),
                "String" to tx.paymentType.dbValue,
                "String" to tx.status.dbValue
            )
            cells.forEach { (type, value) ->
                sb.append("""<Cell><Data ss:Type="$type">${escapeXml(value)}</Data></Cell>""")
            }
            sb.appendLine("</Row>")
        }
        sb.appendLine("</Table></Worksheet></Workbook>")
        return sb.toString()
    }

    private fun isExcludedSettingKey(key: String): Boolean =
        key.startsWith("gdrive_") || key.startsWith(io.github.search4asraful.urpwallet.sync.GDriveCredentialVault.VAULT_KEY_PREFIX)

    private fun escapeCsv(value: String): String {
        return if (value.contains(',') || value.contains('"') || value.contains('\n')) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    private fun escapeXml(value: String): String {
        val sb = StringBuilder(value.length)
        for (ch in value) {
            when (ch) {
                '&' -> sb.append("&amp;")
                '<' -> sb.append("&lt;")
                '>' -> sb.append("&gt;")
                '"' -> sb.append("&quot;")
                '\'' -> sb.append("&apos;")
                else -> {
                    val code = ch.code
                    val validXml = code == 0x9 || code == 0xA || code == 0xD ||
                        (code in 0x20..0xD7FF) || (code in 0xE000..0xFFFD)
                    if (validXml) sb.append(ch)
                }
            }
        }
        return sb.toString()
    }
}
