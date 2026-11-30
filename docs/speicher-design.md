# Speicher-Design & Weiterentwicklung – QuizBit (`test-v1`)

Stand: 2026-11-21 · Sprache der App & Kommentare: Deutsch, einfache Sprache (Zielgruppe zuerst Jugendliche)

---

## 1. Ziele / Anforderungen (vom Nutzer)

1. **Fragen per CSV laden** (CSV kann fast jedes Desktop-Programm exportieren). JSON bleibt als zweites Format erhalten.
2. **Fragen-Sets bündeln**: Jede Datei = ein Set (zusätzliches Feld im Datensatz, z. B. Set-Name + Kategorie pro Frage).
3. **Sets bequem entfernen** – z. B. „nicht mehr benötigtes Wissen" komplett aus der App löschen.
4. **Vor dem endgültigen Löschen fragen**: komplettes Set löschen ODER nur bestimmte **L-Bereiche** (s. 1a) des Sets behalten. „Kategorien“ im Lösch-Dialog = die L-Bereiche L0–L4.
5. **Karteikasten-Prinzip** bleibt das Lernprinzip – angezeigt als **L0–L4** (s. 1a).

## 1a. Namensgebung: L-Bereiche (L = **Level** – „Leitner" wird nirgends verwendet)

- Die bisherigen „Kasten K1..K5“ heißen in der App **L0..L4**.
- **L0 = Sammelbecken**: alle neuen Fragen starten hier; falsch beantwortet → zurück auf **L0**.
- **L1**: nach dem ersten richtigen Lösen. Jedes weitere richtige Lösen → eine Stufe höher, maximal **L4** („sitzt“).
- Anzeige in der App: Chips „L0: 3“, „L1: 5“, … statt bisher „K1: 3“.
6. **Sets auswählen & in Sammlungen kategorisieren** (z. B. „Schule", „Hobbys").
7. **Code lesbar & angemessen kommentieren** (Deutsch).
8. **Sicherheit = Priorität**: keine falschen Dateien laden, kein Code-Injection, keine Crashes durch Benutzereingaben; app-übliche Standards, aktuelle Android-Best-Practices.

---

## 2. Ist-Zustand (Analyse des vorhandenen Codes)

| Datei | Stand | Risiko / To-do |
|---|---|---|
| `Question.kt` | reines Datenmodell, `id = "q" + text.hashCode()` | IDs kollisionsanfällig; Hash ist nicht stabil über Re-Import → Kasten-Fortschritt verloren. |
| `QuestionParser.kt` | JSON (rekursiv via `JsonReader`) + CSV (eigener Parser) | **Rekursion ohne Tiefenlimit → StackOverflow bei bösartigem JSON**; keine Dateigrößen-/Zeilenlimits; CSV-Formel-Injection (`=`, `+`, `-`, `@`) nicht neutralisiert; falsche Antworten defaulten heimlich auf Index 0. |
| `QuizStore.kt` | Level-Fortschritt in SharedPreferences (`"id:kasten;…"`) | OK als Prinzip, aber String-Format unsauber; Fortschritt nicht mit Sets verknüpft; Fragen selbst werden **nicht** persistent gespeichert (bei App-Neustart alles weg). |
| `MainActivity.kt` | Alles in einer Datei, Zustand in `remember` | Fragen/Sets leben nur im Speicher; kein ViewModel/Repository; UI nicht testbar. |

**Fazit:** Fragen-Sets müssen erstmals **dauerhaft** gespeichert werden – dafür ist Room (Jetpack) der aktuelle Standard.

---

## 3. Soll-Design: Persistenz

### 3.1 Room-Datenbank (`quiz.db`), Version 1

| Entity | Felder | Zweck |
|---|---|---|
| `QuestionSetEntity` | `id` (UUID, PK), `name`, `sourceFileName`, `createdAt`, `collectionId` (nullable, FK) | Ein importiertes Set (eine Datei / Beispielfragen) |
| `QuestionEntity` | `id` (UUID, PK), `setId` (FK), `text`, `options` (JSON-String in DB), `correctIndex`, `thema` (String, default `"Allgemein"`) | Einzelne Frage inkl. optionalem Thema |
| `LevelStateEntity` | `questionId` (PK, FK), `level` (0..4 = L0..L4), `answeredCount`, `lastCorrect` | Lernstand pro Frage (ersetzt SharedPreferences) |
| `CollectionEntity` | `id` (UUID, PK), `name`, `createdAt` | Sammlung, der mehrere Sets zugeordnet werden können |

- **Stabile IDs:** UUID statt `hashCode()` → Re-Import desselben Sets erkennt Duplikate (optional: „Set existiert schon – überschreiben/ergänzen/abbrechen?“).
- Relationen: `QuestionEntity.setId → QuestionSetEntity.id` (ON DELETE CASCADE), `BoxStateEntity.questionId → QuestionEntity.id` (ON DELETE CASCADE).
  → **Entscheidung (Default):** Beim Löschen eines Sets/einer Kategorie werden die zugehörigen Kasten-Stände mitgelöscht. Re-Import startet dann bei Kasten 1.
- Room + Kotlin Coroutines + `Flow` für reaktive UI (Setliste aktualisiert sich automatisch).

### 3.2 App-Einstellungen
- Jetpack **DataStore (Preferences)** statt SharedPreferences für neue Settings (z. B. Rundengöße, „vor Löschen immer fragen“ an/aus).

