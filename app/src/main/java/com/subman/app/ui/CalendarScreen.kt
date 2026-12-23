package com.subman.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.subman.app.data.local.CalendarRenewalRow
import java.math.BigDecimal
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Currency
import java.util.Locale

private val calendarModes = listOf("Day", "Week", "Month", "Year")
private val weekdays = listOf("S", "M", "T", "W", "T", "F", "S")
private val expectedStatuses = setOf("UPCOMING", "PLANNED", "DUE", "OVERDUE")

@Composable
fun CalendarScreen(viewModel: DashboardViewModel) {
    var mode by remember { mutableStateOf("Month") }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    val visibleRange = remember(mode, selectedDate) {
        calendarRange(mode, selectedDate)
    }
    val zone = remember { ZoneId.systemDefault() }
    val fromEpochMillis = remember(visibleRange.first, zone) {
        visibleRange.first.atStartOfDay(zone).toInstant().toEpochMilli()
    }
    val untilEpochMillis = remember(visibleRange.second, zone) {
        visibleRange.second.atStartOfDay(zone).toInstant().toEpochMilli()
    }
    val events by viewModel.observeCalendarEvents(
        fromEpochMillis = fromEpochMillis,
        untilEpochMillis = untilEpochMillis,
    ).collectAsState(initial = emptyList())
    val calendarError by viewModel.calendarError.collectAsState()

    LaunchedEffect(fromEpochMillis, untilEpochMillis) {
        viewModel.ensureCalendarEvents(fromEpochMillis, untilEpochMillis)
    }

    val eventsByDate = remember(events, zone) {
        events.groupBy { event -> event.dueDateEpochMillis.toLocalDate(zone) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("Calendar", style = MaterialTheme.typography.headlineMedium)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            calendarModes.forEach { calendarMode ->
                FilterChip(
                    selected = mode == calendarMode,
                    onClick = { mode = calendarMode },
                    label = { Text(calendarMode) },
                )
            }
        }
        CalendarPeriodHeader(
            mode = mode,
            selectedDate = selectedDate,
            onPrevious = { selectedDate = shiftDate(mode, selectedDate, -1) },
            onNext = { selectedDate = shiftDate(mode, selectedDate, 1) },
        )
        when (mode) {
            "Day" -> DayAgenda(selectedDate, eventsByDate[selectedDate].orEmpty())
            "Week" -> WeekAgenda(
                startDate = visibleRange.first,
                eventsByDate = eventsByDate,
            )
            "Month" -> {
                MonthCalendar(
                    selectedDate = selectedDate,
                    eventsByDate = eventsByDate,
                    onSelectDate = { selectedDate = it },
                )
                DayAgenda(selectedDate, eventsByDate[selectedDate].orEmpty())
            }
            "Year" -> YearCalendar(
                year = selectedDate.year,
                events = events,
                onSelectMonth = { month ->
                    selectedDate = LocalDate.of(selectedDate.year, month, 1)
                    mode = "Month"
                },
            )
        }
        calendarError?.let { message ->
            Text(message, color = MaterialTheme.colorScheme.error)
        }
    }
}

@Composable
private fun CalendarPeriodHeader(
    mode: String,
    selectedDate: LocalDate,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
) {
    val title = when (mode) {
        "Day" -> formatDate(selectedDate)
        "Week" -> {
            val weekStart = selectedDate.minusDays((selectedDate.dayOfWeek.value % 7).toLong())
            "${formatDate(weekStart)} – ${formatDate(weekStart.plusDays(6))}"
        }
        "Year" -> selectedDate.year.toString()
        else -> selectedDate.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()))
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TextButton(onClick = onPrevious) {
            Text("‹")
        }
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
        TextButton(onClick = onNext) {
            Text("›")
        }
    }
}

