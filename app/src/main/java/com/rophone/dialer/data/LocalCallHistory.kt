package com.rophone.dialer.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * ROPhone-owned call history. It stores only calls delivered to the app's InCallService;
 * it does not read or write the Samsung/system CallLog provider.
 */
class LocalCallHistory(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    "rophone_call_history.db",
    null,
    DATABASE_VERSION
) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_NAME (
                $COLUMN_ID TEXT PRIMARY KEY NOT NULL,
                $COLUMN_NUMBER TEXT NOT NULL,
                $COLUMN_NAME TEXT,
                $COLUMN_TYPE INTEGER NOT NULL,
                $COLUMN_DATE INTEGER NOT NULL,
                $COLUMN_DURATION INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX calls_by_date ON $TABLE_NAME($COLUMN_DATE DESC)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Version 1 is the initial private ROPhone history schema.
    }

    fun addStartedCall(
        id: String,
        number: String,
        name: String?,
        type: Int,
        dateMillis: Long
    ) {
        val values = ContentValues().apply {
            put(COLUMN_ID, id)
            put(COLUMN_NUMBER, number)
            put(COLUMN_NAME, name)
            put(COLUMN_TYPE, type)
            put(COLUMN_DATE, dateMillis)
            put(COLUMN_DURATION, 0L)
        }
        writableDatabase.insertWithOnConflict(TABLE_NAME, null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun finishCall(id: String, finalType: Int, durationSeconds: Long) {
        val values = ContentValues().apply {
            put(COLUMN_TYPE, finalType)
            put(COLUMN_DURATION, durationSeconds.coerceAtLeast(0L))
        }
        writableDatabase.update(TABLE_NAME, values, "$COLUMN_ID=?", arrayOf(id))
    }

    fun loadAll(): List<CallLogItem> {
        val result = mutableListOf<CallLogItem>()
        readableDatabase.query(
            TABLE_NAME,
            arrayOf(COLUMN_ID, COLUMN_NUMBER, COLUMN_NAME, COLUMN_TYPE, COLUMN_DATE, COLUMN_DURATION),
            null,
            null,
            null,
            null,
            "$COLUMN_DATE DESC"
        ).use { cursor ->
            val idIndex = cursor.getColumnIndexOrThrow(COLUMN_ID)
            val numberIndex = cursor.getColumnIndexOrThrow(COLUMN_NUMBER)
            val nameIndex = cursor.getColumnIndexOrThrow(COLUMN_NAME)
            val typeIndex = cursor.getColumnIndexOrThrow(COLUMN_TYPE)
            val dateIndex = cursor.getColumnIndexOrThrow(COLUMN_DATE)
            val durationIndex = cursor.getColumnIndexOrThrow(COLUMN_DURATION)
            while (cursor.moveToNext()) {
                result += CallLogItem(
                    id = cursor.getString(idIndex),
                    number = cursor.getString(numberIndex).orEmpty(),
                    cachedName = cursor.getString(nameIndex),
                    type = cursor.getInt(typeIndex),
                    dateMillis = cursor.getLong(dateIndex),
                    durationSeconds = cursor.getLong(durationIndex)
                )
            }
        }
        return result
    }

    fun delete(id: String): Boolean =
        writableDatabase.delete(TABLE_NAME, "$COLUMN_ID=?", arrayOf(id)) > 0

    companion object {
        private const val DATABASE_VERSION = 1
        private const val TABLE_NAME = "calls"
        private const val COLUMN_ID = "_id"
        private const val COLUMN_NUMBER = "number"
        private const val COLUMN_NAME = "cached_name"
        private const val COLUMN_TYPE = "call_type"
        private const val COLUMN_DATE = "date_millis"
        private const val COLUMN_DURATION = "duration_seconds"
    }
}
