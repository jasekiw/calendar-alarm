<h1 align="center">
  <img src="docs/icon.svg" alt="" width="64" align="center">
  Calendar Alarm
</h1>

<p align="center">
  <strong>Real alarms, not just notifications, for the calendar events that matter.</strong>
</p>

<p align="center">
  <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white">
  <img alt="Target SDK 37" src="https://img.shields.io/badge/Target%20SDK-37-3F51B5">
  <img alt="Kotlin 2.4" src="https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin&logoColor=white">
  <img alt="Jetpack Compose" src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white">
  <img alt="Gradle 9.8" src="https://img.shields.io/badge/Gradle-9.8-02303A?logo=gradle&logoColor=white">
</p>

<p align="center">
  <a href="#-features">Features</a> •
  <a href="#-usage">Usage</a> •
  <a href="#-building-and-installing">Build &amp; install</a> •
  <a href="#%EF%B8%8F-how-it-works">How it works</a> •
  <a href="#-troubleshooting">Troubleshooting</a>
</p>

---

Your calendar already knows when things happen. Calendar Alarm turns selected events into loud, snoozable,
full-screen alarms, so you can't miss them because a notification slipped by.

## ✨ Features

- ⏰ **Rings at event start** for any timed event that is either:
  - in a calendar named **Alarm** (any capitalization), or
  - tagged **`#alarm`** in its title or description, in any calendar.
- 🔔 **Rings at your Google Calendar notifications too.** If an alarm event has notifications like "10 minutes
  before", each one rings as a full alarm, followed by another alarm at the start.
- 🔊 **A real alarm experience.** It uses your system alarm sound and alarm volume, vibrates, and shows a
  full-screen alarm over the lock screen. It loops until you act on it, then stops on its own after 10 minutes.
- 😴 **Snooze for 5 minutes.** A silent "Snoozed" notification shows a live countdown and a **Dismiss alarm**
  button that cancels the re-ring.
- 🔄 **Stays in sync without being opened.** Alarms are rescheduled automatically when your calendar changes,
  after a reboot, after an app update, and after each alarm rings.
- 🔁 **Handles recurring events.** Each occurrence of a repeating event rings.
- ✅ **Guided setup.** A step-by-step checklist walks you through every permission and system setting the app
  needs to work reliably, linking straight to the right screen.
- 🧪 **A built-in test.** "Test alarm in 10 seconds" lets you check everything without creating an event.

## 📱 Usage

1. Install the app and open it.
2. Complete the setup checklist on the home screen. Each step tells you exactly what to tap.
3. Mark events that should ring, either way works:
   - Create a calendar named `Alarm` in Google Calendar and put events in it.
   - Add `#alarm` anywhere in an event's title or description.
4. Optionally, give the event notifications in Google Calendar, such as "10 minutes before". Each one becomes an
   alarm.
5. That's it. The **Next alarm** card on the home screen shows what will ring next, and whether that's a
   notification or the start. Events that will ring are marked in the upcoming events list, for example **Rings at
   start** or **Rings 10 min before and at start**.

When an alarm rings, choose **Snooze 5 min** or **Dismiss**, from the notification or the full-screen screen.

### 🎯 Matching rules

| Rule | Detail |
|---|---|
| Alarm calendar | The name must be exactly `Alarm`. Capitalization and surrounding spaces are ignored. Its events ring even if the calendar is hidden in your calendar app's view. |
| `#alarm` tag | Matched as a whole tag in any capitalization. `#Alarm` matches. `#alarms` and `#alarmclock` don't. Only applies to calendars that are visible. |
| Notifications | Only on alarm events. Each Google Calendar notification ("10 minutes before", "1 day before", and so on) rings at its time, as well as the start. Email and SMS reminders are ignored. Other events' notifications are left to Google Calendar. |
| All-day events | Never ring, since they would go off at midnight. |
| Canceled events | Never ring. |
| Same time | Alarms due at the same moment ring together. Each event has one notification: its next alarm (for example, the start after a "10 min before") replaces the previous one and cancels any pending snooze of it. |

## 🛡️ Setup checklist

The home screen won't show your events until every step is complete. Steps already allowed show a check mark,
and statuses refresh whenever you return to the app.

| | Step | Why it's needed |
|:-:|---|---|
| 📅 | Read your calendar | To find upcoming events. |
| 🔔 | Show notifications | The alarm is delivered as a high-priority notification. |
| ⏱️ | Schedule exact alarms | To fire at the exact start time instead of a delayed, batched time. Off by default on Android 14+. |
| 🖥️ | Full-screen alarms | To take over the screen while the phone is locked. |
| 🔋 | Unrestricted battery | So battery saving doesn't delay or block the background calendar-change checks. |
| 💤 | Keep active when unused | Stops Android from pausing the app and removing its permissions after months without opening it. |

