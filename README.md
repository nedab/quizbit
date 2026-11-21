# Lernkarten-Quiz (test-v1)

Android-App (Kotlin, Jetpack Compose, Material 3): Fragen-Sets per CSV/JSON laden und im
**Level-System** lernen (L0 = Sammelbecken für neue Fragen, richtig → L1 … L4; falsch → zurück auf L0).
Sets lassen sich komplett oder nach Level-Bereichen (L0–L4) löschen und in Sammlungen gruppieren.

## Lizenz

**GNU GPL-3.0** – siehe `LICENSE`. Die App ist freie Software: Du darfst sie nutzen, ändern und
weitergeben, solange Weitergaben ebenfalls unter der GPL-3.0 stehen (Copyleft).
Verwendete Bibliotheken und deren Lizenzen: siehe `CREDITS.md`.

## Aufbau

- `app/src/main/java/.../data/` – Room-Datenbank (SQLite): Sets, Fragen, Level-Stände, Sammlungen
- `app/src/main/java/.../ui/` – Compose-Screens & Theme
- `app/src/main/java/.../model/` – Domänenmodell
- `docs/speicher-design.md` – Master-Plan (Phasen, Sicherheitskonzept, Dateiformate)
- `AGENTS.md` – Projekt-Gedächtnis (Entscheidungen, Regeln)

## Doku

- **Handbuch (Nutzer:innen):** `docs/handbuch.md` (LaTeX-Quelle folgt als `docs/handbuch.tex`)
- **Speicher-Design & Architektur:** `docs/speicher-design.md`
- **Entwicklungs-Tagebuch:** `docs/JOURNAL.md`
- **Lizenzen:** `LICENSE` (GPL-3.0), `CREDITS.md`

## Build & Test

```bash
./gradlew assembleDebug        # Debug-APK
./gradlew testDebugUnitTest    # Unit-Tests (Parser etc.)
```

## Design

UI-Mockups liegen im Geschwisterverzeichnis `../test-v1-figcraft/` (FigCraft). Exporte daraus
laufen über `../sync-figcraft-to-android.sh` in `app/src/main/res/`.
