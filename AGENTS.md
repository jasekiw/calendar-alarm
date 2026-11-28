# AGENTS.md

Context for AI agents and contributors working on Calendar Alarm. User-facing docs live in `README.md`; this file
covers how the code works, why it's built the way it is, and the traps we've already hit.

## Keeping this file up to date (required)

**The AI agent working with the owner is responsible for keeping this file current.** Treat updating it as part of
finishing every task, not as optional documentation. The goal: a brand-new conversation that reads only this file
can resume exactly where the last one stopped, and can redo any development action without the old chat.

Before you finish a task that changed anything, update the relevant sections in the same commit as the change,
or in a follow-up commit if the change itself was already pushed:

- **Where we left off:**
  - move the "as of" date;
  - update the status, last commit, and work in progress;
  - append to the "Built so far" list;
  - refresh the unknowns a new session must check.
- **Design decisions:** add a row for every non-obvious choice. Include what was decided, why, and what was
rejected. Record decisions the owner made as the owner's, and say when a value was an agent default.
- **Reproducing the development environment and Common commands:** record every development action needed to get
back to the current state, with exact commands, versions, and file locations. That includes tool installs, SDK
packages, device setup, secrets, release steps, and new scripts. If you did it by hand and someone would have to
do it again, write it down.
- **Architecture and invariants:** update this whenever behavior or a rule the code relies on changes.
- **Gotchas:** add any problem that cost time, with its symptom and fix.
- **Open ideas:** add deferred ideas and remove finished ones.
- **Working with the owner:** add new preferences the owner states.

Rules:

- Keep it accurate. Delete or correct stale statements instead of appending contradictions.
- Never record secrets, passwords, email addresses, device IPs, absolute home paths, or calendar contents. This
repo is public. Use `~` paths and describe where secrets live instead.
- If the owner asks for something that conflicts with a recorded decision, follow the owner, then update the
decision row.
- Mention in your reply to the owner that you updated `AGENTS.md`, and what changed.



## Where we left off (as of 2026-11-28)

**Status: `v0.2.0` released (2026-11-28), including "Ring at Google Calendar notifications" (item 11 below),
which is verified on the phone. Its APK is verified as release-signed, versionCode 2.** The repo is <https://github.com/jasekiw/calendar-alarm>
(public, `main` only). There is no work in progress and no open branch. The phone runs a **debug** build, not the
release APK, so use `installDebug` unless you uninstall first.

Verification notes for item 11 (2026-11-27/28):
- The reminders table has rows for Alarm-calendar events, for example `minutes=30, method=1`.
- After a reminder time has passed, `dumpsys alarm` correctly points at the event's start.
- The owner confirmed a real alarm rang at a notification time.
- Still unknown: whether calendar *default* notifications produce reminder rows.

There is no planned next step. Ask the owner what they want next; "Open ideas" has candidates.

Built so far, in order:

1. Project scaffold and tooling. There was no Android Studio, so JDK 21, the SDK, and the Gradle wrapper were set
  up by hand.
2. A blank app installed over wireless debugging.
3. A permission checklist and a "next 10 events" list read from the calendar provider.
4. Alarms at event start for `#alarm`-tagged events, using the chained `setAlarmClock` design, calendar-change job,
  and boot/update handling.
5. 5-minute snooze, plus a silent snoozed notification with a countdown and "Dismiss alarm".
6. Two extra checklist steps: unrestricted battery, and keep active when unused.
7. Events in a calendar named `Alarm` also ring.
8. `.gitignore` hardening, initial commit, README with icon, badges, and section icons.
9. Release workflow with a permanent signing key in repo secrets. `v0.1.0` was published and its APK verified.
10. This `AGENTS.md` handoff file. It covers the state, decisions, environment reproduction steps, and the rule
  that agents keep it current. Created 2026-11-27; the owner committed it in `d46766e` and `07ab669`.
11. Alarm events also ring at each of their Google Calendar pop-up notification times (for example 10 minutes
  before), as well as at the start. The owner chose to apply this to alarm events only, never to other events.
    Built 2026-11-27, verified on the phone 2026-11-28, and released as `v0.2.0`.

