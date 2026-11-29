# JOURNAL – Entwicklungstagebuch QuizBit

Kurze Einträge pro Arbeitssession: Was wurde entschieden & warum (nicht nur was).
Technische Fakten stehen im Code + in den Git-Commits – hier steht das „Warum".

## 2026-11-21 (Session 1)

- Projekt per ACP aus Android Studio gestartet (OpenCode als ACP-Agent), dann hier weiter.
- Speicher: **SQLite via Room** gewählt (nicht Flat-File) – relationale Daten, Kaskaden, Abfragen.
- Namen: **L-Bereiche = Level (L0..L4)**, L0 = Sammelbecken; „Leitner" wird nirgends verwendet (User-Wunsch).
- Lizenz: **GPL-3.0** für App-Code (Copyleft); Bibliotheken Apache-2.0/MIT in CREDITS.md.
- Formate: CSV Hauptformat, Markdown-Checkboxen zweites, JSON unsichtbarer Fallback.
- Sicherheit Prio 1: SAF only, Limits, Formel-Injection, JSON-Tiefenlimit, Dispatchers.IO.
- UI: M3-Expressive-Look (Indigo/Amber), MDI-Icons (Apache-2.0) als Vector-Drawables, FigCraft-Mockup V3.
- Zweistufiger Lösch-Dialog (ganzes Set vs. L-Bereiche); max. 3 Optionen; stabiles Layout (feste Höhen, 12 dp Abstand).
- Feedback-Tönung grün/rot mit Fade 300 ms (a11y-safe, Text/Icon tragen Bedeutung).
- LaTeX-Mathe: KaTeX (MIT) gebündelt, sandboxed WebView, nur bei `$…$` (geplant Phase 5).
- Zwei Git-Repos: test-v1 (Code) + test-v1-figcraft (Design); Push nur bei Meilensteinen (User-Wunsch).
- Skills-first-Regel + „vor Installation fragen"; Compose Kit (MIT) installiert.
- Doku-Strategie: siehe AGENTS.md „Dokumentation".
- Phasen: 0–3 erledigt; Phase 4 (Navigation3-Screens) gebaut, 18/18 Tests grün.
- Doku: Handbuch `docs/handbuch.md` (de, einfach), Wiki-Staging lokal in /tmp/opencode/wiki-staging
  (Push erst nach Wiki-Aktivierung in den Repo-Settings + OK). LaTeX-Handbuch als docs/*.tex geplant.
- Emulator-Lauf-Test: AVD heißt `Medium_Phone_API_35` (nicht Medium_Phone).

## Session-Ende 2026-11-21 (Wiederaufnahme morgen)

- Alles gepusht: `nedab/quizbit` main = aktuell (0 unpushed). Design-Repo `test-v1-figcraft` lokal committet (kein Remote – bei Bedarf morgen `gh repo create` + push mit OK).
- Läuft gerade: FigCraft-App (Port 9886), Emulator `Medium_Phone_API_35` mit installierter App (läuft, crashfrei), Android Studio mit test-v1, Craft-Apps idle auf 9877/9880/9883/9885/9887. Vor `exit` alles schließen/stoppen (`./stop-figcraft.sh`, `/stuff/opencode/stop-all.sh`, adb emu kill).
- Wiki: Staging in /tmp/opencode/wiki-staging, Push erst nach Wiki-Aktivierung + OK.
- Nächste Schritte (Phase 5/6): CSV-BOM-Bug fixen (siehe Offene Bugs), KaTeX-Assets fürs LaTeX-Rendering,
  R8/Release + Play-Checkliste, Dokka/LaTeX-Handbuch, evtl. Design-Repo auf GitHub.

## 2026-11-22 (Session 2 – Code-Review & Cleanup, Auftrag des Nutzers)

- **Auftrag (verbindlich, in AGENTS.md verankert):** Code bleibt lesbar für Menschen UND andere KIs –
  kein „KI-Slob“; dokumentiert (KDoc), keine störenden Code-Doppelungen, im Zweifel Lesbarkeit vor Funktionalität.
- **Recherche:** skills.sh findet nichts Besseres für KDoc/Refactoring (gefunden: `mattpocock/skills@code-review`,
  920K Installs – Installation erst nach Rückfrage wg. Regel „vor Installation fragen“).
  Leitlinie = offizieller **Android Kotlin Style Guide**: KDoc für alle public/protected Member
  (außer wirklich selbst-erklärende), `@param`/`@return` nur bei längeren Erklärungen, Kommentare erklären das Warum.
- **Umgesetzt (Cleanup-Pass):**
  - UI-Duplikate ausgelagert nach `ui/components/`: `QuizTopAppBar`, `AppButton`/`AppOutlinedButton`, `LevelChips`.
  - Datei-IO im SAF-Callback lief auf dem Main-Thread (ANR-Risiko) → jetzt `Dispatchers.IO`; Größenfehler meldet
    jetzt „zu groß“ statt fälschlich „Datei ist leer“ (vorher toter „besser direkt:"-Kommentar).
  - Doppel-Collector beseitigt: `SetsViewModel` sammelt den Room-Flow einmalig in `init` (Room liefert Updates
    von allein); `QuizViewModel` beobachtet die Level-Verteilung über `activeSetId`-StateFlow mit `collectLatest`.
  - Doppelter DB-Pfad entfernt: `QuizDatabase.get()`-Singleton war ungenutzt – nur noch Hilt (`QuizModule`).
  - Toter Code entfernt: ungenutzter `Question`-Import im Parser, ungenutzte DAO-/Repository-Methoden
    (Sammlungs-API bleibt für Phase 4), Android-Studio-Template-Tests (`ExampleUnitTest`/`ExampleInstrumentedTest`).
  - `Question` vom Root-Paket nach `model/` verschoben (Pakete data/ui/model laut Architektur).
  - Vollqualifizierte Namen inline (`androidx.compose.material3.Button`) durch Imports ersetzt; Type.kt-Template-Rest aufgeräumt.
- **Befund für Phase 4:** Konflikt-Dialog „Ersetzen“ war funktionslos (Button tat nichts) → jetzt ehrlicher Hinweis;
  der volle Dialog (Ersetzen/Ergänzen/Abbrechen) folgt in Phase 4 wie geplant.
- **Offen:** CSV-BOM-Bug (siehe unten) weiterhin zu fixen in Phase 5.

## 2026-11-22 (Session 2, später – Phase 4 gestartet)

- **Phasenplan „mitwachsend" umgeschrieben** (speicher-design.md §8): Phasen sind wachsende Abschnitte mit
  Status (✅/🔄/⬜) und Unterpunkt-Liste; neue Ideen landen in der passenden Phase – nie stillschweigend weg.
- **Phase 4 begonnen:**
  - Navigation3 gehärtet: `rememberViewModelStoreNavEntryDecorator` + `rememberSaveableStateHolderNavEntryDecorator`
    (offizieller Nav3-Standard, developer.android.com) – jeder Screen bekommt eigenen ViewModel + SaveableState;
    „Nochmal üben" startet jetzt eine frische Runde statt den alten ViewModel zu teilen.
  - **Sammlungen-UI komplett:** `CollectionsScreen` (anlegen/löschen mit Sicherheitsabfrage), Zuordnen-Dialog
    im Set-Detail (Radio: keine/eine Sammlung), Filter-Chips in der Setliste (NavKey `SetsList(collectionId)`),
    📂-Action in der TopBar. DB: `CollectionWithCount`, `deleteCollectionCascade` (Sets bleiben erhalten,
    collectionId → null – kein Dangling-Verweis).
  - **Konflikt-Dialog funktionsfähig:** Ersetzen (altes Set löschen + neu importieren), Ergänzen (nur neue
    Fragen anhängen; Duplikate per Fragetext werden übersprungen + als Warnung gemeldet), Abbrechen.
    Repo: `replaceSet`/`appendToSet`; DAO: `appendQuestionsToSet` (atomar).
  - Tests: +3 Repository (append/replace), +1 CollectionsViewModel, +1 Sammlungs-Filter-Test.
- Nächste Phase-4-Punkte (wachsen mit): Menü/Settings-Screen (⋮), adaptive Layouts (WindowSizeClass),
  Previews (Light/Dark/1.5x), Import-Vorschau, „Text einfügen".

## 2026-11-27 (Session 3 – Phase 4: Statistik Antwortzeit + Richtigkeitsquote)

- **Nutzer-Idee umgesetzt:** Antwortzeit pro Antwort + Richtigkeitsquote werden gemessen und angezeigt.
- Daten: `level_states` um `correctCount` + `totalAnswerTimeMs` erweitert → **Room v2** mit `MIGRATION_1_2`
  (ALTER TABLE; Schema exportiert nach `app/schemas/com.example.android_app_test_v1.data.QuizDatabase/2.json`),
  Hilt baut DB mit `.addMigrations(...)`.
- Messung: Uhr per DI injizierbar (`QuizModule.provideClock` = `SystemClock::elapsedRealtime`) – in Tests
  feste Uhr, dadurch deterministische Antwortzeit-Tests. QuizViewModel misst „Frage angezeigt → getippt".
- Anzeige: `StatistikCard` im Set-Detail (Antworten, Richtig-Quote als Balken mit TalkBack-Semantik, Ø Zeit);
  Summary zeigt Runden-Quote + Ø Antwortzeit (NavKey `Summary.avgAnswerMs`).
- DAO: `recordAnswer` pflegt Level + Statistik-Zähler in einem UPDATE; `observeSetStats` (SUM über das Set).
- Tests: 26/26 grün (neu: `QuizRepositoryStatsTest` 2×, `QuizViewModelTest` 2× mit fester Uhr).
- **Menü/Settings-Screen (2026-11-27):** ⋮-Overflow in der TopBar der Setliste → `SettingsScreen`.
  Dark Mode (System/Hell/Dunkel) liegt im **DataStore** (`SettingsRepository`, Flow) – MainActivity
  liest ihn und setzt das Theme sofort um. Dazu: Sammlungen-Verwaltung + Über & Lizenz (GPL-3.0).
  Neu: `SettingsRepository`/`SettingsViewModel`/`SettingsScreen`, NavKey `Settings`, Test 28/28 grün.
- **CSV-BOM/Opt-Bug gefixt (2026-11-27, vorgezogen aus Phase 5):** Beim Beispiel „Mathe LaTeX“ kam
  „keine Kopfzeile“ – Ursache: Kopfzeile `Opt1|Opt2|Opt3` (Parser suchte nur „option“) + UTF-8-BOM
  (U+FEFF wird von `trim()` nicht entfernt). Fix im Parser: BOM strippen + Spaltenerkennung „opt“.
  Test: BOM + `Opt1|Opt2|Opt3` → 29/29 grün.
- **Emulator-Test (run-and-see) begonnen 2026-11-27:** AVD `Medium_Phone_API_35` bootet, APK installiert,
  Start-Screen sieht gut aus (TopBar mit 📂 + ⋮, 3 Buttons). Screenshots: `../test-v1-figcraft/screenshots/2026-11-27-emulator/`.
  Offen: uiautomator-Taps treffen noch nicht zuverlässig (Skript in `/tmp/opencode/emulator-test3.sh` debuggen,
  dann kompletter Durchlauf: Import → Quiz → Summary → Statistik-Card → Dark Mode).
- **LaTeX-Rendering repariert (Nutzer-Meldung 2026-11-27):** KaTeX/WebView funktionierte nicht → eigener
  Compose-Math-Renderer (`ui/components/MathLatex.kt` + `MathText.kt`): `\frac`, `\sqrt[n]`, `^`/`_`,
  griechische/Operator-Zeichen → Unicode, Depth-Limit, Klartext-Fallback. QuizScreen nutzt MathText.
  8 Parser-Tests; **auf Emulator verifiziert**: „Was ist 45 ÷ 9 + 2?“ rendert korrekt (Screenshot in
  `../test-v1-figcraft/screenshots/2026-11-27-emulator/`). 37/37 Tests grün.
- **Sicherheitstools:** Android Lint (`./gradlew :app:lintDebug`) – **0 Errors**, nur Versions-Hinweise +
  RedundantLabel (Manifest ok: nur Launcher-Activity exported, allowBackup mit backup_rules).
  **Gradle Dependency Verification** aktiviert: `gradle/verification-metadata.xml` (sha256, 575 Komponenten)
  – kommende Builds prüfen Checksums automatisch. Optional später (nach Absprache): OWASP Dependency-Check
  (CVE-Scan) + detekt als Gradle-Plugins.
- **Mathe-Darstellung verbessert (User 2026-11-27):** Brüche sahen schlecht aus (gestapelt in 56-dp-Buttons
  abgeschnitten) → jetzt **einzeilig als Zähler/Nenner** (`\frac{1}{2}` → `1/2`); **Mal-Zeichen als Punkt `·`**
  statt `×` (deutsch üblich, `\times` → `·`). Beispiel-Set um 2 Bruch-Fragen ergänzt (22 Fragen).
  Emulator-Screenshot: „Was ist 1/2 · 10?“ (`../test-v1-figcraft/screenshots/2026-11-27-emulator/15_quiz_bruch.png`).
- **Set exportieren/teilen (2026-11-27):** `SetExporter` (CSV = eigenes Importformat, roundtrip-getestet;
  Markdown = `- [x]`/`- [ ]` Tasklist). Datei landet in `cacheDir/export/`, Teilen über FileProvider+ShareSheet
  (Provider nur für `cache-path export/` freigegeben, `exported=false`). Dialog im Set-Detail (CSV/Markdown).
  Tests: 41/41 grün (CSV-Roundtrip durch QuestionParser, Escaping, Markdown-Format).
- **Adaptive Layouts + Previews (2026-11-27):** zentral in `QuizNavHost` Content auf `widthIn(max = 600.dp)`
  zentriert (Tablet nicht gestreckt – Emulator-Screenshot bei 1600 dp Breite). Alle `ui/components/` haben
  @Preview hell/dunkel/1.5×. Master-Detail zweispaltig bleibt offenes Feature (speicher-design §8).
- **Master-Detail zweispaltig (2026-11-27):** `ui/navigation/ListDetailScene.kt` (nav3-recipes, Apache-2.0)
  – ab 840 dp Breite Liste+Detail nebeneinander (40/60), sonst wie gehabt zentriert. ANR durch Doppel-Entry
  in Scene gefixt (kein Detail → Single-Pane). Emulator wm-Override zeigt die Breite nicht zuverlässig –
  visueller Check auf echtem Gerät steht aus. Dokka in CI als eigener Job (dokkaGenerateModuleHtml).
- **Stufe 2 (Mini-LAN-Transfer) verworfen (User-Entscheidung 2026-11-27):** WLAN/Hotspot-Permissions
  (NEARBY_WIFI_DEVICES etc.) sind Play-policy-kritisch bei Minderjährigen + experimentell → nicht bauen.
  Große Sets: Stufe 0 (Datei per ShareSheet/Quick Share) oder extern **LocalSend** (Apache-2.0, im Handbuch
  empfohlen). QR (Stufe 1) bleibt für typische Sets.
- **Neue Beispiel-Sets (User 2026-11-27):** `erdkunde-nordsee.csv` + `chemie-erdoel.csv` (Hauptschule
  Niedersachsen, je 7 kurze Fragen), beide garantiert ≤ 1 QR-Code (`AssetQrSizeTest`). SetsScreen hat
  jetzt einen Beispielfragen-Dialog mit 4 Sets (alle über Import-Vorschau). 56/56 Tests grün.
- **Phase 6 (Doku) begonnen 2026-11-27:** README + `docs/handbuch.md` komplett aktualisiert (alle
  Features: Vorschau, Text einfügen, Sammlungen, QR-Transfer, Statistik/Streak, Breadcrumbs, Menü);
  LaTeX-Handbuch `docs/handbuch.tex` (lualatex kompiliert fehlerfrei → handbuch.pdf, PDF gitignored,
  CI baut später); Dokka 2.1.0 eingerichtet (`:app:dokkaGenerateModuleHtml` → app/build/dokka-module/html);
  Wiki-Staging `../tmp/wiki-staging/` (Home/Handbuch/Architektur). 54/54 Tests, lint 0 Errors.
- **Phase 5 (Sicherheit & Release) erledigt 2026-11-27:** R8/minify+shrinkResources + proguard-rules (Keep
  Entities/NavKeys/Serializer); Signing via keystore.properties (gitignored; Keystore unter
  `/stuff/opencode/android/quiz-release.jks`, außerhalb des Repos). Signierte Release-APK 2,5 MB + AAB 5,4 MB
  gebaut und auf Emulator crashfrei getestet (Vorschau→Import→Quiz→Feedback; kein FATAL in logcat).
  App-Name jetzt „QuizBit". CI baut zusätzlich unsigned AAB (bundleRelease) als Gate.
  Play-Checkliste in AGENTS.md aktualisiert (CAMERA-Permission für QR-Scan deklariert).
- **Flow-Verbesserungen + Streak mit Anti-Farming (User 2026-11-27):** Start-Screen hat „▶ Heute lernen:
  {Set}“ (1 Klick ins Quiz) + Streak-Anzeige („🔥 n Tage in Folge“ / „heute schon gelernt ✅“), Buttons drücken
  sich sanft ein (Scale 0.97). Streak zählt nur, wenn die Frage **nicht schon L4** war (`markStudied(learnedSomething)`)
  – sonst könnte man ein fertiges Set täglich farmen. Sichtbar im Set-Detail: „✅ Alle Fragen sitzen (L4) –
  zählt nicht mehr zum Streak“. Tests: nextStreak-Logik 4× + markStudied-Flag – 54/54 grün.
- **Stufe 1 QR-Transfer gebaut (User 2026-11-27):** `data/QrTransfer.kt` (deflate+hex, LZQ1/LZQ2-Protokoll,
  ~550 Bytes komprimiert pro QR → 1 Code ≈ 15–60 Fragen je nach Textlänge; Chunking bis ~40 Codes).
  UI: Set-Detail zeigt „Als QR teilbar: N Code(s)“, QrShowScreen (auto-advance), QrScanScreen (CameraX+zxing,
  CAMERA-Permission runtime, Assembler mit Fortschritt „x/n“ + Duplikat-Toleranz) → Import-Vorschau.
  zxing-core 3.5.3 + CameraX 1.5.1 (Apache-2.0, CREDITS gepflegt). Emulator: Mathe-Set = „Code 1 von 2“ ✓.
  Base64Mini war buggy → durch simples Hex ersetzt (robust, testbar). 50/50 Tests grün, lint 0 Errors.
- **Recherche Geräte-Transfer (User-Idee 2026-11-27, „AirDrop-ähnlich“):** Quick Share (Nearby Share, Android 6+)
  ist systemseitig – Senden über unseren ShareSheet (ACTION_SEND + Datei) reicht, Quick Share erscheint als Ziel,
  **keine Permissions**, Empfänger nimmt systemseitig an und lädt per SAF. Nearby Connections API
  (play-services-nearby) ist proprietär → gegen unsere GPL-/Nur-offene-Lizenzen-Regel → nicht nutzen.
  Lokal/offline/offene Lizenzen: QR-Transfer (zxing + CameraX, beide Apache-2.0, CAMERA-Permission nötig) oder
  Mini-LAN (NanoHTTPD BSD-3, WLAN-Permissions → Play-kritisch). Extern: LocalSend (Apache-2.0) empfehlen.
  → Stufenplan in speicher-design §8 „Feature: Transfer auf anderes Gerät"; als Nächstes Stufe 1 (QR).
- **Breadcrumbs eingebaut (User 2026-11-27: „unklar, auf welcher Ebene man ist"):** `BreadcrumbBar` oben
  über dem NavDisplay zeigt den Backstack-Pfad, Einträge klickbar (Zurücksprung), letzte Ebene fett.
  SetDetail/SetsList tragen Namen für die Anzeige. Emulator: „Meine Sets › Mathe LaTeX › Quiz“ ✓.
  Menü/Settings zeigt jetzt **Version + Build-Nr.** direkt („Version 1.0 · Build 1“). 38/38 Tests grün.
- **CVE-Scan-Ergebnis (2026-11-27):** OSV (`api.osv.dev/v1/querybatch`, ohne Key) über alle 164 resolved
  Dependencies der `releaseRuntimeClasspath`: **0 bekannte CVEs** (`scripts/osv-scan.py`, exit 1 bei Findings).
  OWASP Dependency-Check lokal ohne NVD-API-Key nicht praktikabel (Dauertunden) → läuft nur in CI mit
  `NVD_API_KEY`-Secret (`.github/workflows/security.yml`, wöchentlich + manuell).
- **CI-Gates eingerichtet (2026-11-27):** `.github/workflows/ci.yml` (Push/PR auf main:
  `assembleDebug + testDebugUnitTest + lintDebug + detekt`; Lint failt bei Errors, detekt report-only).
  `security.yml`: OSV-Scan immer, Dependency-Check mit Key. Dependency Verification prüft zusätzlich
  sha256-Checksums bei jedem Build.
- detekt-Stand nach Config: 33 Findings (v. a. Komplexität im gehärteten Parser – bewusst so, Triage folgt).
- **Sicherheitstools eingerichtet (User-Anfrage 2026-11-27, „Token sparen"):**
  - **Android Lint** `./gradlew :app:lintDebug` → **0 Errors** (nur Versions-Hinweise + RedundantLabel; Manifest sauber).
  - **Gradle Dependency Verification** aktiv: `gradle/verification-metadata.xml` (sha256, ~1200 Komponenten) –
    jeder Build prüft Checksums. Neue Plugins/Deps: erst `GRADLE_OPTS="-Dorg.gradle.dependency.verification=off"
    ./gradlew --write-verification-metadata sha256 <task>` laufen lassen, dann normal.
  - **detekt 2.0.0-alpha.6** (`dev.detekt`, 1.x crasht auf JDK 25) als Gradle-Plugin: `./gradlew :app:detekt`,
    report-only (`ignoreFailures = true`), eigene Config `app/config/detekt/detekt.yml` mit begründeten
    Ausnahmen (PackageNaming wegen android_app_test_v1, Composables/Test-Namen, MaxLineLength 160,
    TooGenericExceptionCaught/MagicNumber aus). Stand: 148 → 57 Findings (v. a. Komplexität im Parser –
    Triage folgt).
  - **OWASP Dependency-Check 12.1.8** am Root: `./gradlew dependencyCheckAnalyze` (report-only,
    failBuildOnCVSS=11), Report `build/reports/dependency-check-report.html`. Erster NVD-Download dauert.
- Nächste Phase-4-Punkte (Reihenfolge offen): Emulator-Test weiter (Dark-Mode-Screenshot), adaptive
  Layouts, Previews, Import-Vorschau, „Text einfügen".

## Session-Ende 2026-11-22 (Wiederaufnahme später – „keine Zeit mehr", User)

- **Gepusht:** `nedab/quizbit` main = Phase-4-Start. Commits: `a168256` (Cleanup-Pass: lesbarer Code),
  `3bb56af` (Sammlungen-UI, Konflikt-Dialog Ersetzen/Ergänzen/Abbrechen, Nav3-Decorators), + Doku-Commit.
- Build grün (`assembleDebug` + `testDebugUnitTest`), **22/22 Unit-Tests grün**, keine Compiler-Warnungen.
- Phasenplan ist „mitwachsend" (speicher-design.md §8): Phase 4 🔄 läuft mit offener Unterpunkt-Liste.
- **Phase 4 offen (nächste Punkte, Reihenfolge offen):**
  1. Menü/Settings-Screen (Overflow ⋮ in TopBar: Dark Mode via DataStore, Sammlungen, Über & Lizenz GPL-3.0)
  2. Emulator-Test der neuen Screens (AVD `Medium_Phone_API_35`, run-and-see, danach GUI-Abbild nach `../test-v1-figcraft/`)
  3. Statistik (Nutzer-Idee 2026-11-22, nur notiert): Antwortzeit + Richtigkeitsquote messen & visualisieren – Plan in speicher-design.md §8
  4. Adaptive Layouts (`WindowSizeClass`, `widthIn(max = 600.dp)`), Previews (light/dark/1.5x), Import-Vorschau, „Text einfügen"
- **Offener Bug:** CSV-BOM beim Datei-Picker (Phase 5, siehe unten).
- **Laufende Dienste bei Session-Ende:** FigCraft Control-Server (Port 9886) = AUS, kein Emulator/adb aktiv.
  Start bei Bedarf: `../figcraft.sh` (Design), Emulator `Medium_Phone_API_35`.
- Nächste Session: `AGENTS.md` + `docs/speicher-design.md` §8 lesen, dann nächsten Phase-4-Punkt bauen.

## 2026-11-28 (Session 4 – Autonomie bis 60 $ Budget, User)

- **CI-Mail-Sturm gefixt:** CI ist wieder grün (letzte Runs success) – Ursachen: security.yml hatte `secrets` in
  job-level `if` (GitHub-Validierungsfehler) → jetzt über env; verification-metadata.xml fehlten BOM-Checksums →
  mit `--refresh-dependencies --write-verification-metadata sha256` über alle Tasks neu gebaut + lokal mit frischem
  GRADLE_USER_HOME simuliert. Regel (in AGENTS.md): nie pushen ohne lokale CI-Simulation.
- **Tabler-Icons (MIT):** 11 fehlende UI-Icons als Vector-Drawables, Emojis in interaktiven Buttons ersetzt,
  CREDITS + `assets/licenses/Tabler-Icons-LICENSE.txt` (Nutzungsrecht MIT dokumentiert).
- **„Nur fällige Fragen" (2026-11-28):** Set-Detail hat 2. Button „Nur fällige (L0–L1: n)“; Quiz-NavKey +
  `startRound(onlyDue)` filtert Level ≤ L1; Quiz-Titel zeigt Modus. Test: Filter L3 raus. 60/60 grün.
- **Tägliche Erinnerung (2026-11-28):** AlarmManager + BroadcastReceiver (kein WorkManager nötig), Notification
  18 Uhr, POST_NOTIFICATIONS runtime in Settings, re-schedule nach BOOT_COMPLETED. `nextReminderMillis` per Test.
  59/59 Tests grün.
- **Design-Varianten zur Auswahl:** `../test-v1-figcraft/design-varianten/` (Page + preview.png): A Indigo (aktuell),
  B Warm Amber, C Dunkel Minimal – Paletten in README, Umsetzung in theme/Color.kt nach Auswahl.


- **Autonomie-Vereinbarung** (in AGENTS.md verankert): eigenständig an der App arbeiten bis ~60 $ Session-Budget.
  Token-Budget ist serverseitig – keine JSON möglich; Regeln bleiben: Push nur bei Meilenstein nach Rückfrage,
  Installationen immer erst fragen, CI grün halten (nie pushen ohne lokale CI-Simulation).
- **CI-Mail-Sturm gefixt (User-Meldung ~40 Mails):** Ursache 1 – `security.yml` hatte `secrets` in job-level `if`
  (GitHub: „workflow file issue", 0s-fail pro Push); jetzt Bedingung über `env`. Ursache 2 – CI failte wegen
  Dependency Verification: `verification-metadata.xml` fehlten BOM/Parent-POM-Checksums (lokal gecached vor
  Aktivierung). Fix: `--refresh-dependencies --write-verification-metadata sha256` über ALLE Tasks; danach lokale
  CI-Simulation mit frischem GRADLE_USER_HOME (verification an) vor dem Push.
- Danach: Tabler-Icons (MIT) als Vector-Drawables ergänzen (CREDITS pflegen), Emojis in interaktiven Buttons
  durch Icons ersetzen.

- **Play-Console-Vorbereitung:** `docs/play-console.md` (Data-Safety „no data collected" + Begründungen für
  CAMERA/POST_NOTIFICATIONS, Privacy-Policy-Entwurf, Release-Checkliste, Store-Texte).

- **Sets-Übersicht + Level-Ansicht + Set-Editor am Handy (User 2026-11-28, viral ohne PC):** eigene Seite
  `SetsOverview` (sortierbar: Name / Erstellt / Zuletzt genutzt – dafür Room v3 mit `lastAnsweredAt`),
  `SetLevels` (Level-Chips + Fragen pro Level), `SetEditor` (neu/bearbeiten, Level bleibt pro Fragetext).
  Tests: Sortierung 3×, saveEditedSet 2× – 65/65 grün. Room v3 + MIGRATION_2_3.
- **Nebenfragen beantwortet (docs/web-port.md):** WebApp fürs Smartboard als KMP-Wasm-PWA möglich (alles lokal
  im Browser, kein Admin; User-PS: bestehende Sets bearbeiten geht lokal – 1–2 Wochen Portierung);
  iOS via KMP/CMP ohne Lizenzkosten, aber Mac+Xcode fürs Builden und 99 $/Jahr Apple Developer fürs Store.

- Emulator verifiziert: Sets-Übersicht + Set-Editor live (Screenshots 2026-11-28). main = e7d068b.

- **Rebranding auf „QuizBit" (User 2026-11-28):** Name geprüft (GitHub/App Store/Play frei, keine Marke gefunden;
  Domain quizbit.app/.com vor Kauf separat checken). app_name=QuizBit, applicationId=com.nedab.quizbit,
  Repo umbenannt nedab/test-v1 -> nedab/quizbit, Doku-Links aktualisiert. Neues Logo: Q mit Blitz auf Amber
  (ic_launcher_foreground/background). 65/65 Tests grün.

- **2026-11-28 (mittag, 3):** Preload der Beispiel-Sets beim ersten Start + Beispiel-Kacheln auf Start;
  Erinnerungs-Uhrzeit änderbar (Settings +/-); Menü zeigt Version+Build direkt; M3-adaptive Top-Level-Navigation
  (BottomBar phone / NavigationRail tablet); 3 Sprachen (de/en/uk via strings.xml); package umbenannt auf
  com.nedab.quizbit; Tabler-Icons; Notification-Icon Glocke statt Joker-Karte; Mathe: `*` als Mal (rendert ·),
  auch ohne $…$; Logo SVG+PNGs sprachneutral (kein Text im Icon). 65/65 Tests, lint 0 Errors.

- **Code-Kommentare/KDoc komplett auf Englisch** (UI-Texte bleiben de/en/uk via strings.xml – 244 keys);
  Regel in AGENTS.md. 65/65 Tests, lint 0 Errors, CI grün.

- **2026-11-28 (nachmittag, User-Briefing):** Eingebaut werden: Selbst-Check-Modus (Variante A: richtig/fast/falsch),
  Share-Card als Bild nach der Runde, Themen-Filter (Chips auf Basis von `thema`), Badges (abgeleitet aus Stats).
  **Gemerkt für später (Parkplatz in §8):** Parser-Fehlermeldungen lokalisieren (UserMessage+resId), Fuzzy nur für
  Zahlen, v1.0.0-Release + F-Droid + Wiki, Dependabot mergen, Tablet auf echtem Gerät checken, Anki-Import, Audio.

- **2026-11-28 (nachmittag):** 4 User-Features eingebaut: Selbst-Check-Modus (reveal + richtig/fast/falsch,
  fast zählt fürs Level aber extra getrackt), Share-Card als PNG (Canvas-Renderer, FileProvider+ShareSheet),
  Themen-Filter-Chips in der Level-Ansicht, Badges in Settings (abgeleitet aus Stats, 5 Stück). Dazu i18n-Fix:
  alle Platzhalter-Strings auf Android-`%1$s`-Format umgestellt (waren `{name}` → wurden von getString nicht
  ersetzt). a11y: Kontrast-Fixes (Amber-700/Teal-700/Success Green-700 statt zu heller Töne), Role.Button auf
  klickbaren Karten, alle contentDescription lokalisiert, Reminder-Uhrzeit jetzt einstellbar (−/+ in Settings).
  72/72 Tests, lint 0 Errors. strings.xml: 283 Keys × de/en/uk.

- **2026-11-28 (spät):** i18n-Kohärenz-Fix nach Emulator-Review (en-Locale): Breadcrumb-Labels waren hartkodiert
  deutsch („Meine Sets › … › Quiz“) → jetzt `breadcrumbText(key)` (pure, testbar) + `breadcrumbLabel` (@Composable,
  stringResource). Audit: keine Umlaute mehr in en/uk-Strings; en/uk-Fallbacks nur noch bei identischen
  Format-Strings (OK, Quiz, L%1$d…). Verbleibende deutsche Strings nur noch Parser/VM-Fehlermeldungen (Parkplatz §8,
  Plan: UserMessage+resId). 72/72 Tests, lint 0 Errors.

- **2026-11-28 (abend):** Settings-Sektion „Teilen & Links“: Repo-Link kopieren, Wiki-Link kopieren
  (Zwischenablage + Snackbar), „App weiterempfehlen“ (ACTION_SEND mit fertigem Text + Repo-URL → ShareSheet
  mit WhatsApp & Co.), „Link als QR-Code“ (Dialog mit QrCodeView). Links als Konstanten in `ui/AppLinks.kt`
  (nicht lokalisiert). Emulator de-DE verifiziert. 72/72 Tests, lint 0 Errors.

- **2026-11-28 (abend, 2):** Widget + Verbreitung: Home-Screen-Widget (RemoteViews, `QuizBitWidgetProvider`,
  DAO `countDueQuestions`, Update bei App-Resume + Broadcast, Manifest-Receiver) zeigt fällige Fragen + Streak;
  Share-Card trägt unten den Repo-Link; Über-Dialog zeigt QR-Code des Repo-Links; Settings „Teilen & Links“
  (kopieren/weiterempfehlen/QR). 300 Keys de/en/uk. 72/72 Tests, lint 0 Errors. Emulator de-DE verifiziert
  (Provider registriert, Broadcast ohne Crash, About-QR sichtbar).

- **2026-11-28 (abend, 3):** Quiz-Layout fix (User-Report Wattenmeer): Optionen 56→64 dp OHNE Innen-Padding
  (hat 2-zeilige Antworten abgeschnitten), maxLines 3; Fragen-Karte 120→150 dp. Layout bleibt pro Frage fix
  (nichts springt). Scroll-Hinweis: Chevron-down in der Fragen-Karte, nur wenn canScrollForward (a11y-Cd
  „Frage ist länger – nach unten scrollen“). Breadcrumb bekommt Card-Rahmen (Border + Inset), damit die
  Crumbs klickbar wirken. 301 Keys de/en/uk, 72/72 Tests, lint 0 Errors, Emulator de-DE verifiziert.

- **2026-11-28 (abend, 4):** Menü „📋 CSV-Vorlage fürs PC …“: Dialog erklärt das CSV-Format (Spalten,
  Semikolon, |-Optionen, Antwort als Text/Nr., Mathe $…$, * als Mal) + monospace Vorschau der echten
  `assets/vorlage.csv` + „Vorlage kopieren“ (Zwischenablage). Damit ist eigenständiges Lernen komplett:
  Vorlage am PC ausfüllen → in App laden. Backslash-Escaping in strings.xml gefixt (\frac). 306 Keys de/en/uk.

- **2026-11-28 (abend, 5):** Farb-Wähler im Menü (Settings „Farbe“): 5 Paletten (Bernstein/Indigo/Blaugrün/
  Rose/Violett) als 48-dp-Swatches mit Check-Ring, persistiert im DataStore (`colorScheme`), Theme wechselt
  live (MainActivity liest den Flow). Kontrast gecheckt (>=4,5:1). 315 Keys de/en/uk. 72/72 Tests, lint 0 Errors.

- **2026-11-28 (abend, Release v1.0.0):** Security-/Absprachen-Audit vor Release: keine Secrets im Repo
  (keystore.properties gitignored, .jks außerhalb), keine TODOs, nur CAMERA+POST_NOTIFICATIONS (runtime,
  optional), R8/minify + ProGuard-Keeps, Dependency Verification sha256 aktiv, LICENSE GPL-3.0 + CREDITS.md
  aktuell (Tabler-Zeile auf alle ic_*.xml erweitert), 315 Keys de/en/uk, 72/72 Tests, lint 0 Errors.
  CI-Release-Job umgestellt auf build-only (unsigned Artefakte); signierte APK lokal gebaut (apksigner
  verify OK, CN=nedab) und als GitHub Release v1.0.0 veröffentlicht. Wiki-Staging ist deutsch.

- **2026-11-28 (abend, Release):** v1.0.0-Tag zurückgezogen, stattdessen **v0.9.0 Early Release**
  (Alpha-Signal in Versionsnummer + Release-Notes + Über-Dialog „Nutzung auf eigene Gefahr“). Signierte APK
  auf https://github.com/nedab/quizbit/releases/tag/v0.9.0. versionName=0.9.0; v1.0.0 erst wenn stabil.

- **2026-11-28 (Session-Ende):** TODOs fürs nächste Mal: (1) Konflikt-Popup beim Import zu kurz → alle Snackbars
  auf Duration prüfen (Short→Long bei Fehler/Konflikt); (2) F-Droid auf Pause (GitHub-APK reicht, v0.9.0 live).
  Rechtlich OK bestätigt: Fremdquellen-Hinweis auf GitHub ist Nutzerinformation, GPL-Quellcode am Tag, Disclaimer drin.
  Feedback: GitHub-Issues am public Repo — kann ich auswerten/verarbeiten. Wiki-Staging: deutsch.

- **2026-11-28 (Session-Ende, Regel):** Jede Session startet mit GitHub-Check (`gh issue list` / `gh pr list`,
  Nutzer wird erinnert/gefragt). Issue-Fixes haben Vorrang vor Optimierung – Reihenfolge: Issues → Features → Polish.
  In AGENTS.md + §8 verankert.

- **2026-11-28 (abend, 6):** Dependabot-Batch: agp 9.5.3, hilt-nav-compose 1.4.0, dokka 2.3.0, zxing 3.5.4 auf main
  (3767540) mit regenerierter verification-metadata (sha256) – PRs #7–#10 geschlossen. compose-bom 2026.11.01
  braucht compileSdk 38 (nur 37 installiert) → PR #6 kommentiert, bleibt offen bis SDK-Update.
  `.gitattributes` gegen GitHub-Sprachenwirrwar (docs/schemas/lockfiles = documentation/generated → Badge zeigt Kotlin).

- **2026-11-28 (abend, 7):** Dep-Batch 2: camerax 1.7.0 + GitHub-Actions auf v7/v6 (4b78312), PRs #1–#5 geschlossen;
  nur #6 (compose-bom, braucht compileSdk 38) bleibt offen. TODO Homescreen-Karussell in §8 notiert.

- **2026-11-28 (abend, 8):** Weiterempfehlen-Link zeigt jetzt auf die **Releases-Seite mit der signierten APK**
  (`AppLinks.RELEASES_URL` = …/releases/latest): Share-Text („APK (signiert) gibt es hier: …“), Share-Card unten,
  QR-Codes in Settings + Über-Dialog. „Repo/Wiki kopieren“ bleibt bewusst der Repo-Link. 72/72 Tests, lint 0 Errors.

- **2026-11-28 (abend, 9):** (1) Set-Editor: gepinnter „Frage hinzufügen“-Button + imePadding/Scroll bei Tastatur,
  Hinweis „Kreis antippen = richtige Antwort“; (2) Quiz shuffelt Optionen pro Runde (Question.shuffled,
  correctIndex-Remap, Test). 317 Keys de/en/uk, 73/73 Tests, lint 0 Errors.

- **2026-11-28 (abend, 10):** Homescreen: „Beispielfragen laden …“ + „Text einfügen“ ins ⋮-Menü (mit Icons) verschoben –
  Set-Karten sind jetzt direkt sichtbar. Share-Card: Set-Name + verdiente Badge-Icons + APK-Link (releases/latest).
  Quiz shuffelt Optionen (Test fix: correctIndex dynamisch). 73/73 Tests, lint 0 Errors.

- **2026-11-28 (abend, 11):** Version tiefer gestapelt (User: „v1 = präsentierfähig“): v0.9.0 → **v0.5.0**
  (versionName + Tag/Release neu als v0.5.0, v0.9.0 zurückgezogen); Alpha-Hinweis jetzt versionslos „0.x“.

- **2026-11-28 (abend, 12):** Neues App-Icon (Kompass/Fragezeichen-Nadel, nutzerbereitgestelltes SVG → logo.svg,
  adaptive-icon foreground/background + webp-Fallbacks + Share-Card zeichnet das Icon statt „Q“-Buchstaben).
  Große LargeTopAppBar-Header überall entfernt (kompakte TopBar). v0.5.1 veröffentlicht (Security-Audit + Icon,
  signierte APK, Notes repariert). 75/75 Tests, lint 0 Errors.

- **2026-11-28 (abend, 13):** BUG notiert (User, erst später fixen): Online-Set „Irregular Verbs“ laden → App stürzt
  ab/minimiert. Verdacht: Snackbar/State nach Import im Settings-Dialog + Liste nicht aktualisiert. In §8.
  v0.5.2 released (Online-Sets + Rundengröße + Chemie-Set im quizbit-sets-Repo). 80/80 Tests.

- **2026-11-28 (Session-Ende, Wrap-up):** Alles gepusht & grün: 80/80 Tests, Lint 0 Errors. Live: v0.5.2
  (signierte APK auf GitHub Releases). Repos: quizbit (App) + quizbit-sets (16 Community-Sets, kategorisiert,
  cross-verlinkt). Branch-Protection main: API-422 (web UI später). Offen: BUG Online-Set-Import (Crash),
  Popup-Dauern, Homescreen-Karussell, Level-Balken, Selfie-Share-Card, Wiki-Push, Tablet-Check, compose-bom
  (braucht compileSdk 38). Session-Start-Regel aktiv: GitHub issues/PRs zuerst, Issues vor Features.

- **2026-11-29:** Import-Härtung (Binary/HTML-Ablehnung + Test), Online-Import-Crash gefixt (Separator-Bug),
  Icons standardisiert (Stift/Pfeil), Editor ohne Radio-Buttons (A = Lösung), Share-Card hell mit Pokal.
  Geparkt: Gast-Profile, „Mehr Fragen…“-Quellen-Screen, Bug-Report ohne Konto. 81/81 Tests, lint 0 Errors. 342 Keys de/en/uk.

- **2026-11-29:** F-Droid-Eintrag aus §8 entfernt (User: Pause heißt Pause – nicht aus Versehen abarbeiten).
  Bugfix-Reihenfolge bestätigt: Bugs zuerst.

- **2026-11-29 (Pause, Session-Ende):** v0.5.5 released (signierte APK, CI grün). Lokal alles gepusht, Tree clean.
  Stand: 91/91 Tests, lint 0 Errors, 417 Keys de/en/uk; quizbit-sets: 67 Sets in 17 Kategorien (Schema thema__qN__vV__level.csv).
  Offen: Wiki-Push (erst Web-Edit), Tablet auf echtem Gerät, compose-bom (compileSdk 38), Repo-Avatar per Web-UI,
  optionale Teilwertung ist drin, Benachrichtigungen default AUS. Nächste Session: GitHub issues/PRs zuerst (Regel in AGENTS.md).

- **2026-11-29 (abend):** Import-Robustheit gezielt (User: keine Crashes, Warnung reicht): Parser akzeptiert jetzt echte
  mehrzeilige CSV-Zellen (Excel-Style), kaputte/leere/Binary/HTML-Dateien und fiese Set-Namen (../, 500 Zeichen, 6000 Optionen)
  liefern saubere Fehler/Warnungen – 3 neue Robustheits-Tests, 94/94 grün. Kein Over-Engineering mehr.

- **2026-11-29 (Ende):** v0.5.6 released (signierte APK, CI grün). Push f69d6d6. Lokal clean. 94/94 Tests, lint 0 Errors,
  437 Keys de/en/uk. Sets-Repo: 67 Sets im Schema. Nächste Session: issues/PRs zuerst (AGELTS-Regel).

## Session-Update 2026-11-28 (mittag, 2)

- **Design-Variante B „Warm Amber" ausgewählt (User) und fest eingebaut:** Color.kt Amber-Palette (light+dark),
  Shapes Radius 16. Emulator-Screenshot: ../test-v1-figcraft/screenshots/2026-11-28/95_amber_start.png.
  Wiki-Staging lokal gepflegt (kein Push – Wiki offline bis Repo public).
- 60/60 Tests grün, lint 0 Errors.

## Session-Update 2026-11-28 (mittag)

- CI grün verifiziert (letzte Runs success) – Mail-Sturm vorbei. icons: Tabler (MIT) als VectorDrawables.
- Neue Features: tägliche Erinnerung 18 Uhr (Settings-Toggle, POST_NOTIFICATIONS, Boot-Reschedule),
  Quiz-Modus „nur fällige Fragen (L0–L1)". Emulator verifiziert (Screenshots in ../test-v1-figcraft/screenshots/2026-11-28/).
- Design-Varianten zur Auswahl: ../test-v1-figcraft/design-varianten/ (A Indigo aktuell / B Warm Amber / C Dunkel Minimal).
- 60/60 Tests grün, lint 0 Errors. Emulator Medium_Phone_API_35 läuft.

## Session-Ende 2026-11-27 (Pause, User)

- **Stand:** main aktuell gepusht (`23ea0b0`). 57/57 Unit-Tests grün, lint 0 Errors, signiertes Release-AAB gebaut.
  Alles Wichtige steht in `AGENTS.md` + `docs/speicher-design.md` §8 (wachsender Phasenplan).
- Transfer-Feature fertig: Stufe 0 (Datei/ShareSheet) + Stufe 1 (QR, 1..n Codes mit Anzeige) + LocalSend-Empfehlung;
  Stufe 2 (Mini-LAN) verworfen (Permissions kritisch bei Minderjährigen).
- **Emulator `Medium_Phone_API_35` läuft noch** (adb: emulator-5554); FigCraft aus. Stoppen: `adb emu kill`.
- **Nächste Punkte (offen in §8):** Master-Detail zweispaltig auf echtem Tablet visuell checken; Wiki-Push nach
  Aktivierung+OK (`../tmp/wiki-staging/`); Play-Console (Data-Safety CAMERA, Content-Rating Educational,
  Privacy-Policy-URL); Dokka-Artefakt; optional: tägliche Erinnerung (lokale Notification).

## Offene Bugs

- ~~CSV-Laden: „keine Kopfzeile“~~ → **✅ gefixt 2026-11-27** (BOM-Strip + Spaltenerkennung „opt“; siehe Session 3).
  Verbleibend zu prüfen in Phase 5: Datei-Picker mit BOM-CSV von extern + Fehlermeldung mit erkannten Spaltennamen.
