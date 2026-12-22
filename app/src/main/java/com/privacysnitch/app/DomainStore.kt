package com.privacysnitch.app

import android.content.Context
import android.content.pm.PackageManager
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import android.database.sqlite.SQLiteOpenHelper
import androidx.core.database.sqlite.transaction
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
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

internal val DOMAIN_RETENTION: Duration = Duration.ofDays(7)

/** Questions for one domain by one owner. A null owner means Android did not name the app. */
internal data class DomainLookups(val owner: String?, val domain: String, val count: Int)

/** Server questions of one day. [apps] leaves out questions whose app Android did not name. */
internal data class DomainDay(val apps: Int, val domains: Int, val adDomains: Int)

private val SANDBOX_APP_IDS = 20_000..29_999

/** Android 13+ runs ad SDKs in a separate process whose UID is the app's UID plus 10,000. */
internal fun appUid(uid: Int): Int = if (appId(uid) in SANDBOX_APP_IDS) uid - 10_000 else uid

/** A package name, or the numeric Android user when several packages share it. */
internal fun ownerKey(uid: Int, packages: List<String>, declaresShared: (String) -> Boolean): String =
    packages.singleOrNull()?.takeUnless(declaresShared) ?: "uid:$uid"

@Suppress("DEPRECATION") // Shared user IDs are deprecated but still in use.
internal fun PackageManager.ownerKey(uid: Int): String {
    val owner = appUid(uid)
    return ownerKey(owner, getPackagesForUid(owner)?.toList().orEmpty()) { name ->
        // Android may hide the other packages of a shared UID, so the declaration counts too.
        try {
            getPackageInfo(name, 0).sharedUserId != null
        } catch (_: PackageManager.NameNotFoundException) {
            true
        }
    }
}

/**
 * Daily totals only. The order and times of single questions are never stored. Questions first add
 * up in memory, so that the database is written every few seconds at most.
 */
internal class DomainStore private constructor(context: Context) : SQLiteOpenHelper(context, "domains.db", null, 2) {
    private data class Key(val owner: String?, val domain: String, val day: Long)

    private val waiting = LinkedHashMap<Key, Int>()
    private val revisions = MutableStateFlow(0)
    val revision: StateFlow<Int> = revisions.asStateFlow()

    @Volatile
    var runningSince: Long? = null
        set(value) {
            field = value
            revisions.update { it + 1 }
        }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE lookup (owner TEXT NOT NULL, domain TEXT NOT NULL, day INTEGER NOT NULL, " +
                "count INTEGER NOT NULL, PRIMARY KEY (owner, domain, day))"
        )
    }

    /** Version 1 existed only in test builds and also stored the time of the last question. */
    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE lookup")
        onCreate(db)
    }

    fun record(owner: String?, domain: String, at: Long = System.currentTimeMillis()) {
        synchronized(waiting) { waiting.merge(Key(owner, domain, day(at)), 1, Int::plus) }
    }

    /** Synchronized with [clear], so that deleted records cannot be written back. */
    @Synchronized
    fun flush(now: Long = System.currentTimeMillis()) {
        val counts = synchronized(waiting) { waiting.toMap().also { waiting.clear() } }
        if (counts.isEmpty()) return
        ignoringDatabaseErrors {
            writableDatabase.transaction {
                for ((key, count) in counts) {
                    val row = arrayOf<Any>(key.owner.orEmpty(), key.domain, key.day)
                    execSQL("INSERT OR IGNORE INTO lookup VALUES (?, ?, ?, 0)", row)
                    execSQL(
                        "UPDATE lookup SET count = count + ? WHERE owner = ? AND domain = ? AND day = ?",
                        arrayOf<Any>(count, *row)
                    )
                }
            }
        }
        deleteExpired(now)
        revisions.update { it + 1 }
    }

    fun deleteExpired(now: Long) = ignoringDatabaseErrors {
        writableDatabase.delete("lookup", "day <= ?", arrayOf(oldestDay(now).toString()))
    }

    /** Totals for the retention period, the most frequent first. Null when they could not be read. */
    fun recent(now: Long): List<DomainLookups>? = ignoringDatabaseErrors {
        readableDatabase.rawQuery(
            "SELECT owner, domain, sum(count) FROM lookup WHERE day > ? GROUP BY owner, domain ORDER BY sum(count) DESC, domain",
            arrayOf(oldestDay(now).toString())
        ).use { rows ->
            buildList {
                while (rows.moveToNext()) add(DomainLookups(rows.getString(0).ifEmpty { null }, rows.getString(1), rows.getInt(2)))
            }
        }
    }

    /** Totals for each day of the retention period. Null when they could not be read. */
    fun days(now: Long): Map<LocalDate, DomainDay>? = ignoringDatabaseErrors {
        readableDatabase.rawQuery(
            "SELECT day, owner, domain FROM lookup WHERE day > ?", arrayOf(oldestDay(now).toString())
        ).use { rows ->
            buildList {
                while (rows.moveToNext()) add(Triple(rows.getLong(0), rows.getString(1), rows.getString(2)))
            }
        }.groupBy { it.first }.map { (day, lookups) ->
            LocalDate.ofEpochDay(day) to DomainDay(
                apps = lookups.map { it.second }.filter { it.isNotEmpty() }.distinct().size,
                domains = lookups.map { it.third }.distinct().size,
                adDomains = lookups.map { it.third }.distinct().count { knownService(it)?.kind == ServiceKind.ADS }
            )
        }.toMap()
    }

    /** False when the stored records are still there. */
    @Synchronized
    fun clear(): Boolean {
        synchronized(waiting) { waiting.clear() }
        val cleared = ignoringDatabaseErrors { writableDatabase.delete("lookup", null, null) }
        revisions.update { it + 1 }
        return cleared != null
    }

    private fun day(at: Long) = Instant.ofEpochMilli(at).atZone(ZoneId.systemDefault()).toLocalDate().toEpochDay()
    private fun oldestDay(now: Long) = day(now) - DOMAIN_RETENTION.toDays()

    companion object {
        @Volatile
        private var instance: DomainStore? = null

        fun get(context: Context): DomainStore = instance ?: synchronized(this) {
            instance ?: DomainStore(context.applicationContext).also { instance = it }
        }
    }
}
