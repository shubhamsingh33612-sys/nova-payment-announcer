package com.nova.paymentannouncer.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.math.BigDecimal

/**
 * On-device SQLite database storing local notification alert history.
 * Avoids KSP/Room version drift so the project builds cleanly on any Android Studio version.
 */
class PaymentHistoryStore(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    DB_NAME,
    null,
    DB_VERSION
) {
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _alerts = MutableStateFlow<List<PaymentAlert>>(emptyList())
    val alerts: StateFlow<List<PaymentAlert>> = _alerts.asStateFlow()

    init {
        ioScope.launch {
            _alerts.value = queryLatest()
        }
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE $TABLE_ALERTS (
                $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COL_APP_PKG TEXT NOT NULL,
                $COL_APP_NAME TEXT NOT NULL,
                $COL_AMOUNT TEXT NOT NULL,
                $COL_SENDER TEXT,
                $COL_SPOKEN TEXT NOT NULL,
                $COL_RAW TEXT NOT NULL,
                $COL_FINGERPRINT TEXT NOT NULL,
                $COL_TIMESTAMP INTEGER NOT NULL,
                $COL_ANNOUNCED INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_alerts_ts ON $TABLE_ALERTS($COL_TIMESTAMP DESC)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Additive schema migrations go here when DB_VERSION increments.
    }

    fun record(alert: PaymentAlert) {
        ioScope.launch {
            val db = writableDatabase
            val values = ContentValues().apply {
                put(COL_APP_PKG, alert.appPackage)
                put(COL_APP_NAME, alert.appName)
                put(COL_AMOUNT, alert.amount.toPlainString())
                put(COL_SENDER, alert.senderName)
                put(COL_SPOKEN, alert.spokenText)
                put(COL_RAW, alert.rawSummary.take(240))
                put(COL_FINGERPRINT, alert.fingerprint)
                put(COL_TIMESTAMP, alert.timestampMillis)
                put(COL_ANNOUNCED, if (alert.announced) 1 else 0)
            }
            db.insert(TABLE_ALERTS, null, values)
            trimOldRows(db)
            _alerts.value = queryLatest()
        }
    }

    fun clearAll() {
        ioScope.launch {
            writableDatabase.delete(TABLE_ALERTS, null, null)
            _alerts.value = emptyList()
        }
    }

    private fun trimOldRows(db: SQLiteDatabase) {
        db.execSQL(
            """
            DELETE FROM $TABLE_ALERTS
            WHERE $COL_ID NOT IN (
                SELECT $COL_ID FROM $TABLE_ALERTS
                ORDER BY $COL_TIMESTAMP DESC
                LIMIT $MAX_HISTORY_ROWS
            )
            """.trimIndent()
        )
    }

    private fun queryLatest(): List<PaymentAlert> {
        val list = mutableListOf<PaymentAlert>()
        readableDatabase.query(
            TABLE_ALERTS,
            null,
            null,
            null,
            null,
            null,
            "$COL_TIMESTAMP DESC",
            MAX_HISTORY_ROWS.toString()
        ).use { cursor ->
            val idIdx = cursor.getColumnIndexOrThrow(COL_ID)
            val pkgIdx = cursor.getColumnIndexOrThrow(COL_APP_PKG)
            val nameIdx = cursor.getColumnIndexOrThrow(COL_APP_NAME)
            val amtIdx = cursor.getColumnIndexOrThrow(COL_AMOUNT)
            val senderIdx = cursor.getColumnIndexOrThrow(COL_SENDER)
            val spokenIdx = cursor.getColumnIndexOrThrow(COL_SPOKEN)
            val rawIdx = cursor.getColumnIndexOrThrow(COL_RAW)
            val fpIdx = cursor.getColumnIndexOrThrow(COL_FINGERPRINT)
            val tsIdx = cursor.getColumnIndexOrThrow(COL_TIMESTAMP)
            val annIdx = cursor.getColumnIndexOrThrow(COL_ANNOUNCED)

            while (cursor.moveToNext()) {
                val parsedAmount = try {
                    BigDecimal(cursor.getString(amtIdx))
                } catch (_: Exception) {
                    BigDecimal.ZERO
                }
                list.add(
                    PaymentAlert(
                        id = cursor.getLong(idIdx),
                        appPackage = cursor.getString(pkgIdx),
                        appName = cursor.getString(nameIdx),
                        amount = parsedAmount,
                        senderName = if (cursor.isNull(senderIdx)) null else cursor.getString(senderIdx),
                        spokenText = cursor.getString(spokenIdx),
                        rawSummary = cursor.getString(rawIdx),
                        fingerprint = cursor.getString(fpIdx),
                        timestampMillis = cursor.getLong(tsIdx),
                        announced = cursor.getInt(annIdx) == 1
                    )
                )
            }
        }
        return list
    }

    companion object {
        private const val DB_NAME = "nova_payment_history.db"
        private const val DB_VERSION = 1
        private const val TABLE_ALERTS = "payment_alerts"
        private const val MAX_HISTORY_ROWS = 500

        private const val COL_ID = "id"
        private const val COL_APP_PKG = "app_package"
        private const val COL_APP_NAME = "app_name"
        private const val COL_AMOUNT = "amount"
        private const val COL_SENDER = "sender_name"
        private const val COL_SPOKEN = "spoken_text"
        private const val COL_RAW = "raw_summary"
        private const val COL_FINGERPRINT = "fingerprint"
        private const val COL_TIMESTAMP = "timestamp_ms"
        private const val COL_ANNOUNCED = "announced"
    }
}
