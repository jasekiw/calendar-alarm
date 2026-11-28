package com.jason.calendaralarm.alarm

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.jason.calendaralarm.calendar.CalendarRepository
import com.jason.calendaralarm.calendar.label
import kotlin.concurrent.thread

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACTION_FIRE -> doAsync {
                val triggerAt = intent.getLongExtra(EXTRA_TRIGGER_AT, -1L)
                if (triggerAt > 0) {
                    // Re-query so events or notifications edited or deleted since scheduling don't ring.
                    CalendarRepository.triggersAt(context, triggerAt).forEach { trigger ->
                        // One notification per event: a later trigger replaces an earlier one and its snooze.
                        val id = trigger.event.instanceId.hashCode()
                        AlarmScheduler.cancelSnooze(context, id)
                        AlarmNotifications.show(context, id = id, title = trigger.event.title, text = trigger.label())
                    }
                }
                AlarmScheduler.scheduleNext(context, after = maxOf(triggerAt, 0L))
            }

            ACTION_TEST -> AlarmNotifications.show(
                context,
                id = AlarmNotifications.TEST_ID,
                title = "Test alarm",
                text = "Calendar Alarm is working.",
            )

            ACTION_DISMISS -> AlarmNotifications.dismiss(context, intent.getIntExtra(EXTRA_NOTIFICATION_ID, 0))

            ACTION_SNOOZE -> AlarmNotifications.snooze(
                context,
                id = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 0),
                title = intent.getStringExtra(EXTRA_TITLE).orEmpty(),
                text = intent.getStringExtra(EXTRA_TEXT).orEmpty(),
            )

            ACTION_CANCEL_SNOOZE -> AlarmNotifications.cancelSnooze(context, intent.getIntExtra(EXTRA_NOTIFICATION_ID, 0))

            ACTION_SNOOZE_FIRE -> AlarmNotifications.show(
                context,
                id = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 0),
                title = intent.getStringExtra(EXTRA_TITLE).orEmpty(),
                text = intent.getStringExtra(EXTRA_TEXT).orEmpty(),
            )

            // Alarms are cleared on reboot and app update, and can't be set without exact-alarm access.
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
            -> doAsync {
                AlarmScheduler.scheduleNext(context)
                CalendarChangeJob.register(context)
            }
        }
    }

    private fun doAsync(block: () -> Unit) {
        val pending = goAsync()
        thread {
            try {
                block()
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION_FIRE = "com.jason.calendaralarm.action.FIRE"
        const val ACTION_TEST = "com.jason.calendaralarm.action.TEST"
        const val ACTION_DISMISS = "com.jason.calendaralarm.action.DISMISS"
        const val ACTION_SNOOZE = "com.jason.calendaralarm.action.SNOOZE"
        const val ACTION_SNOOZE_FIRE = "com.jason.calendaralarm.action.SNOOZE_FIRE"
        const val ACTION_CANCEL_SNOOZE = "com.jason.calendaralarm.action.CANCEL_SNOOZE"
        const val EXTRA_TRIGGER_AT = "trigger_at"
        const val EXTRA_NOTIFICATION_ID = "notification_id"
        const val EXTRA_TITLE = "title"
        const val EXTRA_TEXT = "text"
    }
}