@Composable
private fun MonthCalendar(
    selectedDate: LocalDate,
    eventsByDate: Map<LocalDate, List<CalendarRenewalRow>>,
    onSelectDate: (LocalDate) -> Unit,
) {
    val firstOfMonth = selectedDate.withDayOfMonth(1)
    val offset = firstOfMonth.dayOfWeek.value % 7
    val rowCount = (offset + firstOfMonth.lengthOfMonth() + 6) / 7
    val gridStart = firstOfMonth.minusDays(offset.toLong())
    val dates = (0 until rowCount * 7).map { gridStart.plusDays(it.toLong()) }

    Row(modifier = Modifier.fillMaxWidth()) {
        weekdays.forEach { weekday ->
            Text(
                weekday,
                modifier = Modifier.weight(1f),
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(7),
        modifier = Modifier
            .fillMaxWidth()
            .height((rowCount * 50).dp),
        userScrollEnabled = false,
        contentPadding = PaddingValues(vertical = 4.dp),
    ) {
        items(dates) { date ->
            val hasEvents = eventsByDate[date].orEmpty().isNotEmpty()
            val isSelected = date == selectedDate
            val isCurrentMonth = date.month == selectedDate.month
            Box(
                modifier = Modifier
                    .padding(2.dp)
                    .fillMaxWidth()
                    .height(46.dp)
                    .clip(CircleShape)
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.primary
                        else Color.Transparent,
                    )
                    .clickable { onSelectDate(date) },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    date.dayOfMonth.toString(),
                    color = when {
                        isSelected -> MaterialTheme.colorScheme.onPrimary
                        isCurrentMonth -> MaterialTheme.colorScheme.onSurface
                        else -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (hasEvents) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 5.dp)
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.tertiary,
                            ),
                    )
                }
            }
        }
    }
}

@Composable
private fun DayAgenda(date: LocalDate, events: List<CalendarRenewalRow>) {
    AgendaHeader(date, events)
    if (events.isEmpty()) {
        EmptyAgendaMessage()
    } else {
        events.forEach { event -> RenewalEventCard(event) }
    }
}

@Composable
private fun AgendaHeader(date: LocalDate, events: List<CalendarRenewalRow>) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            "${date.dayOfMonth} ${date.month.getDisplayName(java.time.format.TextStyle.FULL, Locale.getDefault())} · Selected date",
            style = MaterialTheme.typography.titleLarge,
        )
        Text(
            "${events.size} renewal${if (events.size == 1) "" else "s"} · ${formatTotals(events)}",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun WeekAgenda(
    startDate: LocalDate,
    eventsByDate: Map<LocalDate, List<CalendarRenewalRow>>,
) {
    (0L..6L).forEach { dayOffset ->
        val date = startDate.plusDays(dayOffset)
        val events = eventsByDate[date].orEmpty()
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    date.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault())),
                    style = MaterialTheme.typography.titleMedium,
                )
                if (events.isNotEmpty()) {
                    Text(formatTotals(events), style = MaterialTheme.typography.bodyMedium)
                }
            }
            if (events.isEmpty()) {
                Text(
                    "No renewals",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                events.forEach { event -> RenewalEventCard(event) }
            }
        }
    }
}