Unknowns a new session should check rather than assume:

- **Which build is on the phone.** As of 2026-11-28 it was a debug build. The owner may since have uninstalled it
and installed a release APK. See "Starting a new session" below.
- **Whether wireless debugging is still paired and connected.** It was re-paired on 2026-11-27. The pairing expires
after about a week without use.
- **Whether the owner found problems during the week of testing.** Ask.



## Starting a new session

1. `cd ~/projects/calendar-alarm && git status -sb && git log --oneline -5` should be clean and in sync with
  `origin/main`.
2. `export PATH=~/Android/Sdk/platform-tools:$PATH; adb devices`. If the phone is missing, ask the owner to open
  Wireless debugging. Try `adb mdns services` and `adb connect`, then re-pair if needed (see "Device connection").
3. Identify the installed build:
  ```bash
   adb shell dumpsys package com.jason.calendaralarm | grep -m2 -E 'versionName|versionCode'
   adb pull "$(adb shell pm path com.jason.calendaralarm | sed 's/package://' | tr -d '\r')" /tmp/installed.apk
   ~/Android/Sdk/build-tools/36.0.0/apksigner verify --print-certs /tmp/installed.apk | grep SHA-256
  ```
   The release key's certificate SHA-256 is
   `d747da4e9425f9fc038e21ad9aa7b3997dd4035325c7bc3a43e8cf074f1ab8bf`. Anything else is a debug build signed with
   `~/.android/debug.keystore`. Match the install method to it: `installRelease` for release, `installDebug` for
   debug. Otherwise the install fails with a signature mismatch and needs an uninstall, which resets the setup
   checklist.
4. `adb shell dumpsys alarm | grep -A4 com.jason.calendaralarm` confirms an alarm is scheduled if any ringing
  events exist.



## What the app does

Android app that rings a real alarm (alarm-stream sound, vibration, full-screen over the lock screen) when chosen
calendar events start. An event rings if it is a **timed** (not all-day), non-canceled event that is either:

- in a calendar whose display name is `Alarm` (case-insensitive, trimmed; constant
`CalendarRepository.ALARM_CALENDAR_NAME`), even if that calendar is hidden, or
- tagged `#alarm` (regex `#alarm\b`, case-insensitive) in its title or description, in a **visible** calendar.

Such an "alarm event" rings at its start **and** at each of its pop-up notification times from the calendar's
reminders (Google Calendar "notifications"), for example 10 minutes before. Notifications on non-alarm events are
ignored and left to Google Calendar.

Alarms can be snoozed for 5 minutes (`AlarmScheduler.SNOOZE`). While snoozed, a silent notification shows a
countdown and a "Dismiss alarm" action that cancels the re-ring.

## Layout

```text
app/src/main/java/com/jason/calendaralarm/
├── MainActivity.kt                 Entry point + CalendarAlarmTheme (Material 3, dynamic color)
├── ui/HomeScreen.kt                Setup checklist, Next alarm card, test button, next 10 events
├── permissions/PermissionStep.kt   Enum of the 6 setup steps: check, runtime permission, settings intent, guidance
├── calendar/CalendarRepository.kt  All CalendarContract queries + alarm matching rules + whenLabel()
└── alarm/
    ├── AlarmScheduler.kt           scheduleNext (the chain), scheduleSnooze/cancelSnooze, scheduleTest
    ├── AlarmReceiver.kt            FIRE / TEST / DISMISS / SNOOZE / SNOOZE_FIRE / CANCEL_SNOOZE + boot/update/permission
    ├── AlarmNotifications.kt       Ringing + snoozed notifications, channels
    ├── AlarmActivity.kt            Full-screen alarm (showWhenLocked/turnScreenOn) with Snooze + Dismiss
    └── CalendarChangeJob.kt        JobScheduler content-trigger job on content://com.android.calendar
.github/workflows/release.yml       Builds + signs + attaches APK on release publish
docs/icon.svg                       SVG copy of the launcher icon for the README (mirrors ic_launcher.xml)
gradle/libs.versions.toml           Version catalog
gradle/gradle-daemon-jvm.properties Pins the Gradle daemon to JDK 21
```

