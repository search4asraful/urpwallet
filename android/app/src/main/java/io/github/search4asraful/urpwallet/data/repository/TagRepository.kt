package io.github.search4asraful.urpwallet.data.repository

import android.content.ContentValues
import android.database.Cursor
import io.github.search4asraful.urpwallet.data.db.WalletDbHelper
import io.github.search4asraful.urpwallet.data.model.CreateTagInput
import io.github.search4asraful.urpwallet.data.model.Tag
import io.github.search4asraful.urpwallet.data.model.TagStatus
import io.github.search4asraful.urpwallet.data.model.UpdateTagInput
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant
import java.util.UUID

class TagRepository(private val dbHelper: WalletDbHelper) {

    fun mapTag(c: Cursor): Tag {
        val noteIdx = c.getColumnIndexOrThrow("note")
        return Tag(
            id = c.getString(c.getColumnIndexOrThrow("id")),
            name = c.getString(c.getColumnIndexOrThrow("name")),
            color = c.getString(c.getColumnIndexOrThrow("color")),
            note = if (c.isNull(noteIdx)) null else c.getString(noteIdx),
            status = TagStatus.fromDb(c.getString(c.getColumnIndexOrThrow("status"))),
            createdAt = c.getString(c.getColumnIndexOrThrow("created_at"))
        )
    }

    fun listTags(status: TagStatus? = null): List<Tag> {
        val db = dbHelper.readableDatabase
        val sql = if (status != null) {
            "SELECT id, name, color, note, status, created_at FROM tags WHERE status = ? ORDER BY name ASC"
        } else {
            "SELECT id, name, color, note, status, created_at FROM tags ORDER BY name ASC"
        }
        val args = status?.let { arrayOf(it.dbValue) }
        return db.rawQuery(sql, args).use { c ->
            buildList {
                while (c.moveToNext()) add(mapTag(c))
            }
        }
    }

    fun listTagsWithCounts(): List<Pair<Tag, Long>> {
        val tags = listTags(null)
        if (tags.isEmpty()) return emptyList()
        val counts = mutableMapOf<String, Long>()
        val db = dbHelper.readableDatabase
        db.rawQuery("SELECT tag_ids FROM transactions WHERE tag_ids IS NOT NULL AND tag_ids != '[]'", null).use { c ->
            while (c.moveToNext()) {
                val raw = c.getString(0) ?: continue
                val ids = runCatching { Json.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList())
                for (id in ids) {
                    counts[id] = (counts[id] ?: 0L) + 1L
                }
            }
        }
        return tags.map { tag -> tag to (counts[tag.id] ?: 0L) }
    }

    fun getTag(id: String): Tag {
        val db = dbHelper.readableDatabase
        return db.rawQuery(
            "SELECT id, name, color, note, status, created_at FROM tags WHERE id = ?",
            arrayOf(id)
        ).use { c ->
            if (!c.moveToFirst()) throw NoSuchElementException("Tag not found: $id")
            mapTag(c)
        }
    }

    fun createTag(input: CreateTagInput): Tag {
        require(input.name.isNotBlank()) { "Tag name cannot be empty" }
        val db = dbHelper.writableDatabase
        val id = input.id ?: "tag_${UUID.randomUUID().toString().take(8)}"
        val now = Instant.now().toString()
        val cv = ContentValues().apply {
            put("id", id)
            put("name", input.name.trim())
            put("color", input.color?.takeIf { it.isNotBlank() } ?: "#10B981")
            put("note", input.note?.trim()?.takeIf { it.isNotEmpty() })
            put("status", input.status.dbValue)
            put("created_at", now)
        }
        db.insertOrThrow("tags", null, cv)
        return getTag(id)
    }

    fun updateTag(id: String, input: UpdateTagInput): Tag {
        val old = getTag(id)
        val newName = (input.name ?: old.name).trim()
        require(newName.isNotEmpty()) { "Tag name cannot be empty" }
        val db = dbHelper.writableDatabase
        val cv = ContentValues().apply {
            put("name", newName)
            put("color", input.color?.takeIf { it.isNotBlank() } ?: old.color)
            put("note", if (input.updateNote) input.note?.trim()?.takeIf { it.isNotEmpty() } else old.note)
            put("status", (input.status ?: old.status).dbValue)
        }
        db.update("tags", cv, "id = ?", arrayOf(id))
        return getTag(id)
    }

    fun deleteTag(id: String) {
        val db = dbHelper.writableDatabase
        db.beginTransaction()
        try {
            db.rawQuery("SELECT id, tag_ids FROM transactions WHERE tag_ids LIKE ?", arrayOf("%\"$id\"%")).use { c ->
                while (c.moveToNext()) {
                    val txId = c.getString(0)
                    val raw = c.getString(1) ?: "[]"
                    val ids = runCatching { Json.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList())
                    if (ids.contains(id)) {
                        val updated = Json.encodeToString(ids.filterNot { it == id })
                        val cv = ContentValues().apply { put("tag_ids", updated) }
                        db.update("transactions", cv, "id = ?", arrayOf(txId))
                    }
                }
            }
            val rows = db.delete("tags", "id = ?", arrayOf(id))
            if (rows == 0) throw NoSuchElementException("Tag not found: $id")
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }
}
