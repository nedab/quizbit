# 🃏 Lernkarten-Quiz

Android-App (Kotlin, Jetpack Compose, Material 3) zum Lernen mit Fragen-Sets und
**Level-System (L0–L4)**: Richtig beantwortete Fragen steigen auf (L1–L4), falsch
beantwortete fallen zurück auf L0 (Sammelbecken). Alles läuft **offline lokal** –
kein Konto, keine Werbung, keine Cloud.

## ✨ Features

- Fragen-Sets per **CSV** (aus Excel/Google Sheets) oder **Markdown-Checkboxen** importieren
  (JSON als stiller Fallback); eingebaute Beispiel-Sets (Allgemeinwissen, Mathe mit LaTeX `$…$`)
- **Zweistufiges Löschen**: ganzes Set oder nur bestimmte Level (z. B. nur L0 „neu“)
- Quiz-Runden (max. 10 Fragen, niedrige Level zuerst) mit Fortschrittsbalken, L-Chips,
  A/B/C-Antworten, Feedback-Tönung (grün/rot mit Fade)
- Ergebnis per **Share-Sheet teilen** (WhatsApp/Instagram-Icons kommen vom System)
- Menü (⋮) mit Beispielfragen + Über/Lizenz; Dark Mode; barrierefrei (TalkBack, ≥48 dp Touch-Ziele,
  dynamische Schriftgrößen); Tablet-adaptiv (WindowSizeClass)
- Persistenz: **SQLite via Room** (Sets, Fragen, Level-Stände, Sammlungen), Hilt, Navigation 3 (type-safe)
- Tests: 18 Unit-Tests (Parser-Sicherheit, Import, ViewModels – MockK + Turbine)

## 📱 Build & Run

```bash
./gradlew assembleDebug        # Debug-APK
./gradlew testDebugUnitTest    # Unit-Tests
```

In Android Studio öffnen (Projektwurzel = dieses Verzeichnis), Emulator/Gerät wählen, ▶ Run.

## 🗂 CSV-Format (zum Selbsterstellen)

```
Set;Thema;Frage;Opt1|Opt2|Opt3;Richtige Antwort
"Mathe 7a";"Grundrechenarten";"Was ist 7 x 8?";"54|56|63";56
```

Trennzeichen `;`/`,` (automatisch), Optionen mit `|` (max. 3), Antwort = Text oder 1-basierte Nummer.
Beispiele liegen in `app/src/main/assets/beispiele/`.

## 📚 Doku

- [Handbuch für Nutzer:innen](docs/handbuch.md)
- [Architektur & Speicher-Design](docs/speicher-design.md)
- [Entwicklungs-Tagebuch](docs/JOURNAL.md)
- [Lizenz GPL-3.0](LICENSE) · [Bibliotheks-Lizenzen](CREDITS.md)

Design-Mockups liegen im Geschwister-Repo `test-v1-figcraft` (FigCraft).

## ⚖️ Lizenz

**GNU GPL-3.0** – freie Software: Nutzung/Änderung/Weitergabe nur unter GPL-3.0 (Copyleft).
Verwendete Open-Source-Bibliotheken (Apache-2.0/MIT/EPL): siehe [CREDITS.md](CREDITS.md).

## 🔒 Datenschutz

Offline, keine Datenerhebung, keine Werbung, kein Konto → Play-Data-Safety: „no data collected".
