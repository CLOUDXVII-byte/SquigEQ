package com.squigeq.export

import com.squigeq.data.CurveParser
import com.squigeq.data.ImportedTargetCodec
import com.squigeq.data.ImportedTargetParser
import com.squigeq.data.targetDisplayName
import com.squigeq.model.Curve
import com.squigeq.model.Point
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ImportExportTest {

    private val curve = Curve(
        listOf(
            Point(20.0, 82.5),
            Point(50.0, 85.0),
            Point(100.0, 88.25),
            Point(200.0, 90.0),
            Point(500.0, 92.0),
            Point(1000.0, 95.0),
            Point(2000.0, 94.0),
            Point(5000.0, 92.0),
            Point(10000.0, 90.0),
            Point(20000.0, 85.0),
        ),
    )

    @Test
    fun rawExportRoundTripsThroughTheImporter() {
        val text = RawCurveExporter.rewText("Test model", "Test DB", "Imported · Other", curve)
        assertTrue(text.startsWith("* SquigEQ raw measurement"))
        assertTrue(text.contains("Frequency(Hz)\tSPL(dB)"))

        val parsed = CurveParser.parse(text)
        assertEquals(curve.points.size, parsed.points.size)
        curve.points.forEachIndexed { index, point ->
            assertEquals(point.freq, parsed.points[index].freq, 0.01)
            assertEquals(point.db, parsed.points[index].db, 0.001)
        }

        val target = ImportedTargetParser.parse("Other Headphone.txt", text)
        assertNotNull(target)
        assertEquals("Imported · Other Headphone", target!!.label)
        assertEquals("Other Headphone", target.displayName)
        assertEquals(10, target.pointCount)
        assertEquals(0.0, target.curve.normalizedAt(1000.0).relativeAt(1000.0), 1e-9)
    }

    @Test
    fun importedTargetParserReadsCsvWithHeader() {
        val csv = buildString {
            appendLine("Frequency,SPL")
            listOf(20, 50, 100, 200, 500, 1000, 2000, 5000, 10000, 20000)
                .forEachIndexed { index, freq -> appendLine("$freq,${80 + index}") }
        }
        val target = ImportedTargetParser.parse("CSV Target.csv", csv)
        assertNotNull(target)
        assertEquals("Imported · CSV Target", target!!.label)
        assertEquals(10, target.pointCount)
    }

    @Test
    fun importedTargetParserRejectsUnusableText() {
        assertNull(ImportedTargetParser.parse("empty.txt", ""))
        assertNull(ImportedTargetParser.parse("short.txt", "20 80\n1000 90\n"))
        assertNull(ImportedTargetParser.parse("narrow.txt", "1000 90\n2000 91\n"))
    }

    @Test
    fun importedTargetCodecRoundTrips() {
        val target = ImportedTargetParser.parse(
            "Other Headphone.txt",
            RawCurveExporter.rewText("x", "y", "z", curve),
        )!!
        val encoded = ImportedTargetCodec.encode(listOf(target))
        val decoded = ImportedTargetCodec.decode(encoded)
        assertEquals(1, decoded.size)
        assertEquals(target.label, decoded[0].label)
        assertEquals(target.displayName, decoded[0].displayName)
        assertEquals(target.pointCount, decoded[0].pointCount)
        assertEquals(target.curve.valueAt(1000.0), decoded[0].curve.valueAt(1000.0), 1e-9)
    }

    @Test
    fun targetDisplayNameStripsTheImportedPrefix() {
        assertEquals("Other Headphone", targetDisplayName("Imported · Other Headphone"))
        assertEquals("Harman 2019 IEM", targetDisplayName("Harman 2019 IEM"))
    }
}