## 🔨 Building and installing

### 📋 Requirements

| Tool | Version |
|---|---|
| JDK | 21. The Gradle daemon is pinned to 21 via `gradle/gradle-daemon-jvm.properties`. |
| Android SDK | Platform 37 (Android 17), plus Platform Tools for `adb`. |
| Gradle | 9.8.2, via the included wrapper. No separate install needed. |
| Device | Android 8.0 (API 26) or newer. |

Built with Kotlin 2.4, Jetpack Compose with Material 3, and Android Gradle Plugin 9.5. AGP 9's built-in Kotlin
support is used, so there is no separate Kotlin Android plugin.

### 🧰 First-time tooling setup (Linux, no Android Studio)

Android Studio works fine and handles all of this for you. To work from the command line instead:

```bash
# 1. JDK 21, e.g. Eclipse Temurin, unpacked anywhere
#    https://adoptium.net/temurin/releases/?version=21

# 2. Android command-line tools
#    https://developer.android.com/studio#command-line-tools-only
mkdir -p ~/Android/Sdk/cmdline-tools
unzip commandlinetools-linux-*_latest.zip -d /tmp/ct
mv /tmp/ct/cmdline-tools ~/Android/Sdk/cmdline-tools/latest

export ANDROID_HOME="$HOME/Android/Sdk"
export PATH="$ANDROID_HOME/platform-tools:$ANDROID_HOME/cmdline-tools/latest/bin:$PATH"

yes | sdkmanager --licenses
sdkmanager "platform-tools" "platforms;android-37.0"

# 3. Point the project at your SDK. This file is gitignored.
echo "sdk.dir=$ANDROID_HOME" > local.properties
```

If JDK 21 isn't somewhere Gradle auto-detects, tell Gradle where it is in `~/.gradle/gradle.properties`:

```properties
org.gradle.java.installations.paths=/path/to/jdk-21
```

Gradle downloads any missing build tools automatically on the first build.

### 🏗️ Build

```bash
./gradlew assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

### 📲 Install on a phone

Enable **Developer options** on the phone (Settings > About phone > tap **Build number** 7 times), then pick a
connection.

🔌 **USB:** turn on **USB debugging**, plug in, and accept the prompt on the phone.

📶 **Wireless (Android 11+):** turn on **Wireless debugging**, tap **Pair device with pairing code**, then:

```bash
adb mdns services                  # finds the pairing and connect ports
adb pair <ip>:<pairing-port> <code>
adb connect <ip>:<connect-port>    # usually automatic after pairing
```

Then install and launch:

```bash
./gradlew installDebug
adb shell am start -n com.jason.calendaralarm/.MainActivity
```

Once installed, the phone doesn't need to stay connected. The app runs on its own.

### 📦 Download a release

Every [GitHub release](https://github.com/jasekiw/calendar-alarm/releases) has a signed
`calendar-alarm-<version>.apk` attached.
1. Download it on your phone and open it.
2. Allow your browser or file manager to install unknown apps when Android asks.

Releases are all signed with the same key, so installing a newer APK updates the app in place. Your setup and
alarms carry over.

> [!NOTE]
> A debug build installed with `./gradlew installDebug` is signed with a different key. Uninstall it once before
> installing a release APK, or Android will refuse the install.

### 🚀 Publish a release

Publishing a release on GitHub triggers [`.github/workflows/release.yml`](.github/workflows/release.yml), which:
1. builds a minified, signed release APK;
2. verifies its signature;
3. attaches it to the release.

```bash
gh release create v1.0.0 --generate-notes
```

- **Version name:** taken from the tag, so `v1.0.0` becomes `1.0.0`.
- **Version code:** the workflow run number, so each release can update the previous one.
- **Rebuilding:** to rebuild an existing release, run the workflow manually from the Actions tab and enter the tag.

Signing uses four repository secrets:

| Secret | Contents |
|---|---|
| `SIGNING_KEYSTORE_BASE64` | The release keystore, base64-encoded. |
| `SIGNING_STORE_PASSWORD` | The keystore password. |
| `SIGNING_KEY_ALIAS` | The key alias. |
| `SIGNING_KEY_PASSWORD` | The key password. |

To build a signed release locally, create a gitignored `keystore.properties` in the project root with `storeFile`,
`storePassword`, `keyAlias` and `keyPassword`, then run `./gradlew assembleRelease`.

## ⚙️ How it works

Calendar Alarm never runs a background service and keeps no copy of your events. It reads the on-device calendar
fresh each time and keeps **one** system alarm pointed at the next *trigger*. A trigger is an alarm event's start
or one of its notification times.

```text
              calendar change / boot / app update / app opened
                                  |
                                  v
                        +-------------------+
                        |   scheduleNext()  |  find the earliest trigger after now
                        +-------------------+  (event starts + their notifications)
                                  |
                                  v
                    AlarmManager.setAlarmClock(trigger time)
                                  |
                          (trigger time arrives)
                                  v
                        +-------------------+
                        |   AlarmReceiver   |  re-query: still due? ring it
                        +-------------------+
                          |               |
                 ring notification     scheduleNext(after = this trigger)
                 + full-screen UI      (chains to the following trigger)
