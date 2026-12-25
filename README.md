<div align="center">

<img src="docs/banner.svg" alt="SahlNotes · سهل للملاحظات" width="100%"/>

<br/><br/>

<a href="https://github.com/AliSherif1309/SahlNotes/releases/latest"><img src="https://img.shields.io/github/v/release/AliSherif1309/SahlNotes?label=Download%20APK&color=0B5D4B&style=for-the-badge" alt="Download APK"/></a>
<a href="https://alisherif1309.github.io/SahlNotes/"><img src="https://img.shields.io/badge/Web%20App-PWA%20Live-E5BC54?style=for-the-badge&labelColor=091E18" alt="Web App PWA"/></a>
<img src="https://img.shields.io/badge/Language-Arabic%20%26%20English-D4AF37?style=for-the-badge" alt="Arabic & English"/>
<img src="https://img.shields.io/badge/Privacy-Ad--Free%20%26%20Offline-073D32?style=for-the-badge" alt="Ad-Free & Offline"/>
<img src="https://img.shields.io/badge/UI-Compose%20%26%20Material%203-1E8A70?style=for-the-badge" alt="Jetpack Compose & Material 3"/>

</div>

**SahlNotes (`سهل للملاحظات`)** is an offline-first, dark-emerald Google Keep alternative for Android crafted in Kotlin, Jetpack Compose, and Room as part of the **Sahl App Suite**.

## Highlights

| Feature | What it gives you |
|---|---|
| **Notes & Smart Checklists** | 2-column masonry grid & single-column list toggle, Pinned & Others sections, 6 dark-mode Sahl colors, smooth auto-save, clickable URL links, collapsible `Completed` checklist section with up/down reordering, Archive, 30-day auto-purging Trash, and 5-second Undo Snackbar. |
| **Arabic-Normalized Instant Search** | Searches titles, bodies, checklist items, voice transcripts, and labels with Arabic normalization (`أ/إ/آ -> ا`, `ة -> ه`, `ى -> ي`, stripping tashkeel & tatweel) and automatic BiDi text directionality. |
| **Reminders, Prayer Presets & Pin-to-Shade** | Per-note One-time, Daily, Weekly, and Monthly reminders via `AlarmManager` + `BootReceiver`, optional 1-tap `After Fajr / Dhuhr / Asr / Maghrib` presets from **Sahl Adhan** (`content://com.sahl.adhan.union/prayer_state`), `SahlNotif` emerald/gold notification cards with **Done / Archive**, **Snooze 30m**, and **Pin to Shade** actions, plus a silent pinned-notes notification channel. |
| **Voice Notes & WebP Images** | Lightweight local `AAC/M4A` voice recording with inline playback bars on both cards and editor + 1-tap speech-to-text transcription; Camera & Gallery photos compressed automatically to local `WebP` (`max 1600px`, quality `80`) with full-screen pinch-to-zoom viewer. |
| **1-Tap Share Target (`ACTION_SEND`)** | Share any text, link, or photo from any Android app into a transparent Sahl bottom sheet to save straight into `SahlNotes` in 1 tap. |
| **Google Keep Takeout Import & JSON Backup** | Import Google Takeout `.zip` archives or individual Keep `.json` files (preserving notes, checklists, labels, colors, pin/archive/trash flags, and timestamps without duplicates), plus full local SAF JSON backup & restore. |
| **Google Sign-In & Real-Time Firestore Sync** | Optional offline-first cloud sync via Firebase Auth (Credential Manager) + Firestore (`users/{uid}/notes` & `labels`) with Last-Write-Wins (`updatedAtMs`) & tombstone resolution; Room remains the instant local source of truth. |
| **Sticky Quick-Add Shade Note (`RemoteInput`)** | Silent persistent `SahlNotif` emerald/gold card in the notification shade (auto-restored on reboot) with **`+ Quick Note`** direct-reply to jot and sync notes from any app without opening SahlNotes, plus **`+ Checklist`** and **`Open`**. |
| **Dark-Emerald Home Screen Widget** | Scrollable home screen widget displaying pinned notes + 3 quick-create buttons (**Note**, **Checklist**, **Voice**) in Sahl's emerald/gold theme with EN/AR strings. |
| **Installable Web App (PWA)** | Live at **[alisherif1309.github.io/SahlNotes](https://alisherif1309.github.io/SahlNotes/)** — zero-build-step dark-emerald PWA with real-time Firestore sync, pinned sticky quick-capture bar, sticky focus/pop-out mode, 2-column masonry / list toggle, Arabic-normalized search, and desktop reminder notifications. |
| **Emerald, Gold & Offline Thmanyah** | Dark emerald (`#091E18` / `#0E2A22`), Sahl Gold (`#E5BC54`), Mint Confirm (`#1FD199`), bundled offline **Thmanyah Sans**, 100% EN/AR + RTL parity, Android 15 edge-to-edge safe-area insets, and a built-in GitHub Releases updater. |

## Install in Seconds

### Direct APK Download
1. Download the latest signed APK from **[GitHub Releases](https://github.com/AliSherif1309/SahlNotes/releases/latest)** (`SahlNotes-v<version>.apk`) and verify its SHA-256 against `SHA256SUMS.txt`.
2. Open the `.apk` on your Android device (Android 8.0+ / API 26+) to install.

### Install & Auto-Update with Obtainium
Track releases directly in **[Obtainium](https://github.com/ImranR98/Obtainium)** using the repository URL:
- **App Source URL:** `https://github.com/AliSherif1309/SahlNotes`
- **APK Asset Pattern:** `SahlNotes-v.*\.apk`

`SahlNotes` also includes a built-in **Check for updates** option in Settings with a zero-rate-limit GitHub Releases fallback.

## Build & Test

Requires JDK 17, Python 3, and Android SDK 35:

```bash
./gradlew testDebugUnitTest assembleDebug
python3 tools/prepare_thmanyah.py --check-apk app/build/outputs/apk/debug/app-debug.apk
```

## The Sahl Apps Family · عائلة تطبيقات سهل

A calm, ad-free, privacy-first, bilingual (Arabic & English) suite of everyday Android apps connected via **Sahl Union**:

[Sahl Adhan](https://github.com/AliSherif1309/SahlAdhan) · [Sahl Qibla](https://github.com/AliSherif1309/SahlQibla) · [Sahl Tasks](https://github.com/AliSherif1309/SahlTasks) · [Sahl Bookmarks](https://github.com/AliSherif1309/SahlBookmarks) · [Sahl Maps](https://github.com/AliSherif1309/SahlMaps) · [Sahl Phone](https://github.com/AliSherif1309/SahlPhone) · [Sahl Contacts](https://github.com/AliSherif1309/SahlContacts) · [Sahl Messages](https://github.com/AliSherif1309/SahlMessages) · [Sahl Camera](https://github.com/AliSherif1309/SahlCamera) · [Sahl Gallery](https://github.com/AliSherif1309/SahlGallery) · [Sahl Files](https://github.com/AliSherif1309/SahlFiles) · [Sahl PDF](https://github.com/AliSherif1309/SahlPDF) · [Sahl Voice](https://github.com/AliSherif1309/SahlVoice) · [Sahl Tools](https://github.com/AliSherif1309/SahlTools) · [Sahl Sync](https://github.com/AliSherif1309/SahlSync) · [Sahl Home](https://github.com/AliSherif1309/SahlHome)

## License & Sadaqah Jariyah

Released free and open-source with zero ads and zero tracking. Dedicated as a **Sadaqah Jariyah (صدقة جارية)** — may it be beneficial to everyone who preserves useful knowledge with it.
