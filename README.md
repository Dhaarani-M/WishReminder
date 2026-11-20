# Wish Reminder 🎂💍

Android app that reminds you of birthdays and anniversaries and helps you send wishes.

## Features
- Add birthdays / anniversaries (name, phone, date, optional year, custom wish message)
- Pick a person from phone contacts, or **import** all birthdays/anniversaries saved in contacts
- Notifications **1 day before** and **on the day** at a configurable time (default 09:00)
- **WhatsApp** button (list + notification) opens the chat with the wish pre-filled – just tap send
- **Auto SMS**: per person, the wish is sent automatically by SMS on the day
- Message placeholders: `{name}`, `{years}` (e.g. 30), `{nth}` (e.g. 25th)
- Survives reboot; missed checks (phone off) run when the phone/app starts

## Build (Android Studio)
1. Install Android Studio (Koala 2024.1 or newer).
2. *File → Open* → select this `WishReminder` folder. Let Gradle sync (downloads Gradle 8.7, AGP 8.5.2, SDK 34).
   - Behind a corporate proxy: *Settings → Appearance & Behavior → System Settings → HTTP Proxy*.
3. *Build → Build App Bundle(s) / APK(s) → Build APK(s)*.
   APK: `app\build\outputs\apk\debug\app-debug.apk`
4. Copy the APK to your phone and install it (allow "Install unknown apps"),
   or connect the phone with USB debugging and press ▶ Run.

Command line alternative (needs JDK 17 + Android SDK, `ANDROID_HOME` set): `gradlew.bat assembleDebug`

## First run on the phone
- Allow **notifications**.
- In ⚙ Settings: set reminder time, country code (default +91), and tap *Allow exact reminder timing*
  (Android 12+) so reminders fire exactly on time.
- Turning on *Auto-send SMS* asks for SMS permission. Standard SMS charges apply.
- Disable battery optimisation for the app on aggressive OEMs (Xiaomi, Oppo, Vivo, Samsung)
  so alarms are not killed.

## Notes
- WhatsApp does not allow apps to send messages silently – the WhatsApp action opens the chat with
  the message typed in; you tap send. Fully automatic sending is done via SMS.
- If you add a today's occasion after the reminder time has passed, use the WhatsApp/SMS buttons
  or *Settings → Run reminder check now*.

## Project layout
```
app/src/main/java/com/wishreminder/app/
  MainActivity.kt          app entry + navigation
  data/                    Occasion model, JSON storage, settings, contact import
  reminder/                alarm scheduling, daily check, notifications, WhatsApp/SMS
  ui/                      Compose screens (list, editor, settings, theme)
```
