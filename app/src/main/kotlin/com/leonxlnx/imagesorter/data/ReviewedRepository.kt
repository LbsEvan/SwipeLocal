package com.leonxlnx.imagesorter.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** A single indexed write per swipe. Only read the full set when loading a new deck. */
class ReviewedRepository(context: Context) {
    private val store = object : SQLiteOpenHelper(context, "reviewed.db", null, 1) {
        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL("CREATE TABLE reviewed (id INTEGER PRIMARY KEY)")
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
            error("Unsupported database upgrade: $oldVersion to $newVersion")
        }
    }

    suspend fun ids(): Set<Long> = withContext(Dispatchers.IO) {
        store.readableDatabase.rawQuery("SELECT id FROM reviewed", null).use { rows ->
            buildSet { while (rows.moveToNext()) add(rows.getLong(0)) }
        }
    }

    suspend fun markReviewed(id: Long) = withContext(Dispatchers.IO) {
        store.writableDatabase.execSQL("INSERT OR IGNORE INTO reviewed VALUES (?)", arrayOf(id))
    }

    suspend fun unmark(id: Long) = withContext(Dispatchers.IO) {
        store.writableDatabase.execSQL("DELETE FROM reviewed WHERE id = ?", arrayOf(id))
    }

    suspend fun clear() = withContext(Dispatchers.IO) {
        store.writableDatabase.execSQL("DELETE FROM reviewed")
    }
}