```

- **Exact, Doze-proof alarms.** `AlarmManager.setAlarmClock` is the strongest alarm type Android offers. It
  fires on time in battery-saving idle mode, is exempt from App Standby, and shows the alarm icon in the status bar.
- **Chaining.** Each alarm schedules the next one as it rings. It uses the original trigger time, not the current
  time, so a late-firing alarm catches up instead of skipping events.
- **Notifications.** Notification times come from Android's calendar reminders table. Because a notification can
  be days before its event, the app checks every alarm event in the next year to find the earliest trigger.
- **Calendar change detection.** A `JobScheduler` content-trigger job watches `content://com.android.calendar`.
  This includes changes synced down from Google. The job reschedules within roughly 5 to 60 seconds, then re-arms
  itself.
- **Re-checked before ringing.** When an alarm fires, the app checks the calendar again, so events or
  notifications that were deleted, moved, or untagged since scheduling don't ring.
- **Reboots and updates.** A broadcast receiver rebuilds the alarm and the job after `BOOT_COMPLETED`,
  `MY_PACKAGE_REPLACED`, and when exact-alarm permission is granted.
- **Ringing.** The alarm notification uses a high-importance channel with the alarm audio usage, `FLAG_INSISTENT`
  so the sound loops, a full-screen intent for the lock screen, and a 10-minute timeout.
- **Snooze.** Each snooze is its own one-off `setAlarmClock` alarm, separate from the next-event chain. That keeps
  snoozing one event from delaying another.

### 🗂️ Project structure

```text
app/src/main/java/com/jason/calendaralarm/
├── MainActivity.kt              Entry point and Material 3 theme with dynamic color
├── ui/HomeScreen.kt             Setup checklist, next alarm card, upcoming events
├── permissions/PermissionStep.kt  Each setup step: how it's checked and where it links
├── calendar/CalendarRepository.kt Calendar queries and alarm matching rules
└── alarm/
    ├── AlarmScheduler.kt        Next-event alarm, snooze, and test alarms
    ├── AlarmReceiver.kt         Fires alarms and handles snooze, dismiss, boot, and update
    ├── AlarmNotifications.kt    Ringing and snoozed notifications and their channels
    ├── AlarmActivity.kt         Full-screen alarm over the lock screen
    └── CalendarChangeJob.kt     Reschedules when the calendar provider changes
```

## ⚠️ Limitations

- **Force stop disables everything.** Settings > Apps > Force stop puts the app in Android's stopped state, which
  clears its alarms and blocks background work until you open it again. No app can opt out of this. Swiping the
  app out of recents is fine on Pixel and stock Android. Some manufacturers' phones, like Xiaomi, Huawei, and
  OnePlus, treat that swipe as a force stop.
- **Pending snoozes don't survive a reboot.** The next-event alarm is restored after a reboot, but a snooze that
  was waiting is not.
- **It only sees what has synced to the phone.** Events added on the web appear only after your calendar app
  syncs them to the device.
- **Do Not Disturb** lets alarms through by default. If you've changed that setting, alarms may be silenced.

## 🩺 Troubleshooting

**🗓️ A new calendar or its events don't show up.**
Calendar Alarm reads the phone's local calendar database. For a newly created Google calendar, the phone often
syncs the calendar itself first and its events later.
1. In Google Calendar, go to Settings, tap the calendar, and make sure **Sync** is on.
2. Then go to Android Settings > Passwords & accounts > *your account* > Account sync, tap the menu, and choose
   **Sync now**.

If the event appears in the Google Calendar app on the phone, Calendar Alarm can see it too.

**🔕 An alarm didn't ring.**
- Open the app and check every setup step has a check mark.
- Check that the **Next alarm** card shows the event you expect.
- Make sure the event isn't all-day.
- Make sure the app wasn't force-stopped since you last opened it.

**🔍 Can't find the app when searching "calendar."**
The Pixel Launcher's search favors the exact match, Google Calendar. Search for "calendar a," or add the app to
your home screen.

**💻 Check what's scheduled from a computer:**

```bash
adb shell dumpsys alarm | grep -A3 'com.jason.calendaralarm'
adb shell dumpsys jobscheduler com.jason.calendaralarm | grep -A3 'CalendarChangeJob'
```
