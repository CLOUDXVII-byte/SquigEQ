package com.squigeq.data

import android.content.Context
import com.squigeq.model.Curve
import com.squigeq.model.Point
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class ImportedTargetStore(context: Context) {
    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(): List<ImportedTarget> =
        prefs.getString(KEY_TARGETS, null)
            ?.let { runCatching { ImportedTargetCodec.decode(it) }.getOrNull() }
            .orEmpty()

    fun save(targets: List<ImportedTarget>) {
        prefs.edit().putString(KEY_TARGETS, ImportedTargetCodec.encode(targets)).apply()
    }

    fun loadLastTarget(): String? = prefs.getString(KEY_LAST_TARGET, null)

    fun saveLastTarget(name: String) {
        prefs.edit().putString(KEY_LAST_TARGET, name).apply()
    }

    companion object {
        const val MAX_TARGETS = 16
        private const val PREFS = "squigeq_targets"
        private const val KEY_TARGETS = "imported_targets"
        private const val KEY_LAST_TARGET = "last_target"
    }
}

object ImportedTargetCodec {
    private val json = Json { ignoreUnknownKeys = true }

    fun encode(targets: List<ImportedTarget>): String =
        json.encodeToString(targets.map { target ->
            StoredTarget(
                label = target.label,
                displayName = target.displayName,
                points = target.curve.points.map { StoredPoint(it.freq, it.db) },
            )
        })

    fun decode(text: String): List<ImportedTarget> =
        json.decodeFromString<List<StoredTarget>>(text).mapNotNull { stored ->
            val points = stored.points
                .filter { it.freq.isFinite() && it.freq > 0.0 && it.db.isFinite() }
                .map { Point(it.freq, it.db) }
            if (points.size < 2) {
                null
            } else {
                runCatching {
                    ImportedTarget(stored.label, stored.displayName, Curve(points))
                }.getOrNull()
            }
        }

    @Serializable
    private data class StoredTarget(
        val label: String,
        val displayName: String,
        val points: List<StoredPoint>,
    )

    @Serializable
    private data class StoredPoint(val freq: Double, val db: Double)
}
