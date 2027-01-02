<div align="center">

<img src="docs/banner.svg" alt="SahlNotes · سهل للملاحظات" width="100%"/>

<br/><br/>

<a href="https://github.com/AliSherif1309/SahlNotes/releases/latest"><img src="https://img.shields.io/github/v/release/AliSherif1309/SahlNotes?label=Download%20APK&color=0B5D4B&style=for-the-badge" alt="Download APK"/></a>
<a href="https://alisherif1309.github.io/SahlNotes/"><img src="https://img.shields.io/badge/Web%20App-PWA%20Live-D4AF37?style=for-the-badge&labelColor=07382C" alt="Web App PWA Live"/></a>
<img src="https://img.shields.io/badge/Language-Arabic%20%26%20English-D4AF37?style=for-the-badge" alt="Arabic & English"/>
<img src="https://img.shields.io/badge/Privacy-Ad--Free%20%26%20Offline-073D32?style=for-the-badge" alt="Ad-Free & Offline"/>
<img src="https://img.shields.io/badge/UI-Compose%20%26%20Material%203-1E8A70?style=for-the-badge" alt="Jetpack Compose & Material 3"/>

</div>

---

**SahlNotes (`سهل للملاحظات`)** is an offline-first, dark-emerald Google Keep alternative crafted for Android in Kotlin, Jetpack Compose, and Room — paired with a real-time installable Web PWA at **[alisherif1309.github.io/SahlNotes](https://alisherif1309.github.io/SahlNotes/)** — as part of the **Sahl Apps Family (`عائلة تطبيقات سهل`)**.

> **سهل للملاحظات (v0.6.0):** تطبيق ملاحظات وقوائم مهام يعمل بلا إنترنت بالكامل، بهوية الزمرد الداكن والذهب وخط ثمانية المدمج، مع الوضع الفاتح والداكن، وضع التركيز، مذكرة اليوم، إكمال تلقائي للوسوم و`[[روابط الملاحظات]]`، معاينة Markdown 2.0 تفاعلية (جداول، كتل برمجية مع نسخ سريع، فواصل، ومهام قابلة للتحديد)، مقارنة التغييرات في سجل الإصدارات، إيماءات السحب، تصدير Markdown (`.md`) وPDF، وبحث ذكي مع مقتطفات سياقية وسجل بحث أخير.

---

## ✨ Highlights · أبرز المميزات (v0.6.0)

| Feature | What it gives you |
|---|---|
| ✍️ **Markdown 2.0, Smart Enter & Inline Autocomplete** | Fenced **Code Blocks** with language label & 1-tap Copy, **Horizontal Dividers**, scrollable **Tables**, **interactive live task checkboxes** in Preview, **Strikethrough / Timestamp** toolbar buttons, **Smart Enter** list/task/quote auto-continuation & clean exit, and live inline `[[Wiki Link]]` & `#hashtag` autocomplete strips while typing. |
| 🧘 **Focus Mode, Duplicate Note & Markdown Export (`.md`)** | Distraction-free **Focus / Reading Mode**, 1-tap **Duplicate Note** (preserving body, checklist, color, and labels), and UTF-8 **Markdown (`.md`) export & share** alongside native A4 PDF export. |
| 📆 **Today's Daily Note & Drawer Hashtag Explorer** | 1-tap **Today's Daily Note** in the Drawer & Templates sheet (auto-creates or reopens `#daily-yyyy-MM-dd`), live **count badges** across Notes, Archive, Trash, and Labels, plus a dedicated **#Hashtags** explorer section in the Drawer. |
| 🔎 **Search 2.0 & List Swipe Gestures** | Arabic-normalized **context snippet** centering deep matches on Home cards, live **result-count pill**, **Recent Searches** history (up to 6 saved locally), and smooth **Swipe-to-Pin / Archive** gestures in List view. |
| 🕒 **Version History Diff View & Checklist Power Actions** | Inline **`+X / −Y` LCS line-level diff** inside Version History snapshots, plus **Check All** and **Sort A–Z** actions for checklists, **auto-focus** on newly created notes, and crisp light/dark contrast polish. |
| 🔒 **Locked / Private Notes (Biometric Vault)** | Lock sensitive notes behind Android `BiometricPrompt` (fingerprint, face, or device PIN fallback). Hides note previews automatically on Home cards, home screen widget, search results, and notifications while syncing lock state metadata across devices. |
| 🕒 **Note Version History (Last 10 Snapshots)** | Automatically saves up to 10 timestamped local snapshots per note (`note_revisions` Room table) on meaningful edits, with a clean bottom sheet to preview and 1-tap restore any earlier version. |
| ✅ **Smart Reusable Checklists + SahlTasks Handoff** | Slim Sahl Gold progress bar (`X/Y`) on cards and inside the editor, 1-tap **Uncheck All (`إلغاء تحديد الكل`)** for reusable travel/grocery/maintenance checklists, collapsible `Completed` section with reordering, and 1-tap **Send to SahlTasks (`إرسال إلى سهل للمهام`)** when `com.sahl.tasks` is installed. |
| ✍️ **Markdown, `#Hashtags` & `[[Note Links]]`** | Distraction-free instant editing paired with 1-tap lightweight Markdown preview (headings, **bold**, *italic*, `` `inline code` ``, bullet & task lists), clickable `#hashtags` (EN & AR) that filter notes immediately, and `[[Note Title]]` wiki-links that jump straight to linked notes. |
| 📷 **Offline Image OCR (`Extract Text`) & WebP Photos** | Camera & Gallery photos compressed locally to crisp `WebP` (`max 1600px`) with pinch-to-zoom viewer and unbundled Play Services ML Kit **Extract Text (`استخراج النص`)** to append recognized text straight into your note while keeping the APK slim. |
| 📄 **Native PDF Export & Quick Settings Tile** | Export any note to a clean, print-friendly A4 PDF via Android's built-in `PdfDocument` using offline **Thmanyah** typography (with title, labels, body, checklist progress, and images) and share via `FileProvider`. Plus an Android **Quick Settings Tile** to open a new note instantly from the shade. |
| 📋 **Starter Templates & Smart Filter Chips** | 4 bilingual quick templates on long-press FAB or `+ Template` (**Meeting Notes**, **Travel Packing Checklist**, **Daily Gratitude & Adhkar**, **Equipment / Work Log**) plus horizontal smart filter chips (`All`, `Pinned`, `Checklists`, `Voice`, `Images`, `Reminders`, `Locked`, `#Hashtags`, and Labels). |
| 🔔 **Reminders, Prayer Presets & Sticky Quick-Add** | One-time, Daily, Weekly, and Monthly reminders via `AlarmManager` + `BootReceiver`, 1-tap `After Fajr / Dhuhr / Asr / Maghrib` presets from **Sahl Adhan**, `SahlNotif` emerald/gold cards with **Done / Archive**, **Snooze 30m**, **Pin to Shade**, and a silent persistent **Sticky Quick-Add** (`RemoteInput`) card. |
| 🎙️ **Voice Notes, Share Target & Keep Import** | Local `AAC/M4A` voice recording with inline playback + speech-to-text, 1-tap Android `ACTION_SEND` Share Target bottom sheet, **Google Keep Takeout `.zip`/`.json` import**, and portable SAF JSON backup & restore. |
| ☁️ **Real-Time Cloud Sync, Widget & Live Web PWA** | Optional Google Sign-In + Firestore Last-Write-Wins sync with Room as instant offline source of truth, a dark-emerald Home Screen Widget, and the installable Web PWA live at **[alisherif1309.github.io/SahlNotes](https://alisherif1309.github.io/SahlNotes/)** (with smart filter chips, Markdown preview, checklist progress + Uncheck All, and sticky pop-out mode). |
| 🌙 **Emerald, Gold & Offline Thmanyah** | 2-column masonry / list toggle, 6 dark-mode Sahl colors, Arabic-normalized instant search (`أ/إ/آ -> ا`, `ة -> ه`, `ى -> ي`, stripping tashkeel), bundled offline **Thmanyah Sans**, 100% EN/AR + RTL parity, Android 15 edge-to-edge safe-area insets, and built-in GitHub Releases updater. |

---

## 📲 Install in Seconds

### Direct APK Download
1. Tap **[Download APK](https://github.com/AliSherif1309/SahlNotes/releases/latest)** above (`SahlNotes-v<version>.apk`) and verify its checksum against `SHA256SUMS.txt`.
2. Open the downloaded `.apk` file on your Android device (Android 8.0+ / API 26+) to install.
3. **SahlNotes** also includes a built-in **Check for updates** option in Settings.

### Install & Auto-Update with Obtainium
Track signed releases automatically in **[Obtainium](https://github.com/ImranR98/Obtainium)**:
- **App Source URL:** `https://github.com/AliSherif1309/SahlNotes`
- **APK Asset Pattern:** `SahlNotes-v.*\.apk`

### Open Web App (PWA)
Visit **[https://alisherif1309.github.io/SahlNotes/](https://alisherif1309.github.io/SahlNotes/)** on desktop or mobile and click **Install App** for a synced dark-emerald PWA.

---

## 🛠️ Build & Test

Requires JDK 17, Python 3, and Android SDK 35:

```bash
./gradlew testDebugUnitTest assembleDebug
python3 tools/prepare_thmanyah.py --check-apk app/build/outputs/apk/debug/app-debug.apk
```

---

## 🌿 The Sahl Apps Family · عائلة تطبيقات سهل

A calm, ad-free, privacy-first, bilingual (**Arabic & English**) suite of everyday Android apps crafted in **Emerald & Gold** and connected via **Sahl Union**:

| App | Focus | Repository |
|---|---|---|
| 🕌 **Sahl Adhan** (`سهل للأذان`) | Accurate offline prayer times, adhan alerts & widgets | [AliSherif1309/SahlAdhan](https://github.com/AliSherif1309/SahlAdhan) |
| 🧭 **Sahl Qibla** (`سهل للقبلة`) | Offline Qibla compass & prayer direction | [AliSherif1309/SahlQibla](https://github.com/AliSherif1309/SahlQibla) |
| ✅ **Sahl Tasks** (`سهل للمهام`) | Offline task manager, habits, focus timer & calendar | [AliSherif1309/SahlTasks](https://github.com/AliSherif1309/SahlTasks) |
| 📝 **SahlNotes** (`سهل للملاحظات`) | Offline-first notes, checklists, vault, Markdown & OCR | [AliSherif1309/SahlNotes](https://github.com/AliSherif1309/SahlNotes) |
| 🔖 **Sahl Bookmarks** | Private bookmarks & read-later manager | [AliSherif1309/SahlBookmarks](https://github.com/AliSherif1309/SahlBookmarks) |
| 🗺️ **Sahl Maps** | Calm offline-friendly maps & navigation | [AliSherif1309/SahlMaps](https://github.com/AliSherif1309/SahlMaps) |
| 📞 **Sahl Phone / Contacts / Messages** | Clean bilingual dialer, contacts & SMS suite | [SahlPhone](https://github.com/AliSherif1309/SahlPhone) · [SahlContacts](https://github.com/AliSherif1309/SahlContacts) · [SahlMessages](https://github.com/AliSherif1309/SahlMessages) |
| 📷 **Sahl Camera / Gallery / Voice** | Private photo capture, gallery & voice recorder | [SahlCamera](https://github.com/AliSherif1309/SahlCamera) · [SahlGallery](https://github.com/AliSherif1309/SahlGallery) · [SahlVoice](https://github.com/AliSherif1309/SahlVoice) |
| 📁 **Sahl Files / PDF / Tools / Sync** | Everyday file manager, PDF viewer, utilities & local sync | [SahlFiles](https://github.com/AliSherif1309/SahlFiles) · [SahlPDF](https://github.com/AliSherif1309/SahlPDF) · [SahlTools](https://github.com/AliSherif1309/SahlTools) · [SahlSync](https://github.com/AliSherif1309/SahlSync) |
| 🎨 **Sahl Home & Sahl TV** | Calm home launcher, theme hub & Android TV launcher | [SahlHome](https://github.com/AliSherif1309/SahlHome) · [SahlTV-Launcher](https://github.com/AliSherif1309/SahlTV-Launcher) |

---

## 💚 License & Credits

Released free and open-source with zero ads and zero tracking by **Ali Sherif (`AliSherif1309`)**. Dedicated as a **Sadaqah Jariyah (صدقة جارية)** — may it be beneficial to everyone who preserves useful knowledge with it.
