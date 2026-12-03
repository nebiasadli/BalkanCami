package com.balkancami.app.presentation.calendar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.balkancami.app.R
import com.balkancami.app.core.common.DisplayFormatters
import com.balkancami.app.core.designsystem.BalkanCard
import com.balkancami.app.core.designsystem.EmptyStateCard
import com.balkancami.app.core.designsystem.GoldDivider
import com.balkancami.app.core.designsystem.balkanColors
import com.balkancami.app.domain.model.PrayerType
import com.balkancami.app.presentation.common.AppIntents
import com.balkancami.app.presentation.common.BalkanSubScreen
import com.balkancami.app.presentation.common.localizedName
import java.time.YearMonth
import java.util.Locale

@Composable
fun CalendarScreen(
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    viewModel: CalendarViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val colors = balkanColors
    val context = LocalContext.current
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0] ?: Locale.getDefault()

    BalkanSubScreen(
        title = stringResource(R.string.calendar_title),
        subtitle = stringResource(R.string.calendar_subtitle, state.coverage.days),
        onBack = onBack,
        actions = {
            if (state.refreshing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = colors.gold,
                )
            }
            IconButton(onClick = viewModel::goToToday) {
                Icon(
                    imageVector = Icons.Rounded.Today,
                    contentDescription = stringResource(R.string.calendar_today),
                    tint = colors.gold,
                )
            }
            IconButton(onClick = {
                val text = buildShareText(state, locale)
                AppIntents.sharePrayerDay(context, text)
            }) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = stringResource(R.string.calendar_share),
                    tint = colors.gold,
                )
            }
        },
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CalendarMode.entries.forEach { mode ->
                ModeChip(
                    text = stringResource(modeLabel(mode)),
                    selected = state.mode == mode,
                    onClick = { viewModel.setMode(mode) },
                )
            }
        }

        MonthHeader(
            month = state.month,
            mode = state.mode,
            onPrevious = {
                if (state.mode == CalendarMode.YEAR) viewModel.previousYear() else viewModel.previousMonth()
            },
            onNext = {
                if (state.mode == CalendarMode.YEAR) viewModel.nextYear() else viewModel.nextMonth()
            },
        )

        if (state.error != null && state.rows.isEmpty()) {
            EmptyStateCard(
                title = stringResource(R.string.calendar_no_data_title),
                message = stringResource(R.string.calendar_no_data_body),
                action = {
                    androidx.compose.material3.TextButton(onClick = viewModel::refresh) {
                        Text(
                            text = stringResource(R.string.home_refresh_now),
                            color = colors.gold,
                        )
                    }
                },
            )
        }

        when (state.mode) {
            CalendarMode.DAY -> if (state.selectedDay == null) {
                Text(
                    text = stringResource(R.string.calendar_date_unavailable),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textMuted,
                    modifier = Modifier.padding(vertical = 6.dp),
                )
            } else {
                DayDetail(state = state, locale = locale)
            }
            CalendarMode.YEAR -> YearOverview(
                year = state.month.year,
                onSelectMonth = { month ->
                    viewModel.setMode(CalendarMode.MONTH)
                    repeat(0) { }
                    viewModel.selectDate(month.atDay(1))
                },
            )

            CalendarMode.WEEK, CalendarMode.MONTH -> {
                MonthTable(
                    rows = state.rows,
                    onSelectDate = viewModel::selectDate,
                )
                if (state.selectedDay != null) {
                    Spacer(Modifier.height(10.dp))
                    DayDetail(state = state, locale = locale)
                } else {
                    Text(
                        text = stringResource(R.string.calendar_date_unavailable),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textMuted,
                        modifier = Modifier.padding(vertical = 6.dp),
                    )
                }
            }
        }

        Text(
            text = stringResource(R.string.calendar_hijri_note),
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
            modifier = Modifier.padding(top = 6.dp),
        )
        Text(
            text = stringResource(R.string.calendar_coverage, state.coverage.days),
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
        )
        androidx.compose.material3.TextButton(onClick = onOpenSettings) {
            Text(
                text = stringResource(R.string.calendar_open_source_settings),
                color = colors.gold,
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

@Composable
private fun ModeChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val colors = balkanColors
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) colors.gold.copy(alpha = 0.18f) else colors.surface)
            .border(1.dp, if (selected) colors.gold else colors.border, CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .height(40.dp)
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) colors.goldLight else colors.textSecondary,
        )
    }
}

