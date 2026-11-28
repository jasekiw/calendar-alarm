package com.jason.calendaralarm.calendar

import android.content.ContentUris
import android.content.Context
import android.provider.CalendarContract
import android.provider.CalendarContract.Instances
import android.provider.CalendarContract.Reminders
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes

data class CalendarEvent(
    val instanceId: Long,
    val eventId: Long,
    val title: String,
    val begin: Long,
    val end: Long,
    val allDay: Boolean,
    val location: String?,
    val calendarName: String,
    val calendarColor: Int,
    /** Tagged #alarm, or in the dedicated Alarm calendar. All-day events never ring. */
    val isAlarmEvent: Boolean,
    /** Pop-up notification offsets in minutes before start, largest first. Only loaded for alarm events. */
    val alertMinutes: List<Int> = emptyList(),
)

/** A moment an alarm event rings: its start ([minutesBefore] = 0) or one of its notifications. */
data class AlarmTrigger(val at: Long, val event: CalendarEvent, val minutesBefore: Int)

data class UpcomingEvents(val visibleCalendars: Int, val events: List<CalendarEvent>)

/** All queries must run off the main thread and only after READ_CALENDAR is granted. */
object CalendarRepository {
    /** Every timed event in a calendar with this name rings, matched case-insensitively. */
    const val ALARM_CALENDAR_NAME = "alarm"

    private val lookahead = 365.days
    private val alarmTag = Regex("#alarm\\b", RegexOption.IGNORE_CASE)

    private const val VISIBLE = "${Instances.VISIBLE} = 1"
    private const val NOT_CANCELED =
        "(${Instances.STATUS} IS NULL OR ${Instances.STATUS} != ${Instances.STATUS_CANCELED})"

    // SQL LIKE is a cheap, case-insensitive pre-filter; alarmTag does the exact match afterwards.
    // The Alarm calendar counts even when hidden, since it exists only to drive alarms.
    private const val ALARM_CANDIDATE =
        "${Instances.ALL_DAY} = 0 AND (" +
            "($VISIBLE AND (${Instances.TITLE} LIKE '%#alarm%' OR ${Instances.DESCRIPTION} LIKE '%#alarm%'))" +
            " OR LOWER(TRIM(${Instances.CALENDAR_DISPLAY_NAME})) = '$ALARM_CALENDAR_NAME')"

    // Notifications shown on the device. Email and SMS reminders don't ring, and 0 minutes is the start itself.
    private const val ALERT_REMINDER =
        "${Reminders.METHOD} IN (${Reminders.METHOD_DEFAULT}, ${Reminders.METHOD_ALERT}, ${Reminders.METHOD_ALARM})" +
            " AND ${Reminders.MINUTES} > 0"

    private val projection = arrayOf(
        Instances._ID,
        Instances.EVENT_ID,
        Instances.TITLE,
        Instances.BEGIN,
        Instances.END,
        Instances.ALL_DAY,
        Instances.EVENT_LOCATION,
        Instances.CALENDAR_DISPLAY_NAME,
        Instances.CALENDAR_COLOR,
        Instances.DESCRIPTION,
    )

    fun loadUpcoming(context: Context, limit: Int = 10): UpcomingEvents {
        val visibleCalendars = context.contentResolver.query(
            CalendarContract.Calendars.CONTENT_URI,
            arrayOf(CalendarContract.Calendars._ID),
            "${CalendarContract.Calendars.VISIBLE} = 1",
            null,
            null,
        )?.use { it.count } ?: 0

        val now = System.currentTimeMillis()
        val events = buildList {
            forEachInstance(context, now, now + lookahead.inWholeMilliseconds, "$VISIBLE AND $NOT_CANCELED") {
                add(it)
                size < limit
            }
        }
        return UpcomingEvents(visibleCalendars, withAlertMinutes(context, events))
    }

    /** Every trigger sharing the earliest ring time strictly after [after]. */
    fun nextTriggers(context: Context, after: Long): List<AlarmTrigger> {
        val upcoming = triggersFrom(context, after).filter { it.at > after }
        val first = upcoming.minOfOrNull { it.at } ?: return emptyList()
        return upcoming.filter { it.at == first }
    }

    fun triggersAt(context: Context, at: Long): List<AlarmTrigger> =
        triggersFrom(context, at).filter { it.at == at }

    /**
     * Start and notification triggers for alarm events starting at or after [from]. A notification can be
     * days ahead of its event, so this scans the whole lookahead instead of stopping at the first event.
     */
    private fun triggersFrom(context: Context, from: Long): List<AlarmTrigger> {
        val events = buildList {
            forEachInstance(
                context,
                rangeStart = from,
                rangeEnd = from + lookahead.inWholeMilliseconds,
                selection = "$NOT_CANCELED AND $ALARM_CANDIDATE AND ${Instances.BEGIN} >= ?",
                args = arrayOf(from.toString()),
            ) { event ->
                if (event.isAlarmEvent) add(event)
                true
            }
        }
        return withAlertMinutes(context, events).flatMap { event ->
            listOf(AlarmTrigger(event.begin, event, 0)) + event.alertMinutes.map { minutes ->
                AlarmTrigger(event.begin - minutes.minutes.inWholeMilliseconds, event, minutes)
            }
        }
    }

