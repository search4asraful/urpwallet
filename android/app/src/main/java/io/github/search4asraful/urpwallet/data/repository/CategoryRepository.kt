package io.github.search4asraful.urpwallet.data.repository

import android.content.ContentValues
import android.database.Cursor
import io.github.search4asraful.urpwallet.data.db.WalletDbHelper
import io.github.search4asraful.urpwallet.data.model.Category
import io.github.search4asraful.urpwallet.data.model.CategoryType
import io.github.search4asraful.urpwallet.data.model.CreateCategoryInput
import io.github.search4asraful.urpwallet.data.model.UpdateCategoryInput
import java.time.Instant
import java.util.UUID

class CategoryRepository(private val dbHelper: WalletDbHelper) {

    fun mapCategory(c: Cursor): Category {
        val parentIdx = c.getColumnIndexOrThrow("parent_id")
        return Category(
            id = c.getString(c.getColumnIndexOrThrow("id")),
            name = c.getString(c.getColumnIndexOrThrow("name")),
            categoryType = CategoryType.fromDb(c.getString(c.getColumnIndexOrThrow("type"))),
            icon = c.getString(c.getColumnIndexOrThrow("icon")),
            color = c.getString(c.getColumnIndexOrThrow("color")),
            parentId = if (c.isNull(parentIdx)) null else c.getString(parentIdx),
            createdAt = c.getString(c.getColumnIndexOrThrow("created_at"))
        )
    }

    fun createCategory(input: CreateCategoryInput): Category {
        require(input.name.isNotBlank()) { "Category name cannot be empty" }
        val db = dbHelper.writableDatabase
        val id = input.id ?: "cat_${UUID.randomUUID().toString().take(8)}"
        val now = Instant.now().toString()
        val cv = ContentValues().apply {
            put("id", id)
            put("name", input.name.trim())
            put("type", input.categoryType.dbValue)
            put("icon", input.icon ?: "CircleDollarSign")
            put("color", input.color ?: "#64748B")
            put("parent_id", input.parentId)
            put("created_at", now)
        }
        db.insertOrThrow("categories", null, cv)
        return getCategory(id)
    }

    fun getCategory(id: String): Category {
        val db = dbHelper.readableDatabase
        return db.rawQuery(
            "SELECT id, name, type, icon, color, parent_id, created_at FROM categories WHERE id = ?",
            arrayOf(id)
        ).use { c ->
            if (!c.moveToFirst()) throw NoSuchElementException("Category not found: $id")
            mapCategory(c)
        }
    }

    fun listCategories(type: CategoryType? = null): List<Category> {
        val db = dbHelper.readableDatabase
        val (sql, args) = if (type != null) {
            "SELECT id, name, type, icon, color, parent_id, created_at FROM categories WHERE type = ? ORDER BY name ASC" to arrayOf(type.dbValue)
        } else {
            "SELECT id, name, type, icon, color, parent_id, created_at FROM categories ORDER BY type ASC, name ASC" to null
        }
        return db.rawQuery(sql, args).use { c ->
            buildList {
                while (c.moveToNext()) add(mapCategory(c))
            }
        }
    }

    fun listCategoriesWithCounts(): List<Pair<Category, Long>> {
        val db = dbHelper.readableDatabase
        val sql = """
            SELECT c.id, c.name, c.type, c.icon, c.color, c.parent_id, c.created_at,
                   (SELECT COUNT(*) FROM transactions t WHERE t.category_id = c.id) AS tx_count
            FROM categories c
            ORDER BY c.type ASC, c.name ASC
        """.trimIndent()
        return db.rawQuery(sql, null).use { c ->
            buildList {
                val countIdx = c.getColumnIndexOrThrow("tx_count")
                while (c.moveToNext()) {
                    add(mapCategory(c) to c.getLong(countIdx))
                }
            }
        }
    }

    fun updateCategory(id: String, input: UpdateCategoryInput): Category {
        val current = getCategory(id)
        val newName = input.name?.trim() ?: current.name
        require(newName.isNotBlank()) { "Category name cannot be empty" }
        val db = dbHelper.writableDatabase
        val cv = ContentValues().apply {
            put("name", newName)
            put("type", (input.categoryType ?: current.categoryType).dbValue)
            put("icon", input.icon ?: current.icon)
            put("color", input.color ?: current.color)
            put("parent_id", if (input.updateParentId) input.parentId else current.parentId)
        }
        db.update("categories", cv, "id = ?", arrayOf(id))
        return getCategory(id)
    }

    fun deleteCategory(id: String) {
        val db = dbHelper.writableDatabase
        val rows = db.delete("categories", "id = ?", arrayOf(id))
        if (rows == 0) throw NoSuchElementException("Category not found: $id")
    }
}
