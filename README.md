# SahlNotes (`com.sahl.notes`)

Offline-first Android notes & checklists app — part of the **Sahl App Suite** (`Sahl Union`).

## Phase 1 Foundation (`v0.1.0`)
- **Offline-first Room SQLite storage** with Firestore-sync-ready UUID & tombstone schema (`NoteEntity`, `ChecklistItemEntity`, `LabelEntity`, `NoteLabelCrossRef`).
- **Sahl Design System:** Deep emerald surfaces (`#091E18` / `#0E2A22`), Sahl Gold (`#E5BC54`), Mint Confirm (`#1FD199`), 6 dark-mode note colors, offline **Thmanyah Sans** typography, 100% EN/AR + RTL parity, automatic BiDi directionality, and Android 15 edge-to-edge safe-area insets.
- **Instant Arabic-Normalized Search:** Normalizes Alef (`أ/إ/آ -> ا`), Teh Marbuta (`ة -> ه`), Alef Maksura (`ى -> ي`), and strips tashkeel/tatweel across titles, bodies, checklist items, and labels.
- **Notes & Checklists:** 2-column masonry grid / single-column list toggle, Pinned & Others sections, smooth auto-save, clickable URL links, collapsible Completed checklist section with item reordering, 30-day Trash auto-purge, and 5-second Undo Snackbar.
- **Local Backup & Built-In Updater:** Android SAF JSON export/import round-trip, Sahl Union companion app discovery (`com.sahl.action.UNION_APP`), and GitHub Releases updater with zero-rate-limit redirect fallback.

## Build & Test
```powershell
.\gradlew.bat testDebugUnitTest assembleDebug -q --console=plain
```
