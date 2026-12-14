package com.squigeq.data

import com.squigeq.model.Curve

const val IMPORTED_TARGET_PREFIX = "Imported · "

data class ImportedTarget(
    val label: String,
    val displayName: String,
    val curve: Curve,
) {
    val pointCount: Int get() = curve.points.size
    val minFreq: Double get() = curve.points.first().freq
    val maxFreq: Double get() = curve.points.last().freq
}

fun importedTargetLabel(displayName: String): String = "$IMPORTED_TARGET_PREFIX$displayName"

fun targetDisplayName(target: String): String =
    target.removePrefix(IMPORTED_TARGET_PREFIX).ifBlank { "Flat (0 dB)" }

/**
 * Turns any REW-style frequency response file into a target curve. The file can
 * be a SquigEQ raw export, a Squiglink measurement, or a generic `freq SPL`
 * text/CSV file. Frequencies are sorted and duplicate points are averaged by
 * [CurveParser]; the target is normalised to 1 kHz when it is loaded.
 */
object ImportedTargetParser {
    const val MIN_POINTS = 8
    private const val MAX_START_HZ = 200.0
    private const val MIN_END_HZ = 5_000.0

    fun parse(fileName: String, text: String): ImportedTarget? {
        val points = runCatching { CurveParser.parsePoints(text) }.getOrNull() ?: return null
        if (points.size < MIN_POINTS) return null
        if (points.first().freq > MAX_START_HZ || points.last().freq < MIN_END_HZ) return null
        val curve = runCatching { Curve(points) }.getOrNull() ?: return null
        val display = displayName(fileName)
        return ImportedTarget(importedTargetLabel(display), display, curve)
    }

    private fun displayName(fileName: String): String {
        val base = fileName
            .substringAfterLast('/')
            .substringAfterLast('\\')
            .substringBeforeLast('.')
            .trim()
            .replace(Regex("\\s+"), " ")
            .take(64)
        return base.ifBlank { "Custom target" }
    }
}