Single module, no DI, no database, no WorkManager. Singletons are Kotlin `object`s. UI is Jetpack Compose only.

## Toolchain


| Thing                           | Value                                                                                      |
| ------------------------------- | ------------------------------------------------------------------------------------------ |
| AGP                             | 9.5.1 (uses AGP 9 built-in Kotlin; there is **no** `org.jetbrains.kotlin.android` plugin)  |
| Kotlin                          | 2.4.21 (+ `org.jetbrains.kotlin.plugin.compose`)                                           |
| Gradle                          | 9.8.2 via wrapper                                                                          |
| JDK                             | 21 (daemon pinned in `gradle/gradle-daemon-jvm.properties`; `kotlin { jvmToolchain(21) }`) |
| compileSdk / targetSdk / minSdk | 37 / 37 / 26                                                                               |
| SDK packages                    | `platform-tools`, `platforms;android-37.0`; build-tools 36 is auto-downloaded by AGP       |




### This development machine (Fedora, no Android Studio)

- System Java is 25 (JRE only). It is intentionally untouched. JDK 21 (Temurin) lives in
`~/.local/share/jdks/jdk-21.0.13+9` and Gradle finds it through `org.gradle.java.installations.paths` in
`~/.gradle/gradle.properties`. Don't set a global `JAVA_HOME`.
- Android SDK: `~/Android/Sdk`. `~/.bashrc.d/android.sh` exports `ANDROID_HOME` and puts `platform-tools` and
`cmdline-tools/latest/bin` on `PATH`. Agent shells may not source it, so prefix commands with
`export PATH=~/Android/Sdk/platform-tools:$PATH` or use full paths.
- `local.properties` (`sdk.dir=...`) and `keystore.properties` exist locally and are gitignored.
- The current `sdkmanager` prints package paths with `/` in `--list` output (e.g. `platforms/android-37.0`) but
still accepts `;` in install arguments (`"platforms;android-37.0"`).
- Use `sudo -A` if root is ever needed (no TTY). Prefer `aria2c` for large downloads.



## Reproducing the development environment

These are the exact actions taken to set up the current development machine (Fedora, bash, no Android Studio). Run
them in order on a fresh machine. Keep them updated whenever a version or step changes.

1. **JDK 21** (Temurin). System Java stays as is.
  ```bash
   mkdir -p ~/.local/share/jdks
   aria2c -x 16 -s 16 -d /tmp -o jdk21.tar.gz \
     "https://github.com/adoptium/temurin21-binaries/releases/download/jdk-21.0.13%2B9/OpenJDK21U-jdk_x64_linux_hotspot_21.0.13_9.tar.gz"
   tar -xzf /tmp/jdk21.tar.gz -C ~/.local/share/jdks
   echo "org.gradle.java.installations.paths=$HOME/.local/share/jdks/jdk-21.0.13+9" >> ~/.gradle/gradle.properties
  ```
   For the latest 21 build, query
   `https://api.adoptium.net/v3/assets/latest/21/hotspot?architecture=x64&image_type=jdk&os=linux`.
2. **Android command-line tools and SDK packages.**
  ```bash
   mkdir -p ~/Android/Sdk/cmdline-tools
   aria2c -x 16 -s 16 -d /tmp -o cmdline.zip \
     "https://dl.google.com/android/repository/commandlinetools-linux-16111833_latest.zip"
   unzip -q /tmp/cmdline.zip -d /tmp/ct && mv /tmp/ct/cmdline-tools ~/Android/Sdk/cmdline-tools/latest
   export JAVA_HOME=~/.local/share/jdks/jdk-21.0.13+9 ANDROID_HOME=~/Android/Sdk
   yes | ~/Android/Sdk/cmdline-tools/latest/bin/sdkmanager --licenses
   ~/Android/Sdk/cmdline-tools/latest/bin/sdkmanager "platform-tools" "platforms;android-37.0"
  ```
   For the newest cmdline-tools zip name, list
   `https://dl.google.com/android/repository/repository2-3.xml`. Build-tools are fetched by AGP on the first build.