### 3.3 Datei-Zugriff
- Weiterhin **SAF (Storage Access Framework)** – `ActivityResultContracts.OpenDocument` – kein Storage-Permission nötig. Das ist der sicherste Weg: die App sieht nur die vom Nutzer ausgewählte Datei.

---

## 4. Dateiformat-Spezifikation (neu)

### CSV (empfohlen für Desktop-Export)
```
Set;Kategorie;Frage;Opt1|Opt2|Opt3;Richtige Antwort
"Mathe 7a";"Grundrechenarten";"Was ist 7 x 8?";"54|56|63";56
```
- Trennzeichen `;` oder `,` (Auto-Erkennung), Kopfzeile wird erkannt.
- Spalten: optional `Set`, optional `Kategorie`, dann `Frage`, `Optionen` (getrennt durch `|`), `Antwort` (Text der richtigen Option oder 1-basierte Nummer).
- Set-Name: aus Spalte 1 oder aus dem Dateinamen (ohne Endung).
- Kategorie: Default `"Allgemein"`.

### JSON
```json
{
  "set": "Mathe 7a",
  "collection": "Schule",
  "questions": [
    { "question": "Was ist 7 x 8?", "options": ["54","56","63"], "answer": "56", "category": "Grundrechenarten" }
  ]
}
```
- Vorwärtskompatibel: alle neuen Felder optional.

---

## 5. Sicherheitskonzept (Priorität 1)

1. **Nur SAF-Dateipicker** – kein direkter Dateisystem-Zugriff, keine Permissions.
2. **Limits vor dem Parsen:** max. Dateigröße (z. B. 5 MB), max. Zeilen (z. B. 20 000), max. Fragen pro Datei (z. B. 5 000), max. Zeichen pro Feld (z. B. 2 000), max. Optionen pro Frage (z. B. 8), Optionen müssen ≥ 2 sein.
3. **CSV-Formel-Injection neutralisieren:** Zellen, die mit `=`, `+`, `-`, `@` beginnen, wird ein `'` vorangestellt (damit Excel/LibreOffice sie nicht als Formel ausführt, falls die Datei weitergereicht wird).
4. **Parser härten:**
   - JSON: **iterativ oder mit Tiefenlimit** (aktuell rekursiv ohne Limit → StackOverflow-Crash möglich). Exceptions immer abfangen.
   - CSV: eigener Parser bleibt, aber mit Feld-/Zeilen-Limits.
   - Immer `Dispatchers.IO`, nie Main-Thread → App friert nicht ein.
5. **Validierung mit klaren Fehlern:** Ergebnis als `sealed class ParseResult { Success(set, questions) / Error(message) }` – Meldungen in einfacher Sprache („Die Datei hat zu viele Zeilen“, „In Zeile 12 fehlt die Antwort“), nie Roh-Exceptions anzeigen.
6. **Keine dynamische Code-Ausführung** – es wird ausschließlich reiner Text/JSON gelesen; Compose-`Text` rendert sicher (kein HTML/WebView).
7. **Release-Build:** `minifyEnabled true` + R8, `buildConfigField` für nichts Sensibles, keine Nutzdaten in `Log` (nur Debug, ohne Inhalte).
8. **Backup:** `android:allowBackup="true"` mit `fullBackupContent`, DB wird gesichert (oder bewusst ausgeschlossen – Entscheidung dokumentieren).
9. **Falsche Dateiendungen tolerant behandeln:** Inhalt entscheidet (JSON beginnt mit `[`/`{`), nicht der Name – aber Größe wird **vor** dem Lesen geprüft (`OpenableColumns.SIZE`).

---

## 6. UI/UX-Flow (einfache Sprache, Zielgruppe Jugendliche)

1. **Startbildschirm „Meine Sets"**: Liste aller Sets mit Name, Fragenanzahl, Sammlung-Badge. Buttons: „📄 Neue Datei laden", „▶ Beispielfragen".
2. **Set-Detail**: Fragenanzahl, Kategorien-Chips, Buttons „▶ Quiz starten“, „🗑️ Set löschen“, „📂 Sammlung zuordnen".
3. **Löschen-Dialog ( zweistufig, wie gewünscht ):**
   - Schritt 1: „Alles löschen oder nur bestimmte L-Bereiche?“ → Optionen: **„Ganzes Set löschen“** / **„Nur diese L-Bereiche löschen“**.
   - Schritt 2 (bei L-Bereichen): Checkbox-Liste der Lernstände mit Fragenanzahl im Set, z. B. „L0 (neu): 12“, „L3: 2“ → „Ausgewählte löschen“. Beispiel: „Nur die neuen Fragen (L0) löschen, bereits gut gelernte (L3+) behalten“.
   - Danach Sicherheitsfrage: „Wirklich löschen? Das kann nicht rückgängig gemacht werden.“
4. **Sammlungen:** eigene Ansicht „📂 Sammlungen“ – anlegen/benennen, Sets per Dialog zuordnen; Filter in der Setliste.
5. **Quiz & Auswertung** wie bisher (Kasten-Chips, Fortschrittsbalken, „Weiter ➜“).
6. Texte kurz, aktiv, mit Emojis („Cool, 6 von 8 richtig!“).

---

## 7. Architektur (aktuelle Best Practices)

- **MVVM**: `ViewModel` (StateFlow) + **Repository** + Room-DAOs; UI = reine Compose-Funktionen.
- **Navigation Compose** für Screens: Sets → SetDetail → Quiz → Summary.
- **Coroutines + Flow** (suspend-Funktionen im DAO, `flow` für Listen).
- **Hilt** optional – bei wachsender App; für den Anfang manuelles Dependency-Providing in `QuizApplication` reicht und bleibt lesbar.
- Paketstruktur: `data/` (Room, Repository, Parser), `ui/` (Screens, Theme, Components), `model/` (Question etc.).
- **Tests:** Parser-Unit-Tests (gültige/falsche CSV, Injection-Zeichen, Limits, bösartiges JSON mit 10 000 verschachtelten Klammern).

