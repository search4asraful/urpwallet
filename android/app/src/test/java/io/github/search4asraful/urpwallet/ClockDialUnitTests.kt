package io.github.search4asraful.urpwallet

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntSize
import io.github.search4asraful.urpwallet.ui.components.ClockField
import io.github.search4asraful.urpwallet.ui.components.clockValueFromOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.math.cos
import kotlin.math.sin

class ClockDialUnitTests {
    private val face = IntSize(248, 248)

    private fun pointAt(degrees: Double, radiusFraction: Double = 0.75): Offset {
        val centre = 124f
        val radius = (centre * radiusFraction).toFloat()
        val radians = Math.toRadians(degrees)
        return Offset(
            centre + sin(radians).toFloat() * radius,
            centre - cos(radians).toFloat() * radius
        )
    }

    @Test
    fun mapsClockFaceAnglesToHours() {
        assertEquals(12, clockValueFromOffset(pointAt(0.0), face, ClockField.HOUR))
        assertEquals(1, clockValueFromOffset(pointAt(30.0), face, ClockField.HOUR))
        assertEquals(3, clockValueFromOffset(pointAt(90.0), face, ClockField.HOUR))
        assertEquals(6, clockValueFromOffset(pointAt(180.0), face, ClockField.HOUR))
        assertEquals(9, clockValueFromOffset(pointAt(270.0), face, ClockField.HOUR))
        assertEquals(12, clockValueFromOffset(pointAt(359.0), face, ClockField.HOUR))
    }

    @Test
    fun mapsClockFaceAnglesToMinutes() {
        assertEquals(0, clockValueFromOffset(pointAt(0.0), face, ClockField.MINUTE))
        assertEquals(15, clockValueFromOffset(pointAt(90.0), face, ClockField.MINUTE))
        assertEquals(30, clockValueFromOffset(pointAt(180.0), face, ClockField.MINUTE))
        assertEquals(45, clockValueFromOffset(pointAt(270.0), face, ClockField.MINUTE))
        assertEquals(59, clockValueFromOffset(pointAt(354.0), face, ClockField.MINUTE))
    }

    @Test
    fun ignoresCentreAndOutOfRangeTouches() {
        assertNull(clockValueFromOffset(Offset(124f, 124f), face, ClockField.HOUR))
        assertNull(clockValueFromOffset(pointAt(90.0, 1.5), face, ClockField.MINUTE))
    }
}