    /** Fills [CalendarEvent.alertMinutes] for alarm events. Recurring instances share their event's reminders. */
    private fun withAlertMinutes(context: Context, events: List<CalendarEvent>): List<CalendarEvent> {
        val eventIds = events.filter { it.isAlarmEvent }.map { it.eventId }.distinct()
        if (eventIds.isEmpty()) return events
        val minutesByEvent = mutableMapOf<Long, MutableSet<Int>>()
        eventIds.chunked(500).forEach { chunk ->
            context.contentResolver.query(
                Reminders.CONTENT_URI,
                arrayOf(Reminders.EVENT_ID, Reminders.MINUTES),
                "${Reminders.EVENT_ID} IN (${chunk.joinToString(",")}) AND $ALERT_REMINDER",
                null,
                null,
            )?.use { c ->
                while (c.moveToNext()) minutesByEvent.getOrPut(c.getLong(0)) { mutableSetOf() }.add(c.getInt(1))
            }
        }
        return events.map { event ->
            val minutes = minutesByEvent[event.eventId] ?: return@map event
            event.copy(alertMinutes = minutes.sortedDescending())
        }
    }

    /**
     * Walks instances in start order until [onEvent] returns false. Instances expands recurring
     * events into individual occurrences within the range.
     */
    private fun forEachInstance(
        context: Context,
        rangeStart: Long,
        rangeEnd: Long,
        selection: String,
        args: Array<String>? = null,
        onEvent: (CalendarEvent) -> Boolean,
    ) {
        val uri = Instances.CONTENT_URI.buildUpon()
            .also {
                ContentUris.appendId(it, rangeStart)
                ContentUris.appendId(it, rangeEnd)
            }
            .build()
        context.contentResolver.query(uri, projection, selection, args, "${Instances.BEGIN} ASC")?.use { c ->
            while (c.moveToNext()) {
                val title = c.getString(2)?.takeIf { it.isNotBlank() }
                val description = c.getString(9).orEmpty()
                val calendarName = c.getString(7).orEmpty()
                val keepGoing = onEvent(
                    CalendarEvent(
                        instanceId = c.getLong(0),
                        eventId = c.getLong(1),
                        title = title ?: "(No title)",
                        begin = c.getLong(3),
                        end = c.getLong(4),
                        allDay = c.getInt(5) == 1,
                        location = c.getString(6)?.takeIf { it.isNotBlank() },
                        calendarName = calendarName,
                        calendarColor = c.getInt(8),
                        isAlarmEvent = c.getInt(5) == 0 && (
                            calendarName.trim().equals(ALARM_CALENDAR_NAME, ignoreCase = true) ||
                                alarmTag.containsMatchIn(title.orEmpty()) ||
                                alarmTag.containsMatchIn(description)
                            ),
                    ),
                )
                if (!keepGoing) break
            }
        }
    }
}

private val dayFormat = DateTimeFormatter.ofPattern("EEE, MMM d")
private val timeFormat = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)

fun CalendarEvent.whenLabel(zone: ZoneId = ZoneId.systemDefault()): String {
    if (allDay) {
        // All-day events are stored as UTC midnights, so read them back in UTC to keep the date.
        val first = Instant.ofEpochMilli(begin).atZone(ZoneOffset.UTC).toLocalDate()
        val last = Instant.ofEpochMilli(end).atZone(ZoneOffset.UTC).toLocalDate().minusDays(1)
        return if (last.isAfter(first)) {
            "${dayFormat.format(first)} – ${dayFormat.format(last)} · All day"
        } else {
            "${dayFormat.format(first)} · All day"
        }
    }
    val start = Instant.ofEpochMilli(begin).atZone(zone)
    val finish = Instant.ofEpochMilli(end).atZone(zone)
    return if (start.toLocalDate() == finish.toLocalDate()) {
        "${dayFormat.format(start)} · ${timeFormat.format(start)} – ${timeFormat.format(finish)}"
    } else {
        "${dayFormat.format(start)} ${timeFormat.format(start)} – ${dayFormat.format(finish)} ${timeFormat.format(finish)}"
    }
}

/** Absolute times only, so the text stays correct when a snoozed alarm re-rings later. */
fun AlarmTrigger.label(): String =
    if (minutesBefore == 0) event.whenLabel() else "${leadLabel(minutesBefore)} before · ${event.whenLabel()}"

/** "10 min", "1 hr 30 min", "2 days". */
fun leadLabel(minutes: Int): String {
    val days = minutes / (24 * 60)
    val hours = minutes % (24 * 60) / 60
    val mins = minutes % 60
    return listOfNotNull(
        days.takeIf { it > 0 }?.let { if (it == 1) "1 day" else "$it days" },
        hours.takeIf { it > 0 }?.let { "$it hr" },
        mins.takeIf { it > 0 }?.let { "$it min" },
    ).joinToString(" ")
}
