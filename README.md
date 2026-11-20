# Wish Reminder 🎂💍

Android app that reminds you of birthdays and anniversaries and helps you send wishes.

## Features
- Elegant champagne-gold theme (dark & light), celebrations grouped **month by month**
- Add birthdays / anniversaries (name, phone, date, optional year, profile photo)
- Pick a person from phone contacts, or **import** all birthdays/anniversaries saved in contacts
- **Per-person alarm-style pop-ups**: 1/2/3/7 days before at your chosen time, and on the day at your chosen time
- On the day: a full-screen **celebration pop-up** (confetti, photo, wish) – also over the lock screen
- **Unique sweet lines** for each person, with "✨ Another sweet line"
- **Memories**: save photos/collages per person, grouped by year; send a photo with the wish on WhatsApp
- **WhatsApp** / **SMS** buttons open the chat with the wish pre-filled
- **Auto SMS**: per person, the wish is sent automatically by SMS on the day
- Message placeholders: `{name}`, `{years}` (e.g. 30), `{nth}` (e.g. 25th)
- Survives reboot; missed pop-ups (phone off) are shown when the phone/app starts
- Builds are signed with `app/wishreminder.keystore`, so new versions install as updates and keep your data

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