@Composable
private fun YearCalendar(
    year: Int,
    events: List<CalendarRenewalRow>,
    onSelectMonth: (Int) -> Unit,
) {
    val expectedEvents = events.filter { it.status in expectedStatuses }
    val eventsByMonth = expectedEvents.groupBy {
        it.dueDateEpochMillis.toLocalDate(ZoneId.systemDefault()).monthValue
    }
    val monthlyTotals = (1..12).associateWith { month ->
        eventsByMonth[month].orEmpty().sumOf { it.expectedAmountMinorUnits }
    }
    val highestMonth = monthlyTotals.filterValues { it > 0L }.maxByOrNull { it.value }?.key

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(
            "Expected renewals in $year · ${formatTotals(expectedEvents)}",
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            "Planned renewals · ${events.count { it.status == "PLANNED" }}",
            style = MaterialTheme.typography.bodyMedium,
        )
        highestMonth?.let { month ->
            Text(
                "Highest expected month · " +
                    "${java.time.Month.of(month).getDisplayName(java.time.format.TextStyle.FULL, Locale.getDefault())} · " +
                    formatTotals(eventsByMonth[month].orEmpty()),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxWidth()
                .height(600.dp),
            userScrollEnabled = false,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items((1..12).toList()) { month ->
                val monthEvents = eventsByMonth[month].orEmpty()
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(88.dp)
                        .clickable { onSelectMonth(month) },
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            java.time.Month.of(month)
                                .getDisplayName(java.time.format.TextStyle.SHORT, Locale.getDefault()),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            "${monthEvents.size} renewal${if (monthEvents.size == 1) "" else "s"}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text(formatTotals(monthEvents), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
        Text(
            "Select a month to open its calendar.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun RenewalEventCard(event: CalendarRenewalRow) {
    val statusColor = when (event.status) {
        "PAID" -> MaterialTheme.colorScheme.secondary
        "OVERDUE", "FAILED" -> MaterialTheme.colorScheme.error
        "PLANNED" -> MaterialTheme.colorScheme.tertiary
        "SKIPPED" -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.primary
    }
    val eventLabel = event.renewalDecision?.let(::renewalDecisionLabel) ?: "Renewal"
    val amountLabel = when (event.renewalDecision) {
        "DECIDE_LATER" -> "Decide later"
        "SKIP" -> "Skipped"
        "DISCONTINUE" -> "Discontinue"
        else -> formatMoney(event.expectedAmountMinorUnits, event.currencyCode)
    }
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(event.serviceName, style = MaterialTheme.typography.titleMedium)
                Text(
                    "${event.status.lowercase().replaceFirstChar { it.uppercase() }} · $eventLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = statusColor,
                )
            }
            Text(
                amountLabel,
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

@Composable
private fun EmptyAgendaMessage() {
    Text(
        "No renewal events for this date.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

private fun calendarRange(mode: String, selectedDate: LocalDate): Pair<LocalDate, LocalDate> =
    when (mode) {
        "Day" -> selectedDate to selectedDate.plusDays(1)
        "Week" -> {
            val start = selectedDate.minusDays((selectedDate.dayOfWeek.value % 7).toLong())
            start to start.plusDays(7)
        }
        "Year" -> LocalDate.of(selectedDate.year, 1, 1) to
            LocalDate.of(selectedDate.year + 1, 1, 1)
        else -> {
            val first = selectedDate.withDayOfMonth(1)
            val offset = first.dayOfWeek.value % 7
            val rows = (offset + first.lengthOfMonth() + 6) / 7
            first.minusDays(offset.toLong()) to first.minusDays(offset.toLong()).plusDays(rows * 7L)
        }
    }

private fun shiftDate(mode: String, date: LocalDate, amount: Long): LocalDate =
    when (mode) {
        "Day" -> date.plusDays(amount)
        "Week" -> date.plusWeeks(amount)
        "Year" -> date.plusYears(amount)
        else -> date.plusMonths(amount).withDayOfMonth(
            minOf(date.dayOfMonth, date.plusMonths(amount).lengthOfMonth()),
        )
    }

private fun formatDate(date: LocalDate): String =
    date.format(DateTimeFormatter.ofPattern("d MMM yyyy", Locale.getDefault()))

private fun formatTotals(events: List<CalendarRenewalRow>): String {
    if (events.isEmpty()) return "No expected cost"
    return events
        .filter { it.status in expectedStatuses && it.renewalDecision != "DECIDE_LATER" }
        .groupBy { it.currencyCode }
        .entries
        .joinToString(" + ") { (currencyCode, groupedEvents) ->
            val amountMinorUnits = groupedEvents.sumOf { it.expectedAmountMinorUnits }
            formatMoney(amountMinorUnits, currencyCode)
        }
        .ifEmpty { "No expected cost" }
}

private fun formatMoney(amountMinorUnits: Long, currencyCode: String): String {
    val formatter = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
    formatter.currency = Currency.getInstance(currencyCode)
    return formatter.format(BigDecimal.valueOf(amountMinorUnits, 2))
}

private fun Long.toLocalDate(zone: ZoneId): LocalDate =
    Instant.ofEpochMilli(this).atZone(zone).toLocalDate()