---

## 8. Phasenplan – lebendig, wächst mit der App (überarbeitet 2026-11-22)

Die Phasen sind **keine starren Blöcke**, sondern wachsende Abschnitte. Regeln fürs Mitwachsen:

- Jede Phase trägt ihren Status in der Überschrift: ✅ fertig · 🔄 läuft · ⬜ offen.
- Neues Feature / neue Idee → als Unterpunkt in die passende Phase aufnehmen (oder neue Phase anhängen) –
  nie stillschweigend weglassen. Ideen-Vorrat: Feature-Ideen in `AGENTS.md` + Nutzerwünsche.
- `[x]` nur für klar abgeschlossene, geprüfte Einheiten (Build + Tests grün, Doku aktualisiert).
- Vor Arbeiten Plan lesen, danach aktualisieren (bestehende Regel).

- [x] **Phase 0 – ✅ Plan** (dieses Dokument)
- [x] **Phase 1 – ✅ Dependencies & Datenmodell:** Room 2.8.5 + DataStore 1.3.0 + **Navigation3 1.2.2 (type-safe)** + **Hilt 2.60.1** + KSP; Entities (`QuestionSetEntity`, `QuestionEntity`, `LevelStateEntity`, `CollectionEntity`)/DAO/`QuizDatabase`/`QuizRepository`/`QuizModule`/`QuizApplication` in `data/`; GPL-3.0 (`LICENSE`) + `CREDITS.md`
- [x] **Phase 2 – ✅ Parser härten:** `data/QuestionParser.kt` (Limits, Formel-Injection-Schutz, `ParseResult`), eigener `SimpleJson` mit Tiefenlimit, Parser-Tests grün
- [x] **Phase 3 – ✅ Repository + ViewModels:** `QuizRepository.importText` (CSV/Markdown/JSON, UUIDs, Duplikat→Conflict), `LegacyMigration`, `observeSetsWithCounts`, `startRound`, `SetsViewModel`/`QuizViewModel` (StateFlow, `@IoDispatcher`), Tests grün
- [🔄] **Phase 4 – UI & Interaktion (läuft – wächst mit jedem Screen):**
  - [x] Theme/Palette (Light+Dark, ExtendedColors), FigCraft-Mockup umgefärbt, Navigation3-Screens (Setliste, Set-Detail, Quiz, Summary) + 2-stufiger Lösch-Dialog; **Labels L0..L4** überall (auch FigCraft-Mockup)
  - [x] Cleanup-Pass 2026-11-22: Komponenten in `ui/components/`, Datei-IO auf `Dispatchers.IO`, Doppel-Collector + toter Code entfernt (Details `docs/JOURNAL.md`)
  - [x] Navigation3-Härtung: ViewModel + SaveableState pro NavEntry (`rememberViewModelStoreNavEntryDecorator` / `rememberSaveableStateHolderNavEntryDecorator`)
  - [x] Sammlungen-UI: eigener Screen (anlegen/löschen), Zuordnen-Dialog im Set-Detail, Filter-Chips in der Setliste
  - [x] Konflikt-Dialog beim Re-Import: Ersetzen / Ergänzen / Abbrechen (Duplikate per Fragetext überspringen)
  - [x] **Statistik messen & visualisieren (Nutzer-Idee 2026-11-22, umgesetzt 2026-11-27):** Antwortzeit pro
    Antwort + Richtigkeitsquote. Daten: `level_states` um `correctCount` + `totalAnswerTimeMs` (Room v2,
    `MIGRATION_1_2`, Schema in `app/schemas/...QuizDatabase/2.json`). Messung: Uhr per DI (`QuizModule.provideClock`),
    QuizViewModel misst „Frage angezeigt → getippt". UI: `StatistikCard` im Set-Detail (Quote-Balken mit
    Semantik + Ø Zeit), Summary zeigt Runden-Quote + Ø Zeit (`Summary.avgAnswerMs`). Tests: Stats + Uhr.
  - [x] Menü/Settings-Screen (2026-11-27): ⋮-Overflow in der TopBar der Setliste → `SettingsScreen`
    mit Dark Mode (System/Hell/Dunkel, persistiert im DataStore via `SettingsRepository`, Theme reagiert
    sofort – MainActivity liest den Flow) + Sammlungen + Über & Lizenz (GPL-3.0, Offline-Hinweis)
  - [x] **Breadcrumbs (User-Wunsch 2026-11-27):** Leiste oben (wie Browser-Adressleiste) zeigt den Pfad
    aus dem Nav3-Backstack („Meine Sets › Mathe LaTeX › Quiz“), Einträge klickbar → springt zurück;
    Set-/Sammlungsname wandern in die NavKeys. `ui/components/BreadcrumbBar.kt` + Test. Emulator-verifiziert.
  - [x] Menü/Settings zeigt **Version + Build-Nr.** direkt sichtbar („Version 1.0 · Build 1“, aus PackageInfo)
  - [🔄] Emulator-Test (run-and-see, 2026-11-27): AVD `Medium_Phone_API_35` läuft; Screens verifiziert
    (Breadcrumb, Mathe-Formeln, Statistik, Konflikt-Dialog); Screenshots in `../test-v1-figcraft/screenshots/2026-11-27-emulator/`
  - [x] **LaTeX-Formeln anzeigen – REPARATUR (Nutzer-Meldung 2026-11-27, gefixt):** KaTeX/WebView funktionierte
    nicht → eigener **Compose-Math-Renderer** in `ui/components/MathLatex.kt` (Parser, Teilmenge: `\frac`,
    `\sqrt[n]`, `^`/`_`, griechische Buchstaben/Operatoren → Unicode, Depth-Limit gegen bösartige `$…$`,
    Fallback Klartext) + `MathText.kt` (rendert `$…$`-Segmente inline, sonst normales Text).
    Eingebunden in QuizScreen (Frage + Optionen). 8 Parser-Tests + Emulator-Verifikation
    („Was ist 45 ÷ 9 + 2?“). **Darstellung 2026-11-27 (User):** Brüche einzeilig `Zähler/Nenner`
    (gestapelt war in 56-dp-Buttons abgeschnitten), `\times` → `·` (Punkt, deutsch). Verifiziert:
    „Was ist 1/2 · 10?“ – 37/37 Tests grün.
  - [x] Adaptive Layouts (2026-11-27): zentral in `QuizNavHost` – Content `widthIn(max = 600.dp)`, zentriert
    (nie gestreckt); Emulator-verifiziert bei 1600 dp Breite (Screenshot `31_tablet_zentriert.png`).
  - [x] Master-Detail zweispaltig ab 840 dp (2026-11-27): eigene `ListDetailScene`/`ListDetailSceneStrategy`
    (adaptiert aus nav3-recipes, Apache-2.0, CREDITS) – SetsList links (40 %), SetDetail rechts (60 %),
    Detail-Placeholder „Set links wählen“, Zurück-Button im Detail-Pane ausgeblendet. Darunter zentriert
    max 600 dp wie gehabt. ANR-Bug gefixt (Scene ohne Detail → Single-Pane). Emulator-Override (wm size)
    unzuverlässig → finales visuelles Check auf echtem Tablet/Gerät offen.
  - [x] Previews (2026-11-27): alle Komponenten in `ui/components/` mit @Preview hell/dunkel/`fontScale=1.5f`
    (AppButtons, LevelChips, StatistikCard, MathText, QuizTopAppBar, BreadcrumbBar). Screens brauchen Hilt-VM
    → bewusst nur Komponenten-Previews.
  - [x] Import-Vorschau vor dem Speichern (2026-11-27): Dialog mit editierbarem Set-Namen, Fragenliste,
    Warnungen – Speichern erst nach „Importieren“. „Text einfügen" (Markdown-Tasklist/CSV, 2026-11-27):
    eigener Parserzweig `## Frage` + `- [x]`/`- [ ]`, Vorschau greift auch hier. Emulator verifiziert.
  - [x] Tägliche Erinnerung (2026-11-28): lokale Notification 18 Uhr, Settings-Toggle + POST_NOTIFICATIONS
    (runtime), AlarmManager/Receiver, Re-Schedule nach Boot. Test: nextReminderMillis.
  - [x] **Flow/Streak (2026-11-27):** „Heute lernen"-Direkteinstieg + 🔥 Streak auf Start-Screen +
    Button-Press-Animation. Anti-Farming: Streak zählt nur bei Fragen unter L4; Set-Detail zeigt
    „alle L4 → zählt nicht mehr zum Streak“. Tests: 54/54 grün.
  - [x] **Transfer aufs andere Gerät (Stufenplan):** Stufe 0 (Datei-Share) + Stufe 1 (QR) fertig; Stufe 2 (LAN) verworfen.
    - [x] **Stufe 0 – fertig:** Export als CSV/MD-Datei via ShareSheet → Quick Share (Nearby Share), WhatsApp,
      E-Mail … erscheint automatisch im System-ShareSheet, **keine Permissions nötig**; Empfänger lädt per SAF
      oder „Text einfügen“. Nearby Connections API (play-services-nearby) ist proprietär → gegen GPL-Regel, nein.
    - [x] **Stufe 1 – QR-Code-Transfer (2026-11-27, fertig):** lokal, offline, zxing-core + CameraX (Apache-2.0).
      Protokoll `data/QrTransfer.kt`: deflate + hex, `LZQ1:` (1 Code) oder `LZQ2:i/n:` (Sequenz, ~550 B/Code).
      Set-Detail zeigt **„Als QR teilbar: N Code(s)“** (User-Wunsch). QrShowScreen (auto-advance 2 s),
      QrScanScreen (CameraX + CAMERA-Runtime-Permission) mit Assembler („3/12 gescannt“) → Import-Vorschau.
      4 Protokoll-Tests (Roundtrip single/multi, Reihenfolge, Duplikate) – 50/50 Tests grün.
    - [❌] **Stufe 2 – Mini-LAN-Transfer: verworfen (User-Entscheidung 2026-11-27).** Hotspot/WLAN braucht
      NEARBY_WIFI_DEVICES/ACCESS_FINE_LOCATION (dangerous permissions) – Play-policy-kritisch bei Minderjährigen
      und sowieso experimentell → nicht bauen. Große Sets laufen über Stufe 0 (Datei) oder extern LocalSend.
    - [x] Extern empfehlen (im Handbuch, 2026-11-27): **LocalSend** (Apache-2.0, offline LAN-Transfer-App) für
      große Dateien – statt eigenem LAN-Server.
  - [x] Set exportieren/teilen (2026-11-27): `data/SetExporter.kt` (CSV roundtrip-sicher zum Parser + Markdown-Tasklist),
    `SetDetailViewModel.exportSet` schreibt nach `cacheDir/export/`, Teilen als Datei via FileProvider + ShareSheet
    (Manifest-Provider + `res/xml/file_paths.xml`). 3 Exporter-Tests (CSV-Roundtrip, Escaping, Markdown) – 41/41 Tests grün.
