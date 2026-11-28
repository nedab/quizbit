# 🃏 QuizBit

Android-App (Kotlin, Jetpack Compose, Material 3) zum Lernen mit Fragen-Sets und
**Level-System (L0–L4)**: Richtig beantwortete Fragen steigen auf (L1–L4), falsch
beantwortete fallen zurück auf L0 (Sammelbecken). Alles läuft **offline lokal** –
kein Konto, keine Werbung, keine Cloud.

## ✨ Features

- Fragen-Sets importieren: **CSV** (aus Excel/Google Sheets), **Markdown-Checkboxen** („Text einfügen“
  oder Datei), JSON als stiller Fallback – mit **Import-Vorschau** (Set-Name editierbar, Fragen, Warnungen)
  und Duplikat-Dialog (Ersetzen/Ergänzen/Abbrechen); eingebaute Beispiel-Sets (Allgemeinwissen, Mathe mit `$…$`)
- **LaTeX-Formeln** in Fragen/Optionen werden nativ gerendert (eigener Compose-Renderer, kein WebView):
  Brüche als `1/2`, Mal-Punkt `·`, `	imes`→`·`, Wurzeln, Hoch-/Tiefstellung, griechische Buchstaben
- **Level-System L0–L4** im Quiz (max. 10 Fragen/Runde, niedrige Level zuerst, Fortschrittsbalken,
  A/B/C-Optionen, Feedback-Tönung grün/rot); **Statistik** pro Set (Richtigkeitsquote + Ø Antwortzeit)
  und **🔥 Streak** (zählt nur, wenn nicht alles schon L4 ist – Anti-Farming, im Set-Detail sichtbar)
- **Sammlungen** (z. B. „Schule“) mit Filter-Chips in der Setliste
- **Teilen & Transfer**: Set als CSV/Markdown-Datei per Share-Sheet (Quick Share/WhatsApp/…),
  **QR-Code-Transfer** lokal auf anderes Gerät (Set-Detail zeigt „Als QR teilbar: N Code(s)“, Scan per Kamera)
- **Breadcrumbs** oben zeigen die aktuelle Ebene („Meine Sets › Mathe › Quiz“) und springen per Klick zurück
- Menü (⋮): Dark Mode (System/Hell/Dunkel), Sammlungen, **Version + Build** sichtbar, Über & Lizenz
- Zweistufiges Löschen (ganzes Set oder nur bestimmte Level), barrierefrei (TalkBack, ≥48 dp,
  dynamische Schrift), Tablet-adaptiv (Content zentriert, max 600 dp)
- Persistenz: **SQLite via Room** (v2, Migrationen, Schema-Export), DataStore (Settings/Streak),
  Hilt, Navigation 3 (type-safe, ViewModel pro Screen)
- Sicherheit: SAF-Import mit Limits, CSV-Injection-Schutz, JSON-Tiefenlimit, CAMERA nur für QR-Scan;
  CI-Gates: Unit-Tests + Android Lint + detekt + OSV-CVE-Scan (0 CVEs) + Dependency Verification (sha256)
- Tests: **54 Unit-Tests** (Parser incl. BOM/Markdown/Injection, QR-Protokoll, Exporter-Roundtrip,
  Streak-Logik, ViewModels – MockK + Turbine)

## 📱 Build & Run

```bash
./gradlew assembleDebug        # Debug-APK
./gradlew testDebugUnitTest    # Unit-Tests (54)
./gradlew :app:lintDebug :app:detekt   # Lint + detekt (report-only)
./gradlew :app:assembleRelease :app:bundleRelease  # signiertes Release (keystore.properties, gitignored)
python3 scripts/osv-scan.py    # CVE-Scan der Dependencies (OSV, ohne Key)
./gradlew :app:dokkaGenerateModuleHtml   # API-Doku aus KDoc (Dokka 2) → app/build/dokka-module/html/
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

- [Handbuch für Nutzer:innen](docs/handbuch.md) (+ LaTeX-Quelle `docs/handbuch.tex`)
- [Architektur & Speicher-Design](docs/speicher-design.md) – Phasenplan wächst mit
- [Entwicklungs-Tagebuch](docs/JOURNAL.md)
- API-Doku: `./gradlew :app:dokkaHtml` (Dokka aus KDoc)
- GitHub-Wiki (Staging): `../tmp/wiki-staging/` (Home, Handbuch, Architektur) – Push nach Wiki-Aktivierung + OK
- [Lizenz GPL-3.0](LICENSE) · [Bibliotheks-Lizenzen](CREDITS.md)

Design-Mockups + Emulator-Screenshots liegen im Geschwister-Repo `test-v1-figcraft` (FigCraft).

## 🤖 Transparenz: Mensch + KI

Diese App wurde **von einer KI gebaut** (OpenCode-Agent, Mistral-Modell) – **angewiesen, reviewed und
freigegeben von einem Menschen** (nedab, Repo-Owner). Alle Architektur-Entscheidungen, Prioritäten und
Freigaben kamen vom Menschen; die KI hat Code, Tests und Doku umgesetzt (siehe `docs/JOURNAL.md`).

## ⚖️ Lizenz

**GNU GPL-3.0** – freie Software: Nutzung/Änderung/Weitergabe nur unter GPL-3.0 (Copyleft).
Verwendete Open-Source-Bibliotheken (Apache-2.0/MIT/EPL): siehe [CREDITS.md](CREDITS.md).

## 🔒 Datenschutz

Offline, keine Datenerhebung, keine Werbung, kein Konto → Play-Data-Safety: „no data collected"
(einzige Permission: **CAMERA** nur für den QR-Scan, runtime mit Erklärung).