@Composable
private fun MonthHeader(
    month: YearMonth,
    mode: CalendarMode,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    val colors = balkanColors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        IconButton(onClick = onPrevious) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowLeft,
                contentDescription = stringResource(R.string.calendar_previous),
                tint = colors.gold,
            )
        }
        Text(
            text = if (mode == CalendarMode.WEEK) {
                DisplayFormatters.fullDate(month.atDay(1), androidx.compose.ui.platform.LocalConfiguration.current.locales[0] ?: Locale.getDefault())
            } else {
                DisplayFormatters.monthYear(month, androidx.compose.ui.platform.LocalConfiguration.current.locales[0] ?: Locale.getDefault())
            },
            style = MaterialTheme.typography.titleLarge,
            color = colors.textPrimary,
            modifier = Modifier.padding(horizontal = 8.dp),
        )
        IconButton(onClick = onNext) {
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowRight,
                contentDescription = stringResource(R.string.calendar_next),
                tint = colors.gold,
            )
        }
    }
}

@Composable
private fun MonthTable(
    rows: List<CalendarDayRow>,
    onSelectDate: (java.time.LocalDate) -> Unit,
) {
    val colors = balkanColors
    BalkanCard(modifier = Modifier.fillMaxWidth(), contentPadding = 10.dp) {
        Row(modifier = Modifier.fillMaxWidth()) {
            TableHeaderCell(stringResource(R.string.calendar_column_date), weight = 1.1f)
            TableHeaderCell(stringResource(R.string.prayer_fajr), weight = 1f)
            TableHeaderCell(stringResource(R.string.prayer_sunrise), weight = 1f)
            TableHeaderCell(stringResource(R.string.prayer_dhuhr), weight = 1f)
            TableHeaderCell(stringResource(R.string.prayer_asr), weight = 1f)
            TableHeaderCell(stringResource(R.string.prayer_maghrib), weight = 1f)
            TableHeaderCell(stringResource(R.string.prayer_isha), weight = 1f)
        }
        Spacer(Modifier.height(6.dp))
        GoldDivider()
        rows.forEach { row ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        when {
                            row.isSelected -> colors.gold.copy(alpha = 0.16f)
                            row.isToday -> colors.surfaceElevated
                            else -> androidx.compose.ui.graphics.Color.Transparent
                        }
                    )
                    .clickable(role = Role.Button) { onSelectDate(row.date) }
                    .padding(vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1.1f)) {
                    Text(
                        text = row.date.dayOfMonth.toString(),
                        style = MaterialTheme.typography.titleSmall,
                        color = if (row.isSelected || row.isToday) colors.goldLight else colors.textPrimary,
                    )
                    Text(
                        text = DisplayFormatters.weekdayShort(row.date, androidx.compose.ui.platform.LocalConfiguration.current.locales[0] ?: Locale.getDefault()),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                    )
                }
                TableCell(row.fajr, row.hasData, 1f, row.isSelected)
                TableCell(row.sunrise, row.hasData, 1f, row.isSelected)
                TableCell(row.dhuhr, row.hasData, 1f, row.isSelected)
                TableCell(row.asr, row.hasData, 1f, row.isSelected)
                TableCell(row.maghrib, row.hasData, 1f, row.isSelected)
                TableCell(row.isha, row.hasData, 1f, row.isSelected)
            }
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.TableHeaderCell(text: String, weight: Float) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = balkanColors.textMuted,
        textAlign = TextAlign.Center,
        maxLines = 1,
        modifier = Modifier.weight(weight),
    )
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.TableCell(
    text: String,
    hasData: Boolean,
    weight: Float,
    highlighted: Boolean,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = when {
            !hasData -> balkanColors.textMuted
            highlighted -> balkanColors.goldLight
            else -> balkanColors.textSecondary
        },
        textAlign = TextAlign.Center,
        maxLines = 1,
        modifier = Modifier.weight(weight),
    )
}