- [x] **Phase 5 – ✅ Sicherheit & Release (2026-11-27):** R8 `minifyEnabled`+`shrinkResources` + `proguard-rules.pro` (Keep: Entities, NavKeys, Serializer); Signing über `keystore.properties` (gitignored, Keystore außerhalb Repo) → signiertes APK/AAB; Backup-Regeln (allowBackup + backup_rules) ✓; App-Name „QuizBit" ✓; CAMERA-Permission nur für QR-Scan. **Release verifiziert:** signierte `app-release.apk` (2,5 MB) + `app-release.aab` (5,4 MB) gebaut, auf Emulator crashfrei (Import→Quiz→Feedback ✓). Parser-Sicherheit (Limits, BOM, Injection, JSON-Depth) per Unit-Tests. **Gates:** CI `ci.yml` (debug: tests+lint+detekt; + `bundleRelease` unsigned) + `security.yml` (OSV → **0 CVEs in 164 Deps**; dependency-check nur mit NVD_API_KEY) + Dependency Verification (sha256, ~1200 Komponenten)
- [ ] **Später / Verbesserungs-Parkplatz (User 2026-11-28: „merken für später"):**
  - Parser-/VM-Fehlermeldungen lokalisieren: strukturierte `UserMessage(resId, args)` statt Strings im Parser
    (Tests assertieren dann resIds); ViewModels bekommen `@ApplicationContext` für `getString(...)`
  - Fuzzy-Bewertung nur für **numerische** Antworten (normalisiert „56“ = „56.0“); Freitext bleibt Selbst-Check
  - ✅ **Selbst-Check-Modus (2026-11-28):** eigener Quiz-Modus (`Quiz.selfCheck`): Optionen erst nach
    „Antwort aufdecken“ sichtbar, dann Selbst-Bewertung Richtig/Fast/Falsch. „Fast“ zählt fürs Level (+1),
    wird aber getrennt als `fastCount` gezählt und auf der Summary shown. 2 VM-Tests.
  - ✅ **Share-Card als Bild (2026-11-28):** `ui/ShareCardRenderer.kt` rendert Ergebnis-Karte (Canvas, kein
    Compose, sprachneutral: Score als Zahl, Brand-Text, 🔥 Streak) nach `cacheDir/share/`, Teilen via
    FileProvider (neuer `share`-Pfad in file_paths.xml) + ShareSheet. Summary-Button „Als Bild teilen“.
  - ✅ **Themen-Filter (2026-11-28):** `thema`-Chips in der Level-Ansicht (DAO `observeThemasOfSet` +
    gefilterte `getQuestionsInLevel(setId, level, thema)`), „Alle Themen“ + Chips pro Thema.
  - ✅ **Badges (2026-11-28):** `ui/Badge.kt` – 5 Badges (Erstes Set, 7-Tage-Streak, 100 Antworten,
    Set gemeistert, Sammler), rein abgeleitet aus globalen Stats (DAO `observeTotalAnswered` /
    `observeMasteredSetCount` + Streak), nix gespeichert → kann nicht desyncen. Anzeige in Settings als Chips
    (verdient = volle Farbe, locked = gedimmt). 4 Badge-Tests.
  - ✅ **i18n-Fix (2026-11-28):** Platzhalter-Strings waren `{name}` (Compose-only) → jetzt Android-korrekt
    `%1$s`-positional (inkl. `%%`-Escaping), damit `getString`/`stringResource`/`.format()` überall passen;
    Lint StringFormat* jetzt clean. 283 Keys in de/en/uk.
  - ✅ **Verbreitung (2026-11-28):** Settings „Teilen & Links“ (Repo/Wiki kopieren, App weiterempfehlen via
    ShareSheet, Link als QR); ✅ Share-Card trägt jetzt den App-Link unten; ✅ QR im Über-Dialog;
    ✅ **Home-Screen-Widget** (`ui/widget/`, RemoteViews, kein neue Dependency): fällige Fragen (L0–L1, alle Sets)
    + Streak, Tap öffnet App; aktualisiert bei App-Start (MainActivity.onResume) + 30-min-Refresh + Broadcast.
  - [x] **v0.5.0 Early Release ✅ (2026-11-28):** GitHub Release https://github.com/nedab/quizbit/releases/tag/v0.5.0 (v0.9.0-Tag zurückgezogen – User: v1 soll präsentierfähig bedeuten)
    mit signierter APK (apksigner verify OK, CN=nedab) + Alpha-Hinweis in Release-Notes UND im Über-Dialog der App
    („Frühe Version – Nutzung auf eigene Gefahr“). versionName 0.5.0; v1.0.0 = präsentierfähig/stabil.
    Security-Audit vorher: keine Secrets im Repo, 2 optionale Permissions, R8, Dependency Verification, 72/72 Tests.
  - [ ] Wiki-Push (nach erstem Web-Edit; Wiki-Staging deutsch) – F-Droid ist gestrichen (User 2026-11-29: Pause heißt Pause, nicht abarbeiten)
  - [x] **Security-Audit + Härtung (2026-11-28, v0.5.1):** `docs/security-audit.md` – Import-Pfad voll abgedeckt
    (SAF, Größen-/Zeilen-/Feld-/Options-Limits, CSV-Injection, JSON-Tiefe 64, BOM, IO-Dispatcher). NEU: QR-Assembler-Caps
    (Chunk 4.096 hex, Sequenz ≤ 512, Inflate-Cap 8 MB gegen Zip-Bomb) + Editor-Feld-Caps + 2 Tests. Kein WebView/JS/SQL-Injection/
    Path-Traversal/Deep-Link-Einfallstor. 75/75 Tests.
  - [x] **Popup-Größen (2026-11-29, lokal):** lange Dialog-Inhalte (CSV-Hilfe, Import-Vorschau, Beispielfragen,
    Paste) in `DialogBody` (scrollbar + max 440 dp) – sicher bei großer Systemschrift. Snackbar-Dauern (Konflikt zu
    kurz) noch offen.
  - [x] **Editor-Hinweis + Shuffle (2026-11-28):** Set-Editor zeigt „Kreis antippen = richtige Antwort“;
    Quiz mischt die Optionen pro Runde (`Question.shuffled`, correctIndex remapped, 1 Test); Editor: „Frage
    hinzufügen“ gepinnt unten + imePadding (Tastatur schiebt Feld frei).
  - [x] **Homescreen aufgeräumt (2026-11-28):** „Beispielfragen laden“ + „Text einfügen“ ins ⋮-Overflow-Menü verschoben
    (mit Icons) → mehr Platz für die Set-Liste auf dem Start.
  - [x] **Große Titel-Header entfernt (2026-11-28):** überall kompakte TopAppBar (App-Name klein in der Bar) –
    spart Platz auf Home + Set-Detail (User: „wer die App öffnet, kennt den Namen“).
  - [x] **Homescreen-Karussell (2026-11-29, lokal):** Sets als swipable Kacheln (HorizontalPager + Dots) statt langer
    Liste; TopBar-Titel klein (titleMedium); Quiz-Titel enthält Set-Namen („Quiz – Allgemeinwissen“).
  - [x] **Online-Sets (2026-11-28, v0.5.2):** Menü „🌐 Fragen-Sets online laden“ – erst nach ausdrücklicher
    Zustimmung (DataStore), lädt `index.json` + CSVs von github.com/nedab/quizbit-sets (eigenes Community-Repo,
    Kategorien als Ordner, in der App gruppiert begehbar, mit Fragen- + QR-Anzahl pro Set). INTERNET-Permission,
    Timeouts + Size-Caps, Path-Safety im Parser, 3 Tests. Separates Repo verlinkt (READMEs + Repo-Metadata).
  - [x] **Rundengröße wählbar (2026-11-28):** 5/10/20 Fragen als Segment-Chips in Settings (Shading = aktiv),
    persistiert; `startRound(size)` + Rotation füllt kleine Sets auf Rundengröße (2 Tests).
  - [x] **Design (2026-11-29, lokal):** Level-Chips als vertikale Balken (Höhe ∝ Anzahl); Share-Card mit Selfie-Rahmen.
  - [x] **BUG Rundenende (User 2026-11-29):** „Zur Auswertung“ nach letzter Frage – Logik per Test abgesichert
    (endet exakt nach letzter Frage, Doppel-Tap schadet nicht via `finished`-Guard).
  - [x] **BUG Online-Import-Crash** gefixt (Separator-Bug, siehe oben).
  - [x] **BUG Online-Import-Crash (2026-11-29 gefixt):** Separator-Bug (Set-Name mit „:“) + Liste lädt nach Import neu.
  - [x] **Import resistenter (2026-11-28):** Binary (NUL/�-Anteil) + HTML/SVG/XML/Doctype werden vor dem Parsen
    mit Klartext-Fehler abgelehnt + Test. Crash beim Online-Set-Import gefixt (Set-Name mit „:“ splittete den
    Result-String → NumberFormatException; jetzt \n-Separator + Liste lädt nach Import neu).
  - [x] **Icons an Standards (2026-11-28):** Bearbeiten = Stift (ic_pencil), Zurück = Pfeil (ic_arrow_left).
  - [x] **Editor vereinfacht (2026-11-28):** keine Radio-Buttons mehr – erste Option (A ✓) ist die Lösung,
    Optionen werden im Quiz eh gemischt. Share-Card neu: immer hell, weiße Karte, großer Pokal, Score, Streak, Badges, Link.
  - [x] **Gäste + Arcade-Rangliste (2026-11-29, lokal, ungepusht):** Room v4 (`profiles` + `round_scores`),
    Menü „Gäste & Rangliste“ (hinzufügen/umschalten/löschen mit Confirm), Rangliste mit 🥇🥈🥉 + Punkten/Runden,
    Punkte pro Runde = **Genauigkeit % (0–100, setgrößen-unabhängig) + Zeitbonus (0–20, schneller = mehr)**
    (`roundScore`, 3 Tests) – eine Rangliste für ALLE Sets. Rangliste zeigt Punkte, Runden, beste Quote. Titel in der TopBar jetzt klein (titleMedium) – Home bleibt schlank.
  - [x] **„Mehr Fragen …“-Screen (2026-11-29, lokal, ungepusht):** eigener Screen (Quellen → Kategorien → Sets →
    Download), unsere GitHub-Quelle + eigene raw-GitHub-Quellen (URL validiert, DataStore, entfernbar),
    Zustimmung vor erstem Laden. **Geordnetes Nachladen** ganzer Quellen mit Fortschritt („3/8“); einzelner Download
    pro Set bleibt möglich (Browse!). Set-Liste zeigt jetzt „N Sets“ + pro Set „de · 10 Fragen · QR: n“ (QR-Anzahl als
    Anzeige, Bugfix: breiter Button hatte den Namen buchstabenweise umgebrochen → IconButton). quizbit-sets: 37 Sets in
    12 Kategorien – AFu N/E je 20 Fragen, Sets sollen ≥10, ideal 20–30 Fragen haben. 2026-11-29: 43 Sets, Unterkategorien
    (sprachen/englisch, sprachen/franzoesisch, hobbys mit 6 Sets: Fußball/Gaming/Musik/Kochen/Autos/Reisen), CONTRIBUTING.md
    mit Anleitung „Sets teilen“ (ich pflege das Repo). App zeigt Unterkategorie als Label. Set-Namen ohne Sprachpräfix.
    2026-11-29: 57 Sets – NEU: 7 Berufsschule (Landmaschinen, Erzieher:in, Kfz, Dachdecker, Zimmermann, Koch, GaLaBau;
    je 20 Fragen), Babysitten (Mini-Job ab 13), Schiri-Regelkunde, Bienen/Umwelt, einheimische Tiere/Pflanzen,
    Programmier-Grundlagen, Linux, DSGVO.
    Level-Chips jetzt vertikale Balken (Höhe ∝ Fragenanzahl). Share-Card mit optionalem Selfie im Rahmen.
  - [x] **Bug-Report (2026-11-29, lokal):** Über-Dialog → GitHub-Issues-Link + kopierbare Vorlage (nie mailto).
  - [x] **App-Icon beim Teilen (2026-11-29):** Share-Card zeichnet jetzt das App-Icon (ic_launcher) statt Pokal.
    - [ ] **Repo-Avatar/Social-Preview:** nur per Web-UI möglich (API 404): Repo → Settings → Avatar hochladen
      (`docs/assets/icon-1024.png`) + Social Preview (`docs/assets/og-image.png`). Vorbereitet, UI-Schritt für dich.
  - [x] **Suche im Repo-Browser (2026-11-29, lokal):** „Mehr Fragen …“ hat Suchfeld (filtert Name/Sprache/Kategorie über alle Sets
    der Quelle, flache Trefferliste). Level-Balken im Quiz jetzt kompakt (36 dp), damit „Weiter“ ohne Scrollen sichtbar bleibt.
  - [x] **Suche eigene Sets + Karussell begrenzt (2026-11-29, lokal):** „Alle Sets ansehen“ hat Suchfeld (Name/Sammlung);
    Home-Karussell zeigt nur Top 5 (zuletzt genutzt zuerst), Rest über Übersicht.
  - [x] **Menü umsortiert (2026-11-29, lokal):** häufig genutzt oben – Mehr Fragen …, Gäste & Rangliste, CSV-Vorlage, Teilen & Links;
    Design unten (Darstellung, Farbe, Rundengröße, Erinnerung, Badges, Über, Version).
  - [x] **Lokale Optimierungen (2026-11-29, lokal, ungepusht):** Statistik-Screen (Antworten-pro-Tag-Balken via Canvas,
    global + pro Gast aus round_scores, 2 Tests); „Fehler wiederholen“ pro Set (lastCorrect=false); Rundengröße um 3 Fragen;
    Quiz-Timer (⏱ Anzeige); **Backup ALLER Sets als ZIP** (Teilen & Links → ShareSheet) + ZIP-Import (SAF, alle Einträge durch
    gehärteten Parser, Duplikate gezählt); Teilwertung beim Abbruch („Beenden & werten“, Test: Abbruch ohne Wertung);
    Runden-Pause/Fortsetzen über Tage (DataStore, Wertung nur bei Abschluss); Download-Icon Pfeil ↓; Menü umsortiert.
  - [x] **Sets Fairness (2026-11-29, sets-repo gepusht):** 38 % der Fragen hatten „längste = richtig“-Bias (DSGVO 10/10 erratbar).
    Alle 67 Sets per Skript fair gemacht (Distraktoren = echte gleichlange Alternativen + Shuffle); `check_fairness.py` als CI-Gate
    + Regel in CONTRIBUTING. App: Statistik jetzt **Liniendiagramm** (eine Linie pro Gast, eigene Farben, Achsen beschriftet);
    Tablet zweispaltig ab 700 dp (Breite voll genutzt).
  - [x] **Icon & Tablet (2026-11-29, lokal):** Download-Symbol = Tabler „download“ (Pfeil in Ablage) mit abgehobenem Kreis-Hintergrund
    (primaryContainer) in der Set-Liste; Tablet-Hochformat nutzt volle Breite bis 700 dp (statt hart bei 600 gedeckelt).
  - [x] **Stand-Datum + Editor-Löschen (2026-11-29, lokal):** „Mehr Fragen …“ zeigt pro Quelle den Index-Stand (HTTP Last-Modified,
    lokal gecacht: „Stand: 29.11.2026 16:51“); Set-Editor hat Löschen-Button (mit Confirm) direkt in der TopBar.
    Sets-Repo: ALLE 67 Sets jetzt im Schema `thema__qN__vV__level.csv` (Fairness-geänderte = v2), gepusht `3138bbc`.
  - [x] **Sprache als Oberkategorie + Set-Detailansicht (2026-11-29, lokal):** „Mehr Fragen …“ hat Sprach-Chips oben (ALLE/DE/EN/…),
    Filter wirkt auf Kategorien + Suche; Info-Icon pro Set → Detail-Dialog (Name, Sprache, Kategorie, Fragen, QR, **Version, Niveau**, Datei –
    lesbar aus dem Namensschema). Namensschema in README(sets), CONTRIBUTING + Handbuch (de/en) dokumentiert.
  - [x] **Beispiel-Sets auf Schema (2026-11-29, lokal):** assets/beispiele/* jetzt `thema__qN__v1__niveau.csv`, Namen ohne
    Sprachpräfix, Fairness-Shuffle; SampleSets.kt + QR-Tests aktualisiert. 94/94 grün.
  - [x] **Ergebnis-Teilen vereinfacht (2026-11-29, lokal):** kein PNG/Selfie mehr (war buggy) – nur Text-Share mit 🏆-Icon,
    Punkten, Prozent + **Zeitstempel (Datum+Uhrzeit) als Authentizitäts-Beweis**. ShareCardRenderer entfernt (toter Code).
  - [x] **Manuelle Update-Prüfung (2026-11-29, lokal):** Menü unten bei Version: „🔄 Nach Updates suchen“ – nur auf Knopfdruck
    (nie automatisch), vergleicht versionName mit neuestem GitHub-Release-Tag, zeigt Ergebnis + Release-Link. Online-Zustimmung nötig.
  - [x] **Weiterempfehlen mit Icon (2026-11-29, lokal):** teilt das App-Icon als PNG + Text mit Link darunter (nicht nur Link).
    Breadcrumb rutscht nicht mehr unter die Statusleiste (statusBarsPadding, User-Bug 2026-11-29).
  - [x] **Optimierungen 2026-11-30 (lokal):** Statistik-Legende klar (Farben+Name unter dem Chart); Score-Share als ad-hoc Bild (Trophy,
    Punkte, %, Zeitstempel); Factory-Reset „Alle Daten löschen“ (2-stufig); Fragenreihenfolge pro Runde voll gemischt; aktiver Gast in
    Breadcrumb sichtbar (👤 Name) + Default-Gast „Du“ + Umbenennen; Rangliste als Retro-Bild teilbar; Update-Check ohne Consent
    (Bugfix: Consent führte zur Sets-Ansicht); CSV-Hilfe mit Namensschema; Sprach-Reihenfolge de/en/fr/uk zuerst; Beschreibungen
    (GitHub + Handbuch de/en/uk + Über-Dialog) nennen Karteikasten + eigene Fragen auch mit KI. Sets-Repo: 77 Sets inkl. 8 Musik-Quiz
    (70er–2000er, DE+EN, je 50+ Fragen) + 2 Französisch-Sets – alles schema-konform + Fairness-CI.
  - 🔁 **Session-Start-Regel (User 2026-11-28):** zuerst `gh issue list` + `gh pr list` checken & melden;
    **Issue-Fixes vor Optimierung/Features**.
  - Dependabot-PRs mergen, sobald CI grün
  - Tablet-Zweispaltig auf **echtem Gerät** visuell checken (Emulator-AVD klappt nicht zuverlässig)
  - Web-Port (Smartboard) liegt auf Eis – `docs/web-port.md`
  - Anki-Import (.apkg/.txt) optional später; Audio-Fragen via SoundCraft später

- [ ] **F-Droid-Vertrieb vorbereiten (User 2026-11-28; Kommentar: „Play Store kostet Geld“ – 25 $ einmalig,
  F-Droid gratis).** Unterlagen: `fdroid/metadata/com.nedab.quizbit.yml` + `docs/f-droid.md`. App bewusst
  **wenig Rechte** (Vertrauen!): nur CAMERA (QR-Scan, runtime, optional) + POST_NOTIFICATIONS (Erinnerung,
  runtime, default aus) – Begründung in docs/play-console.md.
- [ ] **v1.0.0 Release:** GitHub Release mit signierter APK (`gh release create v1.0.0 ...`, siehe docs/f-droid.md)
  + F-Droid einreichen + Wiki-Seiten pushen (Repo public, Wiki enabled; .wiki.git erst nach erstem Web-Edit,
  Seiten bereit in ../tmp/wiki-staging/)
- [~] **Phase 6 – 🔄 Build, Verify & Doku:** Release-APK auf Emulator crashfrei ✅ (Phase 5). Doku: README/handbuch.md aktualisiert ✅, `docs/handbuch.tex` (lualatex ok, PDF via CI) ✅, Dokka `:app:dokkaGenerateModuleHtml` ✅, Wiki-Staging `../tmp/wiki-staging/` ✅ (Push nach Wiki-Aktivierung + OK). Offen: Dokka in CI, Wiki-Push, Play-Console (Data-Safety CAMERA, Rating, Privacy-URL)

---

## 9. Git-Workflow (abgesprochen 2026-11-21)

- **Lokale Commits jederzeit OK** (lokale Sicherung).
- **Push nach GitHub nur in größeren Abständen / bei Meilensteinen** (z. B. abgeschlossene Phase), nicht nach jedem kleinen Commit – nicht approved: Push pro Mini-Änderung belastet die Server unnötig.
- Vor einem Push kurz abstimmen: „Push jetzt oder lokal lassen?“

## 10. Offene Entscheidungen (Defaults gesetzt, easily änderbar)

1. Löschen löscht Kasten-Fortschritt mit → **Default: ja** (Cascade).
2. Re-Import eines vorhandenen Sets → **Default: Dialog „Ersetzen / Ergänzen / Abbrechen“**.
3. Hilt → **Default: ja, Hilt 2.60.1 via KSP** (Best-Practice-Vorgabe).
4. Sprache: Deutsch, Du-Form, einfache Sätze.
