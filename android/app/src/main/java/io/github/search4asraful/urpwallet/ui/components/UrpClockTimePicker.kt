package io.github.search4asraful.urpwallet.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.search4asraful.urpwallet.ui.theme.LocalUrpColors
import io.github.search4asraful.urpwallet.ui.theme.UrpTextStyles
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private val DialSize = 256.dp
private val DialLabelRadius = 88.dp
private val DialLabelBox = 34.dp
private val DialSelectionSize = 38.dp

internal enum class ClockField { HOUR, MINUTE }

/**
 * Maps a point on the clock face to a 12-hour or 60-minute value.
 * Angle 0 is at 12 o'clock and grows clockwise. Returns null for the centre
 * hole or for taps outside the face so stray touches do not jump the time.
 */
internal fun clockValueFromOffset(position: Offset, size: IntSize, field: ClockField): Int? {
    val centreX = size.width / 2f
    val centreY = size.height / 2f
    val dx = position.x - centreX
    val dy = centreY - position.y
    val radius = minOf(centreX, centreY)
    val distance = hypot(dx, dy)
    if (radius <= 0f || distance < radius * 0.18f || distance > radius * 1.08f) return null

    val degrees = (Math.toDegrees(atan2(dx, dy).toDouble()) + 360.0) % 360.0
    return if (field == ClockField.HOUR) {
        val hour = (degrees / 30.0).roundToInt() % 12
        if (hour == 0) 12 else hour
    } else {
        (degrees / 6.0).roundToInt() % 60
    }
}

private fun dialOffset(angleDegrees: Float, radius: Dp): DpOffset =
    DpOffset(
        x = (radius.value * sin(Math.toRadians(angleDegrees.toDouble()))).toFloat().dp,
        y = (-radius.value * cos(Math.toRadians(angleDegrees.toDouble()))).toFloat().dp
    )

/**
 * Analogue clock time picker using the app's palette tokens. Selecting an hour
 * advances to minutes; the hour/minute segments and AM/PM pills remain tappable.
 */