3. **Shell environment.** Create `~/.bashrc.d/android.sh`, which `~/.bashrc` sources:
  ```bash
   export ANDROID_HOME="$HOME/Android/Sdk"
   export ANDROID_JAVA_HOME="$HOME/.local/share/jdks/jdk-21.0.13+9"
   export PATH="$ANDROID_HOME/platform-tools:$ANDROID_HOME/cmdline-tools/latest/bin:$PATH"
  ```
4. **Clone and configure the project.**
  ```bash
   git clone https://github.com/jasekiw/calendar-alarm.git ~/projects/calendar-alarm
   cd ~/projects/calendar-alarm
   echo "sdk.dir=$HOME/Android/Sdk" > local.properties
   ./gradlew assembleDebug
  ```
   The Gradle wrapper (9.8.2) downloads itself. The daemon runs on JDK 21 through
   `gradle/gradle-daemon-jvm.properties` plus the installations path from step 1.
5. **Release signing (only needed for local release builds).** Restore the keystore from the owner's backup to
  `~/.android/keystores/calendar-alarm-release.jks`. Then create `keystore.properties` in the project root, with
   permissions `600`, containing `storeFile`, `storePassword`, `keyAlias=calendar-alarm`, and `keyPassword`.
   **Do not generate a new key.** A new key can't update existing installs or match the GitHub secrets. For
   reference only, the original key was created with
   `keytool -genkeypair -storetype PKCS12 -alias calendar-alarm -keyalg RSA -keysize 4096 -validity 36500 -dname "CN=Calendar Alarm"`.
6. **GitHub secrets.** Already set on the repo. Only re-run this if they're lost or the key is rotated:
  ```bash
   base64 -w0 ~/.android/keystores/calendar-alarm-release.jks | gh secret set SIGNING_KEYSTORE_BASE64 -R jasekiw/calendar-alarm
   printf '%s' "<password>" | gh secret set SIGNING_STORE_PASSWORD -R jasekiw/calendar-alarm
   printf '%s' "<password>" | gh secret set SIGNING_KEY_PASSWORD -R jasekiw/calendar-alarm
   printf '%s' "calendar-alarm" | gh secret set SIGNING_KEY_ALIAS -R jasekiw/calendar-alarm
  ```
7. **Phone.** On the phone, open Developer options and turn on Wireless debugging. Then pair as described in
  "Device connection". On the phone, the Alarm calendar must have Sync turned on in Google Calendar settings.
8. **GitHub CLI.** Run `gh auth login` as `jasekiw`. Push with the credential-helper command in "Signing and
  releases", or run `gh auth setup-git` once.



## Common commands

```bash
./gradlew assembleDebug                 # app/build/outputs/apk/debug/app-debug.apk
./gradlew installDebug                  # install on connected device
adb shell am start -n com.jason.calendaralarm/.MainActivity
./gradlew assembleRelease               # signed, minified (needs keystore.properties or SIGNING_* env)
./gradlew installRelease

# What's scheduled
adb shell dumpsys alarm | grep -A4 'com.jason.calendaralarm'
adb shell dumpsys jobscheduler com.jason.calendaralarm | grep -A4 CalendarChangeJob
adb shell dumpsys package com.jason.calendaralarm | grep -E 'User [0-9]+:|stopped='

# Calendar provider (read-only; the shell user can query it)
adb shell content query --uri content://com.android.calendar/calendars \
  --projection _id:calendar_displayName:visible:sync_events
adb shell "content query --uri content://com.android.calendar/instances/when/<startMs>/<endMs> \
  --projection title:begin:calendar_displayName:allDay"

# UI inspection without screenshots
adb exec-out uiautomator dump /dev/tty
adb exec-out screencap -p > /tmp/shot.png   # blank on FLAG_SECURE screens (e.g. some Settings pages)
adb logcat -d -b crash
```

There are no unit or instrumentation tests yet. Verification has been done on a real Pixel (Android 17) via the
commands above plus the in-app "Test alarm in 10 seconds" button.

## Device connection

The test phone is connected over **wireless debugging** (already paired with this machine).

