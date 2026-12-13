package io.github.search4asraful.urpwallet.data.repository

import android.content.ContentValues
import android.database.Cursor
import io.github.search4asraful.urpwallet.data.db.WalletDbHelper
import io.github.search4asraful.urpwallet.data.model.CreateShoppingItemInput
import io.github.search4asraful.urpwallet.data.model.ShoppingItem
import io.github.search4asraful.urpwallet.data.model.ShoppingPriority
import io.github.search4asraful.urpwallet.data.model.UpdateShoppingItemInput
import java.time.Instant
import java.util.UUID

class ShoppingRepository(private val dbHelper: WalletDbHelper) {

    fun mapItem(c: Cursor): ShoppingItem {
        fun optStr(col: String): String? {
            val idx = c.getColumnIndex(col)
            return if (idx < 0 || c.isNull(idx)) null else c.getString(idx)?.takeIf { it.isNotBlank() }
        }
        val priceIdx = c.getColumnIndex("estimated_price")
        val estPrice = if (priceIdx >= 0 && !c.isNull(priceIdx)) c.getDouble(priceIdx) else null
        return ShoppingItem(
            id = c.getString(c.getColumnIndexOrThrow("id")),
            title = c.getString(c.getColumnIndexOrThrow("title")),
            quantity = optStr("quantity"),
            estimatedPrice = estPrice,
            currency = optStr("currency"),
            category = optStr("category"),
            note = optStr("note"),
            isChecked = c.getInt(c.getColumnIndexOrThrow("is_checked")) != 0,
            priority = ShoppingPriority.fromDb(c.getString(c.getColumnIndexOrThrow("priority"))),
            createdAt = c.getString(c.getColumnIndexOrThrow("created_at")),
            updatedAt = c.getString(c.getColumnIndexOrThrow("updated_at"))
        )
    }

    fun listItems(): List<ShoppingItem> {
        val db = dbHelper.readableDatabase
        return db.rawQuery(
            """
            SELECT id, title, quantity, estimated_price, currency, category, note, is_checked, priority, created_at, updated_at
            FROM shopping_items
            ORDER BY is_checked ASC,
                     CASE priority WHEN 'high' THEN 0 WHEN 'normal' THEN 1 ELSE 2 END,
                     created_at DESC
            """.trimIndent(),
            null
        ).use { c ->
            buildList {
                while (c.moveToNext()) add(mapItem(c))
            }
        }
    }

    fun getItem(id: String): ShoppingItem {
        val db = dbHelper.readableDatabase
        return db.rawQuery(
            "SELECT id, title, quantity, estimated_price, currency, category, note, is_checked, priority, created_at, updated_at FROM shopping_items WHERE id = ?",
            arrayOf(id)
        ).use { c ->
            if (!c.moveToFirst()) throw NoSuchElementException("Shopping item not found: $id")
            mapItem(c)
        }
    }

    fun createItem(input: CreateShoppingItemInput): ShoppingItem {
        require(input.title.isNotBlank()) { "Item title cannot be empty" }
        val db = dbHelper.writableDatabase
        val id = input.id ?: "shop_${UUID.randomUUID().toString().take(8)}"
        val now = Instant.now().toString()
        val cv = ContentValues().apply {
            put("id", id)
            put("title", input.title.trim())
            put("quantity", input.quantity?.trim()?.takeIf { it.isNotEmpty() })
            if (input.estimatedPrice != null && input.estimatedPrice >= 0.0) {
                put("estimated_price", input.estimatedPrice)
            } else {
                putNull("estimated_price")
            }
            put("currency", input.currency?.takeIf { it.isNotBlank() })
            put("category", input.category?.trim()?.takeIf { it.isNotEmpty() })
            put("note", input.note?.trim()?.takeIf { it.isNotEmpty() })
            put("is_checked", 0)
            put("priority", input.priority.dbValue)
            put("created_at", now)
            put("updated_at", now)
        }
        db.insertOrThrow("shopping_items", null, cv)
        return getItem(id)
    }

    fun updateItem(id: String, input: UpdateShoppingItemInput): ShoppingItem {
        val old = getItem(id)
        val newTitle = (input.title ?: old.title).trim()
        require(newTitle.isNotEmpty()) { "Item title cannot be empty" }
        val now = Instant.now().toString()
        val db = dbHelper.writableDatabase
        val newPrice = if (input.updateEstimatedPrice) input.estimatedPrice else old.estimatedPrice
        val cv = ContentValues().apply {
            put("title", newTitle)
            put("quantity", if (input.updateQuantity) input.quantity?.trim()?.takeIf { it.isNotEmpty() } else old.quantity)
            if (newPrice != null && newPrice >= 0.0) {
                put("estimated_price", newPrice)
            } else {
                putNull("estimated_price")
            }
            put("currency", input.currency ?: old.currency)
            put("category", if (input.updateCategory) input.category?.trim()?.takeIf { it.isNotEmpty() } else old.category)
            put("note", if (input.updateNote) input.note?.trim()?.takeIf { it.isNotEmpty() } else old.note)
            put("is_checked", if (input.isChecked ?: old.isChecked) 1 else 0)
            put("priority", (input.priority ?: old.priority).dbValue)
            put("updated_at", now)
        }
        db.update("shopping_items", cv, "id = ?", arrayOf(id))
        return getItem(id)
    }

    fun toggleChecked(id: String): ShoppingItem {
        val old = getItem(id)
        return updateItem(id, UpdateShoppingItemInput(isChecked = !old.isChecked))
    }

    fun deleteItem(id: String) {
        val db = dbHelper.writableDatabase
        val rows = db.delete("shopping_items", "id = ?", arrayOf(id))
        if (rows == 0) throw NoSuchElementException("Shopping item not found: $id")
    }

    fun clearChecked(): Int {
        val db = dbHelper.writableDatabase
        return db.delete("shopping_items", "is_checked = 1", null)
    }
}
