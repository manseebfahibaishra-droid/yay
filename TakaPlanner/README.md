# Taka Planner

Android app (Kotlin, Jetpack Compose, Room) based on the web "Taka planner".

- Today left / over, main balance, today limit, per day from tomorrow, days left
- Entry types: spent, from parents (+days), extra income, deduct, add adjustment
- 3D amount wheel, date picker, edit, delete with undo
- Vault: add, move savings or all surplus, release, mark spent
- Daily list grouped by month and day, with "Change date" for a whole day
- PDF export (one month or everything) to Downloads
- JSON backup export/import, compatible with the web planner

## Build
Needs JDK 17, Gradle 8.7, Android SDK 34: `gradle assembleDebug`
APK: `app/build/outputs/apk/debug/app-debug.apk`

`app/debug.keystore` is a fixed debug signing key so updates install over each other.
Keep the repository private.
