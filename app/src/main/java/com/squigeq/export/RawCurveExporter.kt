package com.squigeq.export

import com.squigeq.model.Curve
import java.util.Locale

/** REW-compatible raw frequency response export. */
object RawCurveExporter {

    fun rewText(
        title: String,
        source: String,
        target: String,
        curve: Curve,
    ): String = buildString {
        append("* SquigEQ raw measurement\n")
        append("* Model: ").append(header(title)).append('\n')
        append("* Database: ").append(header(source)).append('\n')
        append("* Target in app: ").append(header(target)).append('\n')
        append("* Frequency(Hz)\tSPL(dB)\n")
        for (point in curve.points) {
            append(String.format(Locale.US, "%.2f\t%.3f\n", point.freq, point.db))
        }
    }

    private fun header(value: String): String =
        value.replace('\n', ' ').replace('\r', ' ').trim()
}
