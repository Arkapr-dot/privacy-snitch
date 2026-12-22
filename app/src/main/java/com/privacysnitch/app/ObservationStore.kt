package com.privacysnitch.app

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import android.database.sqlite.SQLiteOpenHelper
import androidx.core.content.edit
import androidx.core.database.sqlite.transaction
import java.time.Duration
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/** A full or damaged storage loses records, but must not stop monitoring or the whole app. */
internal inline fun <T> ignoringDatabaseErrors(work: () -> T): T? = try {
    work()
} catch (_: SQLiteException) {
    null
}

internal val OBSERVATION_RETENTION: Duration = Duration.ofDays(7)

/** Local history of observations. It never leaves the phone and old rows are dropped on every write, app start and hour of monitoring. */
internal class ObservationStore private constructor(context: Context) :
    SQLiteOpenHelper(context, "observations.db", null, 1) {

    private val settings = context.getSharedPreferences("observation", Context.MODE_PRIVATE)
    private val revisions = MutableStateFlow(0)

    /** Changes whenever rows or accepted apps change. */
    val revision: StateFlow<Int> = revisions.asStateFlow()

    var enabled: Boolean
        get() = settings.getBoolean(KEY_ENABLED, false)
        set(value) = settings.edit { putBoolean(KEY_ENABLED, value) }

    /** Start of the current uninterrupted monitoring, or null when it is not running. */
    @Volatile
    var runningSince: Long? = null
        set(value) {
            field = value
            revisions.update { it + 1 }
        }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE observation (id INTEGER PRIMARY KEY, sensor TEXT NOT NULL, started INTEGER NOT NULL, " +
                "ended INTEGER, package TEXT, note TEXT NOT NULL, open INTEGER NOT NULL)"
        )
        db.execSQL("CREATE INDEX observation_started ON observation(started)")
        db.execSQL("CREATE TABLE accepted (package TEXT NOT NULL, sensor TEXT NOT NULL, PRIMARY KEY (package, sensor))")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    /** Null when the record could not be stored. */
    fun begin(sensor: ObservedSensor, startedAt: Long, packageName: String?, note: ObservationNote): Long? {
        deleteExpired(startedAt)
        val values = ContentValues().apply {
            put("sensor", sensor.name)
            put("started", startedAt)
            put("package", packageName)
            put("note", note.name)
            put("open", 1)
        }
        val id = ignoringDatabaseErrors { writableDatabase.insertOrThrow("observation", null, values) }
        revisions.update { it + 1 }
        return id
    }

    fun end(id: Long, endedAt: Long) {
        val values = ContentValues().apply { put("ended", endedAt); put("open", 0) }
        ignoringDatabaseErrors { writableDatabase.update("observation", values, "id = ?", arrayOf(id.toString())) }
        revisions.update { it + 1 }
    }

    /** After an interruption the end of an open observation is unknown and stays that way. */
    fun closeInterrupted() {
        val values = ContentValues().apply { put("open", 0) }
        ignoringDatabaseErrors { writableDatabase.update("observation", values, "open = 1", null) }
        revisions.update { it + 1 }
    }

    fun deleteExpired(now: Long) {
        val deleted = ignoringDatabaseErrors {
            writableDatabase.delete("observation", "started < ?", arrayOf((now - OBSERVATION_RETENTION.toMillis()).toString()))
        }
        if (deleted != null && deleted > 0) revisions.update { it + 1 }
    }

    /** Null when the records could not be read, which is not the same as having none. */
    fun recent(now: Long, packageName: String? = null): List<Observation>? {
        val since = (now - OBSERVATION_RETENTION.toMillis()).toString()
        val (where, arguments) = if (packageName == null) "started >= ?" to arrayOf(since)
            else "started >= ? AND package = ?" to arrayOf(since, packageName)
        return ignoringDatabaseErrors {
            readableDatabase.query("observation", null, where, arguments, null, null, "started DESC").use { rows ->
                buildList { while (rows.moveToNext()) add(rows.observation()) }
            }
        }
    }

    fun wasAlertedSince(packageName: String, sensor: ObservedSensor, since: Long): Boolean =
        readableDatabase.query(
            "observation", arrayOf("id"), "package = ? AND sensor = ? AND note = ? AND started >= ?",
            arrayOf(packageName, sensor.name, ObservationNote.WORTH_A_LOOK.name, since.toString()), null, null, null, "1"
        ).use { it.moveToFirst() }

    /** False when the change could not be stored. */
    fun accept(packageName: String, sensor: ObservedSensor, accepted: Boolean): Boolean {
        val stored = ignoringDatabaseErrors {
            if (accepted) {
                // Unlike insert, replace reports a full storage as an exception.
                writableDatabase.replaceOrThrow(
                    "accepted", null, ContentValues().apply { put("package", packageName); put("sensor", sensor.name) }
                )
            } else {
                writableDatabase.delete("accepted", "package = ? AND sensor = ?", arrayOf(packageName, sensor.name))
            }
        }
        revisions.update { it + 1 }
        return stored != null
    }

    /** Null when it could not be read. */
    fun accepted(): Set<Pair<String, ObservedSensor>>? = ignoringDatabaseErrors {
        readableDatabase.query("accepted", null, null, null, null, null, null).use { rows ->
            buildSet {
                while (rows.moveToNext()) add(rows.getString(0) to ObservedSensor.valueOf(rows.getString(1)))
            }
        }
    }

    /** Removes the history and the accepted apps, which also say what was used. False when both are still there. */
    fun clear(): Boolean {
        val cleared = ignoringDatabaseErrors {
            writableDatabase.transaction {
                delete("observation", null, null)
                delete("accepted", null, null)
            }
        }
        revisions.update { it + 1 }
        return cleared != null
    }

    private fun Cursor.observation() = Observation(
        id = getLong(getColumnIndexOrThrow("id")),
        sensor = ObservedSensor.valueOf(getString(getColumnIndexOrThrow("sensor"))),
        startedAt = getLong(getColumnIndexOrThrow("started")),
        endedAt = getColumnIndexOrThrow("ended").let { if (isNull(it)) null else getLong(it) },
        packageName = getString(getColumnIndexOrThrow("package")),
        note = ObservationNote.valueOf(getString(getColumnIndexOrThrow("note"))),
        open = getInt(getColumnIndexOrThrow("open")) == 1
    )

    companion object {
        private const val KEY_ENABLED = "enabled"

        @Volatile
        private var instance: ObservationStore? = null

        fun get(context: Context): ObservationStore = instance ?: synchronized(this) {
            instance ?: ObservationStore(context.applicationContext).also { instance = it }
        }
    }
}
