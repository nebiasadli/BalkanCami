package com.balkancami.app.widget

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.text.FontWeight
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider

/** Widget palette mirrors the corporate theme. */
object WidgetTheme {
    val Background = Color(0xFF052D25)
    val Surface = Color(0xFF103E34)
    val Card = Color(0xFF153F35)
    val Gold = Color(0xFFD4AF37)
    val GoldLight = Color(0xFFF5D98A)
    val TextPrimary = Color(0xFFF7F4E8)
    val TextSecondary = Color(0xFFB9CDBF)
    val TextMuted = Color(0xFF829D91)

    val titleStyle = TextStyle(
        color = ColorProvider(GoldLight),
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold,
    )

    val subtitleStyle = TextStyle(
        color = ColorProvider(TextMuted),
        fontSize = 11.sp,
        fontWeight = FontWeight.Normal,
    )

    val labelStyle = TextStyle(
        color = ColorProvider(TextSecondary),
        fontSize = 12.sp,
        fontWeight = FontWeight.Normal,
    )

    val valueStyle = TextStyle(
        color = ColorProvider(Gold),
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
    )

    val nextLabelStyle = TextStyle(
        color = ColorProvider(TextPrimary),
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
    )

    val countdownStyle = TextStyle(
        color = ColorProvider(GoldLight),
        fontSize = 26.sp,
        fontWeight = FontWeight.Bold,
    )

    val smallCountdownStyle = TextStyle(
        color = ColorProvider(GoldLight),
        fontSize = 18.sp,
        fontWeight = FontWeight.Bold,
    )

    val nextTimeStyle = TextStyle(
        color = ColorProvider(GoldLight),
        fontSize = 20.sp,
        fontWeight = FontWeight.Bold,
    )

    val nextCellStyle = TextStyle(
        color = ColorProvider(GoldLight),
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
    )

    val padding = 14.dp
    val corner = 20.dp
}
