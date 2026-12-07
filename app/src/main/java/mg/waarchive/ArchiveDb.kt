package mg.waarchive

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.text.SimpleDateFormat
import java.util.Locale

class ArchiveDb(private val ctx: Context) : SQLiteOpenHelper(ctx, "archive.db", null, 2) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS chat_list(name TEXT PRIMARY KEY)")
        db.execSQL(
            """CREATE TABLE messages(
                 id TEXT PRIMARY KEY, chat TEXT, sender TEXT, ts TEXT,
                 sortkey INTEGER, body TEXT)"""
        )
        db.execSQL("CREATE INDEX idx_chat ON messages(chat, sortkey)")
        db.execSQL(
            """CREATE TABLE media(
                 id TEXT PRIMARY KEY, mime TEXT, name TEXT, file TEXT, complete INTEGER DEFAULT 0)"""
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, o: Int, n: Int) {
        if (o < 2) db.execSQL("CREATE TABLE IF NOT EXISTS chat_list(name TEXT PRIMARY KEY)")
    }

    /** Mitahiry ny anaran'ny chat/contact hita ao amin'ny lisitry ny WhatsApp Web. */
    fun saveChats(names: List<String>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            for (n in names) {
                val cv = ContentValues().apply { put("name", n) }
                db.insertWithOnConflict("chat_list", null, cv, SQLiteDatabase.CONFLICT_IGNORE)
            }
            db.setTransactionSuccessful()
        } finally { db.endTransaction() }
    }

    companion object {
        @Volatile private var inst: ArchiveDb? = null
        fun get(ctx: Context): ArchiveDb =
            inst ?: synchronized(this) {
                inst ?: ArchiveDb(ctx.applicationContext).also { inst = it }
            }
    }

    private val patterns = listOf(
        "H:mm, d/M/yyyy", "h:mm a, M/d/yyyy", "M/d/yy, h:mm a", "d/M/yyyy H:mm", "H:mm, yyyy-MM-dd"
    )

    private fun parseTs(ts: String): Long {
        for (p in patterns) {
            try {
                return SimpleDateFormat(p, Locale.ENGLISH).parse(ts)!!.time
            } catch (_: Exception) {}
        }
        return System.currentTimeMillis()
    }

    fun saveMessage(id: String, chat: String, sender: String, ts: String, body: String) {
        val cv = ContentValues().apply {
            put("id", id); put("chat", chat); put("sender", sender)
            put("ts", ts); put("sortkey", parseTs(ts)); put("body", body)
        }
        writableDatabase.insertWithOnConflict("messages", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun hasMedia(id: String): Boolean =
        readableDatabase.rawQuery("SELECT 1 FROM media WHERE id=? AND complete=1", arrayOf(id))
            .use { it.moveToFirst() }

    fun mediaStart(id: String, mime: String, name: String, file: String) {
        val cv = ContentValues().apply {
            put("id", id); put("mime", mime); put("name", name); put("file", file); put("complete", 0)
        }
        writableDatabase.insertWithOnConflict("media", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun mediaEnd(id: String) {
        writableDatabase.execSQL("UPDATE media SET complete=1 WHERE id=?", arrayOf(id))
    }

    /** (mime, name, file) an'ny media rehetra efa feno */
    fun allMedia(): List<Triple<String, String, String>> {
        val out = mutableListOf<Triple<String, String, String>>()
        readableDatabase.rawQuery("SELECT mime, name, file FROM media WHERE complete=1", null).use { c ->
            while (c.moveToNext()) out.add(Triple(c.getString(0) ?: "", c.getString(1) ?: "", c.getString(2) ?: ""))
        }
        return out
    }

    data class Chat(val name: String, val count: Int)

    fun chats(): List<Chat> {
        val out = mutableListOf<Chat>()
        readableDatabase.rawQuery(
            """SELECT name, cnt FROM (
                 SELECT chat AS name, COUNT(*) AS cnt, MAX(sortkey) AS m FROM messages GROUP BY chat
                 UNION ALL
                 SELECT name, 0 AS cnt, 0 AS m FROM chat_list
                   WHERE name NOT IN (SELECT chat FROM messages)
               ) ORDER BY m DESC, name COLLATE NOCASE""", null
        ).use { c -> while (c.moveToNext()) out.add(Chat(c.getString(0), c.getInt(1))) }
        return out
    }

    data class Msg(
        val id: String, val sender: String, val ts: String, val body: String,
        val mime: String?, val name: String?, val file: String?
    )

    fun messages(chat: String): List<Msg> {
        val out = mutableListOf<Msg>()
        readableDatabase.rawQuery(
            """SELECT m.id, m.sender, m.ts, m.body, d.mime, d.name, d.file
               FROM messages m LEFT JOIN media d ON d.id = m.id AND d.complete = 1
               WHERE m.chat=? ORDER BY m.sortkey, m.rowid""", arrayOf(chat)
        ).use { c ->
            while (c.moveToNext()) out.add(
                Msg(c.getString(0), c.getString(1) ?: "", c.getString(2) ?: "", c.getString(3) ?: "",
                    c.getString(4), c.getString(5), c.getString(6))
            )
        }
        return out
    }
}
