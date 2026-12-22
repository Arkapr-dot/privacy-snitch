package com.privacysnitch.app

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.os.Build
import androidx.core.content.edit
import androidx.core.database.sqlite.transaction
import java.time.Duration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

internal val CHANGE_RETENTION: Duration = Duration.ofDays(30)

/** The result of the last check and the changes noticed since. It never leaves the phone. */
internal class ChangeStore private constructor(private val context: Context) :
    SQLiteOpenHelper(context, "changes.db", null, 1) {

    private val settings = context.getSharedPreferences("changes", Context.MODE_PRIVATE)
    private val revisions = MutableStateFlow(0)

    /** Changes whenever the stored changes, or what the user has seen of them, change. */
    val revision: StateFlow<Int> = revisions.asStateFlow()

    var dailyCheck: Boolean
        get() = settings.getBoolean(KEY_DAILY, false)
        set(value) {
            settings.edit { putBoolean(KEY_DAILY, value) }
            revisions.update { it + 1 }
        }

    /** Changes noticed later than this are new to the user. */
    val seenAt: Long get() = settings.getLong(KEY_SEEN, 0)

    fun markSeen(now: Long) {
        settings.edit { putLong(KEY_SEEN, now) }
        revisions.update { it + 1 }
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("CREATE TABLE known (package TEXT PRIMARY KEY, label TEXT NOT NULL, granted TEXT NOT NULL, unknown TEXT NOT NULL)")
        db.execSQL(
            "CREATE TABLE change (id INTEGER PRIMARY KEY, at INTEGER NOT NULL, package TEXT NOT NULL, " +
                "label TEXT NOT NULL, kind TEXT NOT NULL, marks TEXT NOT NULL)"
        )
        // What the known state was read with: the versions of Android and Privacy Snitch.
        db.execSQL("CREATE TABLE source (id INTEGER PRIMARY KEY, version TEXT NOT NULL)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    /** Compares a finished check with the last one and remembers it. The first check has nothing to compare with. */
    @Synchronized
    fun update(reviews: List<AppReview>, now: Long): List<AppChange> {
        if (reviews.isEmpty()) return emptyList()
        val changes = ignoringDatabaseErrors {
            writableDatabase.transaction {
                val before = known()
                val version = currentVersion()
                val after = reviews.map { it.toKnown(before[it.app.packageName]) }
                val found = if (before.isEmpty()) emptyList() else findChanges(before, after, now, compareAccess = version == storedVersion())
                delete("known", null, null)
                for (app in after) insertOrThrow("known", null, ContentValues().apply {
                    put("package", app.packageName); put("label", app.label)
                    put("granted", app.granted.joinToString(",")); put("unknown", app.unknown.joinToString(","))
                })
                replaceOrThrow("source", null, ContentValues().apply { put("id", 1); put("version", version) })
                for (change in found) insertOrThrow("change", null, ContentValues().apply {
                    put("at", change.at); put("package", change.packageName); put("label", change.label)
                    put("kind", change.kind.name); put("marks", change.marks.joinToString(","))
                })
                delete("change", "at < ?", arrayOf((now - CHANGE_RETENTION.toMillis()).toString()))
                found
            }
        }.orEmpty()
        if (changes.isNotEmpty()) revisions.update { it + 1 }
        return changes
    }

    /** Newest first. Null when the changes could not be read. */
    fun recent(now: Long): List<AppChange>? = ignoringDatabaseErrors {
        readableDatabase.query(
            "change", null, "at >= ?", arrayOf((now - CHANGE_RETENTION.toMillis()).toString()), null, null, "at DESC, id"
        ).use { rows ->
            buildList {
                while (rows.moveToNext()) add(
                    AppChange(
                        rows.getLong(rows.getColumnIndexOrThrow("at")), rows.getString(rows.getColumnIndexOrThrow("package")),
                        rows.getString(rows.getColumnIndexOrThrow("label")),
                        ChangeKind.valueOf(rows.getString(rows.getColumnIndexOrThrow("kind"))),
                        marks(rows.getString(rows.getColumnIndexOrThrow("marks")))
                    )
                )
            }
        }
    }

    fun deleteExpired(now: Long) = ignoringDatabaseErrors {
        writableDatabase.delete("change", "at < ?", arrayOf((now - CHANGE_RETENTION.toMillis()).toString()))
    }

    /** Removes the changes. The last check stays, so the next one still has something to compare with. */
    fun clear(): Boolean {
        val cleared = ignoringDatabaseErrors { writableDatabase.delete("change", null, null) }
        revisions.update { it + 1 }
        return cleared != null
    }

    private fun SQLiteDatabase.known(): Map<String, KnownApp> = query("known", null, null, null, null, null, null).use { rows ->
        buildMap {
            while (rows.moveToNext()) {
                val name = rows.getString(rows.getColumnIndexOrThrow("package"))
                put(
                    name, KnownApp(
                        name, rows.getString(rows.getColumnIndexOrThrow("label")),
                        marks(rows.getString(rows.getColumnIndexOrThrow("granted"))),
                        marks(rows.getString(rows.getColumnIndexOrThrow("unknown")))
                    )
                )
            }
        }
    }

    private fun SQLiteDatabase.storedVersion(): String? =
        query("source", arrayOf("version"), null, null, null, null, null).use { if (it.moveToFirst()) it.getString(0) else null }

    private fun currentVersion(): String =
        "${Build.VERSION.SDK_INT}/${context.packageManager.getPackageInfo(context.packageName, 0).lastUpdateTime}"

    private fun marks(stored: String): Set<String> = stored.split(",").filter(String::isNotEmpty).toSet()

    companion object {
        private const val KEY_DAILY = "daily"
        private const val KEY_SEEN = "seen"

        @Volatile
        private var instance: ChangeStore? = null

        fun get(context: Context): ChangeStore = instance ?: synchronized(this) {
            instance ?: ChangeStore(context.applicationContext).also { instance = it }
        }
    }
}