- `adb mdns services` shows `_adb-tls-connect` (and `_adb-tls-pairing` while the phone's pairing dialog is open).
adb usually auto-connects via mDNS. The connect port changes whenever wireless debugging is toggled.
- To pair again: on the phone, open Wireless debugging and tap "Pair device with pairing code". Then
`adb pair <ip>:<pairing-port> <code>` and `adb connect <ip>:<connect-port>`.
- A manual `adb connect` plus the mDNS auto-connect can list the same phone twice. `adb disconnect <ip:port>` the
manual one, or `installDebug` installs twice.
- Gradle installs to **all users** on the device (main, work profile if allowed, Private space). That's harmless.



## Architecture and invariants



### One alarm, chained

An `AlarmTrigger(at, event, minutesBefore)` is a moment an alarm event rings: its start (`minutesBefore = 0`) or
`begin - minutes` for each alert reminder.

`AlarmScheduler.scheduleNext(context, after)` asks `CalendarRepository.nextTriggers(after)` for the trigger(s) with
the earliest `at > after`. It points **one** `setAlarmClock` alarm (request code `REQUEST_NEXT`, extra
`EXTRA_TRIGGER_AT`) at that time, or cancels the alarm if there are none. Nothing about future events is persisted;
every call re-reads the calendar provider.

- `triggersFrom` loads **all** alarm-event instances in the 365-day lookahead and doesn't stop at the first. A
reminder can be days before its event, so a later event's notification can come before a nearer event's start.
The filtered SQL keeps this set small.
- Callers:
  - `HomeScreen`, on every resume, even when the checklist is incomplete.
  - `CalendarChangeJob`.
  - `AlarmReceiver` on `BOOT_COMPLETED`, `MY_PACKAGE_REPLACED` and `SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED`.
  - `AlarmReceiver` after `ACTION_FIRE`.
- After firing, the receiver calls `scheduleNext(after = triggerAt)` with the **original trigger time**, not now.
A late-firing alarm therefore schedules any triggers it skipped for a time in the past, and Android fires those
immediately.
- On fire, `CalendarRepository.triggersAt(triggerAt)` re-queries, so events or reminders deleted, moved, or untagged
since scheduling don't ring. All triggers due at that moment ring.
- **One notification per event instance** (id `instanceId.hashCode()`). When a new trigger fires for an event, the
receiver first calls `AlarmScheduler.cancelSnooze(id)`, then posts. The start replaces a still-ringing or snoozed
"10 min before" alarm instead of stacking.
- Notification text uses absolute times (`AlarmTrigger.label()` gives "10 min before · Thu, Nov 5 · 9:00 AM – ...").
Text like "in 10 min" would be wrong once a snoozed alarm re-rings.
- `setAlarmClock` is used deliberately. It's exempt from Doze and App Standby and shows the status-bar alarm icon.
Don't downgrade it to `setExact*`.



### Calendar change detection

`CalendarChangeJob` is a JobScheduler content-trigger job (`FLAG_NOTIFY_FOR_DESCENDANTS`, update delay 5 s, max
delay 60 s). Content-trigger jobs fire once and can't be persisted across reboot.

- `onStartJob` calls `jobFinished` and **then** `register()`. Don't reorder: scheduling the same job ID while it is
running stops the running job.
- Known gap: if the process dies between `jobFinished` and `register()`, the watcher is gone until the next app
open, boot, or update. Candidate fixes: also call `register()` in the `ACTION_FIRE` branch, and/or add a periodic
backstop job.



### Notifications

- **Channel** `event_alarms` (IMPORTANCE_HIGH):
  - alarm-stream sound (`USAGE_ALARM`) and vibration;
  - `FLAG_INSISTENT` makes the sound loop;
  - `setTimeoutAfter(10 min)` stops it ringing unattended;
  - a full-screen intent opens `AlarmActivity`.
- **Channel** `snoozed_alarms` (IMPORTANCE_LOW, silent): the countdown chronometer and a "Dismiss alarm" action.
- Channel settings (sound, importance) are **immutable after creation**. Change behavior by using a new channel ID.
- Notification IDs:
  - `event.instanceId.hashCode()` for event alarms;
  - `AlarmNotifications.TEST_ID` (`Int.MIN_VALUE`) for the test alarm;
  - the snoozed notification reuses the alarm's ID, so the re-ring replaces it.
- Notifications are posted with `NotificationManager` after checking `PermissionStep.Notifications.isGranted`.



### PendingIntent identity

Android matches PendingIntents by action, data URI, component and request code. Extras don't count.


| Purpose                        | Identity                                                                                            |
| ------------------------------ | --------------------------------------------------------------------------------------------------- |
| Next-trigger alarm (the chain) | broadcast, `REQUEST_NEXT` (1), action FIRE, extra `trigger_at`                                      |
| Test alarm                     | broadcast, `REQUEST_TEST` (2), action TEST                                                          |
| Snooze alarm                   | broadcast, request 0, action SNOOZE_FIRE, data `calendaralarm://snooze/<id>` (one per notification) |
| Notification actions           | broadcast, request = notification id, distinct actions (DISMISS / SNOOZE / CANCEL_SNOOZE)           |
| Full-screen / content          | activity, request = notification id                                                                 |


If you add a new alarm type, give it its own identity so it can't overwrite the chain alarm.

### Calendar queries

- All queries go through `CalendarContract.Instances`, which expands recurring events, with a 365-day lookahead.
- `forEachInstance` walks a cursor with a stop callback so cursors are always closed. An earlier version used a lazy
`sequence {}` around `cursor.use`, which leaked when callers stopped iterating early. Don't reintroduce that.
- SQL `LIKE '%#alarm%'` is a cheap case-insensitive prefilter. The exact rule is applied in Kotlin
(`isAlarmEvent`). Keep the SQL (`ALARM_CANDIDATE`) and Kotlin rules in sync.
- Notification offsets come from `CalendarContract.Reminders`, keyed by `EVENT_ID`; recurring instances share their
event's reminders. `withAlertMinutes` reads them in batches of 500 IDs.
  - Rows that count: `METHOD` in DEFAULT, ALERT or ALARM, and `MINUTES > 0`.
  - Rows that don't: EMAIL, SMS, `-1` (meaning "use the calendar default"), and `0` (the start already rings).
  - Only alarm events get their reminders loaded, into `CalendarEvent.alertMinutes`.
- All-day events are stored as UTC midnights. `whenLabel()` formats them in UTC to keep the date, and they never
ring because they'd fire at a strange local time.
- Queries must run off the main thread (`Dispatchers.IO`, or `goAsync()` + `thread {}` in receivers).



### Setup checklist (`PermissionStep`)

The steps, in order:

1. `Calendar` (READ_CALENDAR)
2. `Notifications` (POST_NOTIFICATIONS, API 33+)
3. `ExactAlarms` (`canScheduleExactAlarms`, API 31+)
4. `FullScreen` (`canUseFullScreenIntent`, API 34+)
5. `Battery` (ignoring battery optimizations and not background-restricted)
6. `KeepActive` (`isAutoRevokeWhitelisted`, API 30+)

Steps not applicable on older APIs count as granted. On Android 12+, "Pause app activity if unused" is a single
toggle that covers both hibernation and permission auto-revoke.

- Steps unlock in order, and statuses re-check on resume.
- A runtime permission denied with "don't ask again" switches that step's button to "Open settings".
- The events list only appears when all steps are done, but alarm scheduling runs regardless. It only needs
Calendar and ExactAlarms.
- `ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` needs the `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` manifest
permission, which is declared. If a settings intent isn't resolvable, the app falls back to App info.



## Signing and releases

- Release key: `~/.android/keystores/calendar-alarm-release.jks` (PKCS12, alias `calendar-alarm`). Local
credentials are in the gitignored `keystore.properties` (`storeFile`, `storePassword`, `keyAlias`,
`keyPassword`). **Never commit, print, or regenerate it.** Losing it means existing installs can't be updated.
- `app/build.gradle.kts` reads signing values from env vars first (`SIGNING_STORE_FILE`, `SIGNING_STORE_PASSWORD`,
`SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD`), then from `keystore.properties`. With neither, release builds are
unsigned.
- Versioning: `-PappVersionName` / `-PappVersionCode`, defaulting to `0.1.0` / `1`.
- `.github/workflows/release.yml` runs on `release: published` or a manual dispatch with a `tag` input. It:
  1. checks out the tag;
  2. sets up JDK 21 and installs SDK platform 37;
  3. decodes the `SIGNING_KEYSTORE_BASE64` secret;
  4. runs `assembleRelease` with `versionName = tag minus "v"` and `versionCode = github.run_number`;
  5. verifies the signature with `apksigner`;
  6. uploads `calendar-alarm-<tag>.apk` with `gh release upload --clobber`.
- Release command: `gh release create vX.Y.Z --generate-notes`. Releases so far: `v0.1.0`, then `v0.2.0` (2026-11-28, with hand-written notes).
`versionCode` is the workflow run number, so it increases by one per release run.
- **Debug and release builds share the application ID but have different signatures.** Switching between them on a
device requires an uninstall. We intentionally did **not** add `applicationIdSuffix` to debug builds, because
two installed copies would both ring for every event.
- Pushing: plain `git push` may not have credentials configured. This works without changing global config:
`git -c credential.helper= -c 'credential.helper=!gh auth git-credential' push`.



## Design decisions (and why)

These were deliberate choices. Revisit them only with a reason.


| Decision                                                                                             | Why                                                                                                                                                                                        | Rejected alternative                                                                                  |
| ---------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ | ----------------------------------------------------------------------------------------------------- |
| One `setAlarmClock` alarm pointed at the next event, chained on fire                                 | Always correct by construction, since the calendar is re-read every time. Nothing to persist or go stale.                                                                                  | One alarm per event: has to be kept in sync with every edit, and Android caps pending alarms per app. |
| Ringing via a notification with `FLAG_INSISTENT` + full-screen intent                                | Loops the alarm sound with no service. Simple and reliable.                                                                                                                                | Foreground service playing audio: more code, and Android 14+ foreground-service type restrictions.    |
| `JobScheduler` content-trigger job for calendar changes                                              | Implicit-broadcast limits (Android 8+) make a manifest receiver for `PROVIDER_CHANGED` unreliable. Content triggers are the supported way to watch a provider while the app isn't running. | WorkManager: extra dependency for the same thing. Periodic polling: slow and wasteful.                |
| Ring at Google Calendar notifications **only for alarm events**, plus at the start                   | The owner's choice. Google gives most events default notifications, so applying this to every event would ring constantly.                                                                 | All events with notifications. Notifications only, skipping the start ring.                           |
| Reminder and start alarms share one notification per event, and a new trigger cancels the old snooze | Avoids two ringing or snoozed alarms for the same meeting.                                                                                                                                 | Separate notification per trigger.                                                                    |
| Reminders read from the `Reminders` table, not `CalendarAlerts`                                      | `Reminders` is the source of truth for any time range. `CalendarAlerts` is only filled by the provider for the near future.                                                                | `CalendarAlerts`.                                                                                     |
| Skip all-day events                                                                                  | They're stored as UTC midnight, so they'd ring at an odd local time.                                                                                                                       | Ring at local midnight, or at a configurable time (still an open idea).                               |
| Alarm calendar rings even when hidden; `#alarm` only in visible calendars                            | A dedicated alarm calendar is often hidden to reduce clutter, while a hidden regular calendar likely means "ignore these".                                                                 | Applying visibility to both.                                                                          |
| Scheduling runs even when the checklist is incomplete                                                | Alarms only need calendar + exact alarms. The battery and keep-active steps improve reliability but shouldn't block alarms.                                                                | Gating everything on all six steps, which was a regression we caught and fixed.                       |
| No `applicationIdSuffix` for debug                                                                   | Debug and release installed side by side would both ring for every event.                                                                                                                  | Suffix, which would have avoided the uninstall when switching builds.                                 |
| Release key in repo secrets, `versionCode = run_number`                                              | Every release APK updates the previous one in place.                                                                                                                                       | Debug-signed CI builds: a random key per run, so they can't update each other.                        |
| 5-minute snooze, 10-minute ring timeout                                                              | The owner chose the snooze length, and the ring timeout was an agent default. Both are single constants (`AlarmScheduler.SNOOZE`, `AlarmNotifications.ringFor`).                           | —                                                                                                     |
| Material 3 dynamic color, platform `Theme.Material` as the XML theme                                 | No AppCompat dependency needed.                                                                                                                                                            | AppCompat.                                                                                            |




## Working with the owner

- The owner tests on a Pixel 10 Pro XL running Android 17, with Personal, Work and Private space profiles. They
prefer verifying on the real phone over emulators, and agents have been running builds and installs and checking
`dumpsys` themselves over wireless adb.
- Ask before visible or public actions, such as publishing a GitHub release, and before anything that rings the
owner's phone unexpectedly. Routine `installDebug` was fine.
- Answer yes/no questions with "yes" or "no" first, then the caveats.
- Root commands need `sudo -A`. Never pipe passwords.
- The always-applied workspace rule about "Setting up Local Infrastructure Platform" (Kind clusters, UptimeRMX,
Crossplane) belongs to a different project. It doesn't apply here.



## Gotchas we've hit

- **Stale Gradle daemon**: a daemon started from a since-deleted Gradle distribution caused
`NoSuchFileException: .../gradle-runtime-api-info-*.jar`. Fix: `./gradlew --stop`, then retry.
- `adb shell content query --where` **with parentheses** fails with `syntax error: unexpected '('` unless you
quote the whole remote command: `adb shell "content query ... --where 'event_id IN (1,2)'"`.
- **ADB wireless authorization expires** after about a week without a connection. The connect port stays open, but
`adb connect` just prints `failed to connect`. Re-pair with a new code.
- `am start` printing "Activity not started, intent delivered to currently running top-most instance" or "task
brought to front" after an install is harmless.
- **New Google calendars sync in two stages.** The calendar row appears first, with zero events, and the events
arrive on a later sync. This looked like "the app can't see the Alarm calendar." Fix on the phone: Account sync >
Sync now, or Google Calendar > Refresh. Diagnose with the `content query` commands above before suspecting the
code.
- **Pixel Launcher search** for "calendar" shows only Google Calendar; "calendar a" finds this app. That's search
ranking, not an install problem.
- **Force stop** clears alarms and jobs and blocks broadcasts until the app is opened. No app can prevent it. Swiping
from recents is fine on Pixel and stock Android.
- Exact-alarm permission is denied by default for new installs on Android 14+. Revoking it kills the app and
clears its alarms.
- Pending snoozes are not persisted and are lost on reboot. Only the next-event alarm is rebuilt at boot.



## Privacy (public repo)

- Never commit `local.properties`, `keystore.properties`, `*.jks`, `*.keystore`, `google-services.json`, or APKs.
`.gitignore` covers these, but check `git diff --cached --name-only` before committing.
- Don't put personal data in commits, docs, or screenshots: email addresses, device IPs, home-directory paths, or
real calendar event contents. README has no screenshots for this reason. Use test events if screenshots are
added.
- Reading the user's calendar via `adb shell content query` for debugging is fine. Keep projections minimal and
don't copy event contents into files.



## Conventions

- Kotlin official code style. Match the existing density of comments: only explain constraints the code can't show.
- Keep `README.md` in sync with behavior changes, including the matching rules, setup checklist, limitations, and
badge versions. The badge versions are hard-coded.
- If the launcher icon changes, update `docs/icon.svg` too.
- Verify on the device after changes: `installDebug`, then check `dumpsys alarm` / `jobscheduler`, `logcat -b crash`,
and the in-app test alarm.



## Open ideas / not yet done

- Re-register `CalendarChangeJob` on `ACTION_FIRE`; add a periodic backstop job.
- Detect a past force stop on launch (`ActivityManager.getHistoricalProcessExitReasons`, `REASON_USER_STOPPED`) and
warn the user.
- Notify the user if a required permission is lost while the app is closed.
- Persist pending snoozes so they survive a reboot.
- Optional ringing time for all-day events, such as 8 AM.
- Configurable snooze length, ring duration, and alarm calendar name.
- Reminders for all-day alarm events, such as "1 day before at 9 AM". These are skipped today along with all-day
events.
- If a "N min before" alarm is dismissed, optionally skip the start alarm for that event.
- No LICENSE file yet.
- No automated tests.