@Composable
private fun DayDetail(state: CalendarUiState, locale: Locale) {
    val colors = balkanColors
    val day = state.selectedDay ?: return
    BalkanCard(modifier = Modifier.fillMaxWidth(), highlighted = true) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = DisplayFormatters.fullDate(day.date, locale),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.textPrimary,
                )
                Text(
                    text = DisplayFormatters.hijri(day.hijriDate, locale),
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.gold,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        GoldDivider()
        Spacer(Modifier.height(6.dp))
        PrayerType.ordered.forEach { type ->
            val use24 = state.timeFormat == com.balkancami.app.domain.model.TimeFormatPreference.HOUR_24
            val time = day.localTimeOf(type)?.let { DisplayFormatters.time(it, use24, locale) } ?: "--:--"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = type.localizedName(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    modifier = Modifier.weight(1f),
                )
                if (type == PrayerType.FAJR && day.imsak != null) {
                    Text(
                        text = stringResource(
                            R.string.home_imsak_value,
                            DisplayFormatters.time(
                                day.imsak,
                                com.balkancami.app.core.time.PrayerZone.BRUSSELS,
                                use24,
                                locale,
                            ),
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                        modifier = Modifier.padding(end = 10.dp),
                    )
                }
                Text(
                    text = time,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (type == PrayerType.SUNRISE) colors.textSecondary else colors.gold,
                )
            }
        }
    }
}

@Composable
private fun YearOverview(year: Int, onSelectMonth: (YearMonth) -> Unit) {
    val colors = balkanColors
    val locale = androidx.compose.ui.platform.LocalConfiguration.current.locales[0] ?: Locale.getDefault()
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        (1..12).chunked(2).forEach { pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { month ->
                    val yearMonth = YearMonth.of(year, month)
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.card)
                            .border(1.dp, colors.border, RoundedCornerShape(16.dp))
                            .clickable(role = Role.Button) { onSelectMonth(yearMonth) }
                            .padding(horizontal = 12.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = DisplayFormatters.monthYear(yearMonth, locale),
                            style = MaterialTheme.typography.titleSmall,
                            color = colors.textPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = colors.gold,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                if (pair.size == 1) Spacer(Modifier.width(0.dp))
            }
        }
    }
}

private fun modeLabel(mode: CalendarMode): Int = when (mode) {
    CalendarMode.DAY -> R.string.calendar_mode_day
    CalendarMode.WEEK -> R.string.calendar_mode_week
    CalendarMode.MONTH -> R.string.calendar_mode_month
    CalendarMode.YEAR -> R.string.calendar_mode_year
}

private fun buildShareText(state: CalendarUiState, locale: Locale): String {
    val day = state.selectedDay ?: return state.month.toString()
    val builder = StringBuilder()
    builder.appendLine(com.balkancami.app.domain.model.MosqueInfo.NAME)
    builder.appendLine(DisplayFormatters.fullDate(day.date, locale))
    builder.appendLine(DisplayFormatters.hijri(day.hijriDate, locale))
    val use24 = state.timeFormat == com.balkancami.app.domain.model.TimeFormatPreference.HOUR_24
    PrayerType.ordered.forEach { type ->
        val time = day.localTimeOf(type)?.let { DisplayFormatters.time(it, use24, locale) } ?: "--:--"
        builder.appendLine("${type.name}: $time")
    }
    return builder.toString().trim()
}
