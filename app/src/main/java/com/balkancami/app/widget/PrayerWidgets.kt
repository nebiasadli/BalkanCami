package com.balkancami.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.balkancami.app.MainActivity
import com.balkancami.app.domain.model.PrayerType

/** Dark emerald surface shared by the three widget sizes. */
private fun widgetSurface(): GlanceModifier = GlanceModifier
    .fillMaxSize()
    .background(ColorProvider(WidgetTheme.Background))
    .cornerRadius(WidgetTheme.corner)
    .padding(WidgetTheme.padding)
    .clickable(actionStartActivity<MainActivity>())

class SmallPrayerWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = WidgetDataLoader.load(context)
        provideContent { SmallContent(data) }
    }
}

class MediumPrayerWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = WidgetDataLoader.load(context)
        provideContent { MediumContent(data) }
    }
}

class LargePrayerWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val data = WidgetDataLoader.load(context)
        provideContent { LargeContent(data) }
    }
}

@Composable
private fun SmallContent(data: PrayerWidgetData) {
    Column(modifier = widgetSurface()) {
        Text(text = data.mosqueName, style = WidgetTheme.titleStyle, maxLines = 1)
        Spacer(modifier = GlanceModifier.height(4.dp))
        if (data.hasData && data.nextType != null) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = data.nextName,
                    style = WidgetTheme.nextLabelStyle,
                    maxLines = 1,
                    modifier = GlanceModifier.defaultWeight(),
                )
                Text(text = data.nextTime, style = WidgetTheme.valueStyle, maxLines = 1)
            }
            Spacer(modifier = GlanceModifier.height(2.dp))
            Text(text = data.remaining, style = WidgetTheme.smallCountdownStyle, maxLines = 1)
        } else {
            Text(text = data.emptyText, style = WidgetTheme.subtitleStyle, maxLines = 2)
        }
    }
}

@Composable
private fun MediumContent(data: PrayerWidgetData) {
    Column(modifier = widgetSurface()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = data.mosqueName,
                style = WidgetTheme.titleStyle,
                maxLines = 1,
                modifier = GlanceModifier.defaultWeight(),
            )
            Text(text = data.dateText, style = WidgetTheme.subtitleStyle, maxLines = 1)
        }
        Spacer(modifier = GlanceModifier.height(6.dp))
        if (data.hasData) {
            PrayerGrid(data)
        } else {
            Text(text = data.emptyText, style = WidgetTheme.subtitleStyle, maxLines = 2)
        }
    }
}

@Composable
private fun LargeContent(data: PrayerWidgetData) {
    Column(modifier = widgetSurface()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(text = data.mosqueName, style = WidgetTheme.titleStyle, maxLines = 1)
                Text(text = data.city, style = WidgetTheme.subtitleStyle, maxLines = 1)
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(text = data.dateText, style = WidgetTheme.subtitleStyle, maxLines = 1)
                if (data.hijriText.isNotBlank()) {
                    Text(text = data.hijriText, style = WidgetTheme.subtitleStyle, maxLines = 1)
                }
            }
        }
        Spacer(modifier = GlanceModifier.height(8.dp))
        if (data.hasData) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(text = data.nextName, style = WidgetTheme.labelStyle, maxLines = 1)
                    Text(text = data.nextTime, style = WidgetTheme.nextTimeStyle, maxLines = 1)
                }
                Text(text = data.remaining, style = WidgetTheme.countdownStyle, maxLines = 1)
            }
            Spacer(modifier = GlanceModifier.height(8.dp))
            PrayerGrid(data)
        } else {
            Text(text = data.emptyText, style = WidgetTheme.subtitleStyle, maxLines = 3)
        }
    }
}

/** Two rows of three cells keeps the times readable on every launcher grid. */
@Composable
private fun PrayerGrid(data: PrayerWidgetData) {
    val rows = PrayerType.ordered.chunked(3)
    Column(modifier = GlanceModifier.fillMaxWidth()) {
        rows.forEachIndexed { index, chunk ->
            Row(modifier = GlanceModifier.fillMaxWidth()) {
                chunk.forEach { type ->
                    val prayer = data.prayers.firstOrNull { it.type == type }
                    Column(
                        modifier = GlanceModifier
                            .defaultWeight()
                            .padding(vertical = 2.dp),
                    ) {
                        Text(
                            text = prayer?.label.orEmpty(),
                            style = WidgetTheme.subtitleStyle,
                            maxLines = 1,
                        )
                        Text(
                            text = prayer?.time ?: "--:--",
                            style = if (prayer?.isNext == true) {
                                WidgetTheme.nextCellStyle
                            } else {
                                WidgetTheme.valueStyle
                            },
                            maxLines = 1,
                        )
                    }
                }
            }
            if (index < rows.lastIndex) {
                Spacer(modifier = GlanceModifier.height(2.dp))
            }
        }
    }
}

class SmallPrayerWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SmallPrayerWidget()
}

class MediumPrayerWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MediumPrayerWidget()
}

class LargePrayerWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LargePrayerWidget()
}

/** Refreshes every placed widget after data, preference or alarm changes. */
object PrayerWidgetUpdater {
    suspend fun updateAll(context: Context) {
        runCatching { SmallPrayerWidget().updateAll(context) }
        runCatching { MediumPrayerWidget().updateAll(context) }
        runCatching { LargePrayerWidget().updateAll(context) }
    }
}
