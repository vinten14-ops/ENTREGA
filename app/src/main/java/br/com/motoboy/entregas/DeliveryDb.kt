package br.com.motoboy.entregas

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class DeliveryDb(context: Context) : SQLiteOpenHelper(context, "deliveries.db", null, 1) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE deliveries (
            id INTEGER PRIMARY KEY AUTOINCREMENT,
            order_number TEXT NOT NULL,
            source TEXT NOT NULL,
            tracker TEXT,
            address TEXT NOT NULL,
            amount TEXT NOT NULL,
            has_drink INTEGER NOT NULL DEFAULT 0,
            done INTEGER NOT NULL DEFAULT 0,
            position INTEGER NOT NULL DEFAULT 0
        )""")
    }
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {}
    fun add(order: String, source: String, tracker: String, address: String, amount: String, drink: Boolean) {
        val v = ContentValues().apply {
            put("order_number", order); put("source", source); put("tracker", tracker)
            put("address", address); put("amount", amount); put("has_drink", if (drink) 1 else 0)
            put("position", (all(false).size))
        }
        writableDatabase.insert("deliveries", null, v)
    }
    fun all(includeDone: Boolean = false): List<Delivery> {
        val result = mutableListOf<Delivery>()
        val where = if (includeDone) null else "done=0"
        readableDatabase.query("deliveries", null, where, null, null, null, "done ASC, position ASC, id ASC").use { c ->
            while (c.moveToNext()) result.add(Delivery(
                c.getLong(c.getColumnIndexOrThrow("id")),
                c.getString(c.getColumnIndexOrThrow("order_number")),
                c.getString(c.getColumnIndexOrThrow("source")),
                c.getString(c.getColumnIndexOrThrow("tracker")) ?: "",
                c.getString(c.getColumnIndexOrThrow("address")),
                c.getString(c.getColumnIndexOrThrow("amount")),
                c.getInt(c.getColumnIndexOrThrow("has_drink")) == 1,
                c.getInt(c.getColumnIndexOrThrow("done")) == 1
            ))
        }
        return result
    }
    fun finish(id: Long) { writableDatabase.execSQL("UPDATE deliveries SET done=1 WHERE id=?", arrayOf(id)) }
    fun delete(id: Long) { writableDatabase.delete("deliveries", "id=?", arrayOf(id.toString())) }
    fun move(id: Long, direction: Int) {
        val items = all(false).toMutableList()
        val i = items.indexOfFirst { it.id == id }
        val j = i + direction
        if (i < 0 || j !in items.indices) return
        val a = items[i].id; val b = items[j].id
        writableDatabase.beginTransaction()
        try {
            writableDatabase.execSQL("UPDATE deliveries SET position=-1 WHERE id=?", arrayOf(a))
            writableDatabase.execSQL("UPDATE deliveries SET position=(SELECT position FROM deliveries WHERE id=?) WHERE id=?", arrayOf(a,b))
            writableDatabase.execSQL("UPDATE deliveries SET position=(SELECT position FROM deliveries WHERE id=?) WHERE id=?", arrayOf(b,a))
            // Normalize positions to the current visual order.
            all(false).forEachIndexed { index, d -> writableDatabase.execSQL("UPDATE deliveries SET position=? WHERE id=?", arrayOf(index,d.id)) }
            writableDatabase.setTransactionSuccessful()
        } finally { writableDatabase.endTransaction() }
    }
}
