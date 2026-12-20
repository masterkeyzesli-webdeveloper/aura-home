package com.esli.aurahome.ui

import android.content.Context
import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.esli.aurahome.data.ClockMode
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

val AuraBlue = Color(0xFF0A84FF)
val AuraGreen = Color(0xFF30D158)
val AuraRed = Color(0xFFFF3B30)
val AuraOrange = Color(0xFFFF9F0A)
val AuraYellow = Color(0xFFFFD60A)
val AuraPurple = Color(0xFFBF5AF2)
val AuraTeal = Color(0xFF64D2FF)
val AuraPink = Color(0xFFFF375F)
val AuraIndigo = Color(0xFF5E5CE6)

val LabelShadow = Shadow(
    color = Color.Black.copy(alpha = 0.78f),
    offset = Offset(0f, 1.6f),
    blurRadius = 6f
)

val AppLabelStyle = TextStyle(
    color = Color.White,
    fontSize = 12.sp,
    lineHeight = 15.sp,
    fontWeight = FontWeight.Medium,
    textAlign = TextAlign.Center,
    shadow = LabelShadow
)

val WidgetTextShadow = Shadow(
    color = Color.Black.copy(alpha = 0.28f),
    offset = Offset(0f, 1.2f),
    blurRadius = 4f
)

/** Frosted glass fill for the dock, widgets and tiles. */
fun glassBrush(dark: Boolean, strong: Boolean = false): Brush {
    val boost = if (strong) 0.10f else 0f
    return if (dark) {
        Brush.verticalGradient(
            listOf(
                Color(0xFF1C1C1E).copy(alpha = 0.58f + boost),
                Color(0xFF1C1C1E).copy(alpha = 0.44f + boost)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = 0.42f + boost),
                Color.White.copy(alpha = 0.26f + boost)
            )
        )
    }
}

fun glassBorder(dark: Boolean): Color =
    if (dark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.58f)

fun Modifier.glass(dark: Boolean, shape: Shape, strong: Boolean = false): Modifier =
    this
        .clip(shape)
        .background(glassBrush(dark, strong), shape)
        .border(0.9.dp, glassBorder(dark), shape)

@Composable
fun rememberNow(periodMs: Long = 1000L): State<Date> =
    produceState(initialValue = Date(), periodMs) {
        while (true) {
            delay(periodMs)
            value = Date()
        }
    }

fun formatTime(date: Date, context: Context, force24Hour: Boolean? = null): String {
    val is24Hour = force24Hour ?: DateFormat.is24HourFormat(context)
    val pattern = if (is24Hour) "H:mm" else "h:mm"
    return SimpleDateFormat(pattern, Locale.getDefault()).format(date)
}

fun ClockMode.force24Hour(): Boolean? = when (this) {
    ClockMode.SYSTEM -> null
    ClockMode.H12 -> false
    ClockMode.H24 -> true
}

fun formatDate(date: Date): String =
    SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(date)
