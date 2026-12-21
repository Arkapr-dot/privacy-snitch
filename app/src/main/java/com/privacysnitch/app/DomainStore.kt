package com.privacysnitch.app

import android.content.Context
import android.content.pm.PackageManager
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.core.database.sqlite.transaction
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

internal val DOMAIN_RETENTION: Duration = Duration.ofDays(7)

/** Questions for one domain by one owner. A null owner means Android did not name the app. */
internal data class DomainLookups(val owner: String?, val domain: String, val count: Int, val lastAt: Long)

private const val UIDS_PER_USER = 100_000
private val SANDBOX_APP_IDS = 20_000..29_999

/** The part of a UID that is the same for every user of the phone. */
internal fun appId(uid: Int): Int = uid % UIDS_PER_USER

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

/** Adds questions up in memory, so that the database is written every few seconds at most. */
internal class LookupBuffer {
    private val counts = LinkedHashMap<Pair<String?, String>, DomainLookups>()

    @Synchronized
    fun add(owner: String?, domain: String, at: Long) {
        val key = owner to domain
        counts[key] = DomainLookups(owner, domain, (counts[key]?.count ?: 0) + 1, at)
    }

    @Synchronized
    fun drain(): List<DomainLookups> = counts.values.toList().also { counts.clear() }
}

/** Daily totals only. The order and exact times of single questions are never stored. */
internal class DomainStore private constructor(context: Context) : SQLiteOpenHelper(context, "domains.db", null, 1) {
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
                "count INTEGER NOT NULL, last INTEGER NOT NULL, PRIMARY KEY (owner, domain, day))"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    fun add(lookups: List<DomainLookups>) {
        if (lookups.isEmpty()) return
        writableDatabase.transaction {
            for (lookup in lookups) {
                val key = arrayOf<Any>(lookup.owner.orEmpty(), lookup.domain, day(lookup.lastAt))
                execSQL("INSERT OR IGNORE INTO lookup VALUES (?, ?, ?, 0, 0)", key)
                execSQL(
                    "UPDATE lookup SET count = count + ?, last = max(last, ?) WHERE owner = ? AND domain = ? AND day = ?",
                    arrayOf<Any>(lookup.count, lookup.lastAt, *key)
                )
            }
        }
        deleteExpired(lookups.maxOf { it.lastAt })
        revisions.update { it + 1 }
    }

    fun deleteExpired(now: Long) {
        writableDatabase.delete("lookup", "day <= ?", arrayOf(oldestDay(now).toString()))
    }

    /** Totals for the retention period, the most recent first. */
    fun recent(now: Long): List<DomainLookups> = readableDatabase.rawQuery(
        "SELECT owner, domain, sum(count), max(last) FROM lookup WHERE day > ? GROUP BY owner, domain ORDER BY max(last) DESC",
        arrayOf(oldestDay(now).toString())
    ).use { rows ->
        buildList {
            while (rows.moveToNext()) {
                add(DomainLookups(rows.getString(0).ifEmpty { null }, rows.getString(1), rows.getInt(2), rows.getLong(3)))
            }
        }
    }

    fun clear() {
        writableDatabase.delete("lookup", null, null)
        revisions.update { it + 1 }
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