@Composable
internal fun UrpClockTimePicker(
    hour24: Int,
    minute: Int,
    onTimeChange: (hour24: Int, minute: Int) -> Unit
) {
    val colors = LocalUrpColors.current
    var field by remember { mutableStateOf(ClockField.HOUR) }

    val hour24Ref = rememberUpdatedState(hour24)
    val minuteRef = rememberUpdatedState(minute)
    val fieldRef = rememberUpdatedState(field)
    val onTimeChangeRef = rememberUpdatedState(onTimeChange)
    val onFieldChangeRef = rememberUpdatedState { value: ClockField -> field = value }

    val isPm = hour24 >= 12
    val hour12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    val selectedValue = if (field == ClockField.HOUR) hour12 else minute
    val selectedAngle = selectedValue * if (field == ClockField.HOUR) 30f else 6f

    fun applyPoint(point: Offset, size: IntSize): Boolean {
        val value = clockValueFromOffset(point, size, fieldRef.value) ?: return false
        if (fieldRef.value == ClockField.HOUR) {
            val currentIsPm = hour24Ref.value >= 12
            val newHour = if (currentIsPm) {
                if (value == 12) 12 else value + 12
            } else {
                if (value == 12) 0 else value
            }
            onTimeChangeRef.value(newHour, minuteRef.value)
        } else {
            onTimeChangeRef.value(hour24Ref.value, value)
        }
        return true
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Digital readout: hour/minute segments switch the dial mode.
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(colors.cardSurfaceSubtle)
                .border(1.dp, colors.cardBorder, RoundedCornerShape(18.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ClockSegment(
                    value = String.format(Locale.US, "%02d", hour12),
                    active = field == ClockField.HOUR,
                    onClick = { field = ClockField.HOUR }
                )
                Text(
                    text = ":",
                    style = UrpTextStyles.amountLarge.copy(fontSize = 26.sp),
                    color = colors.textMuted
                )
                ClockSegment(
                    value = String.format(Locale.US, "%02d", minute),
                    active = field == ClockField.MINUTE,
                    onClick = { field = ClockField.MINUTE }
                )
            }

            Row(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(colors.cardSurface)
                    .border(1.dp, colors.cardBorder, CircleShape)
                    .padding(3.dp)
            ) {
                listOf(false to "AM", true to "PM").forEach { (pm, label) ->
                    val active = isPm == pm
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (active) colors.invertedSurface else Color.Transparent)
                            .clickable {
                                if (active) return@clickable
                                onTimeChange((hour24 + 12) % 24, minute)
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (active) colors.onInvertedSurface else colors.textMuted
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .size(DialSize)
                .clip(CircleShape)
                .background(colors.cardSurfaceSubtle)
                .border(1.dp, colors.cardBorder, CircleShape)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        down.consume()
                        val startedOnHour = fieldRef.value == ClockField.HOUR
                        var applied = applyPoint(down.position, size)
                        while (true) {
                            val event = awaitPointerEvent()
                            val active = event.changes.filter { it.pressed }
                            if (active.isEmpty()) break
                            active.forEach { change ->
                                change.consume()
                                if (applyPoint(change.position, size)) applied = true
                            }
                        }
                        if (startedOnHour && applied && fieldRef.value == ClockField.HOUR) {
                            onFieldChangeRef.value(ClockField.MINUTE)
                        }
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = size.minDimension / 2f
                val outer = radius - 6.dp.toPx()
                for (tick in 0 until 60) {
                    val angle = Math.toRadians(tick * 6.0)
                    val major = tick % 5 == 0
                    val inner = outer - if (major) 8.dp.toPx() else 4.dp.toPx()
                    val start = Offset(
                        center.x + sin(angle).toFloat() * inner,
                        center.y - cos(angle).toFloat() * inner
                    )
                    val end = Offset(
                        center.x + sin(angle).toFloat() * outer,
                        center.y - cos(angle).toFloat() * outer
                    )
                    drawLine(
                        color = if (major) colors.textMuted else colors.cardBorder,
                        start = start,
                        end = end,
                        strokeWidth = if (major) 1.5.dp.toPx() else 1.dp.toPx()
                    )
                }

                val handAngle = Math.toRadians(selectedAngle.toDouble())
                val handLength = DialLabelRadius.toPx()
                val handEnd = Offset(
                    center.x + sin(handAngle).toFloat() * handLength,
                    center.y - cos(handAngle).toFloat() * handLength
                )
                drawLine(
                    color = colors.primary,
                    start = center,
                    end = handEnd,
                    strokeWidth = 2.dp.toPx()
                )
                drawCircle(color = colors.primary, radius = 5.dp.toPx(), center = center)
            }

            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                val labels = if (field == ClockField.HOUR) {
                    (1..12).map { it.toString() to it * 30f }
                } else {
                    (0 until 60 step 5).map {
                        String.format(Locale.US, "%02d", it) to it.toFloat() * 6f
                    }
                }
                labels.forEach { (label, angle) ->
                    val value = if (field == ClockField.HOUR) (angle / 30f).roundToInt() else (angle / 6f).roundToInt()
                    if (value != selectedValue) {
                        val offset = dialOffset(angle, DialLabelRadius)
                        Box(
                            modifier = Modifier
                                .size(DialLabelBox)
                                .offset(x = offset.x, y = offset.y),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = UrpTextStyles.amountSmall.copy(fontSize = 14.sp),
                                color = colors.textPrimary
                            )
                        }
                    }
                }

                val selectedOffset = dialOffset(selectedAngle, DialLabelRadius)
                Box(
                    modifier = Modifier
                        .size(DialSelectionSize)
                        .offset(x = selectedOffset.x, y = selectedOffset.y)
                        .clip(CircleShape)
                        .background(colors.invertedSurface),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (field == ClockField.HOUR) {
                            hour12.toString()
                        } else {
                            String.format(Locale.US, "%02d", minute)
                        },
                        style = UrpTextStyles.amountSmall.copy(fontSize = 14.sp),
                        fontWeight = FontWeight.Bold,
                        color = colors.onInvertedSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun ClockSegment(value: String, active: Boolean, onClick: () -> Unit) {
    val colors = LocalUrpColors.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (active) colors.invertedSurface else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = value,
            style = UrpTextStyles.amountLarge.copy(fontSize = 26.sp),
            color = if (active) colors.onInvertedSurface else colors.textMuted
        )
    }
}
