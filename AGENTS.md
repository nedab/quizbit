# AGENTS.md – Projekt-Gedächtnis „QuizBit" (test-v1)

Dieses File ist das dauerhafte Gedächtnis des Projekts. Jede neue OpenCode-Session
in diesem Verzeichnis lädt es automatisch (und auch ACP-Sessions aus Android Studio).
**Vor jeder Arbeit hier kurz lesen, nach jeder Arbeit aktualisieren.**

## Was ist das Projekt?

Android-App **„QuizBit"** (Jetpack Compose, Material 3), Paket
`com.example.android_app_test_v1`. Nutzer laden Fragen per CSV/JSON (SAF-Dateipicker)
und lernen sie im Level-System (Karteikasten-Prinzip). **„Leitner" wird nirgends
verwendet** – die L-Bereiche heißen **Level-Bereiche (L = Level)**.

- **Master-Plan:** `docs/speicher-design.md` (Phasen 0–6 mit Checkboxes, Sicherheitskonzept,
  Dateiformat-Spezifikation). Vor Arbeiten Plan lesen, danach Checkboxen aktualisieren.
- **Aktueller Stand:** Phasen 0–3 ✅, Phase 4 🔄 läuft – **gepusht auf main** (2026-11-27: Cleanup-Pass,
  Navigation3-Decorators, Sammlungen-UI, Konflikt-Dialog, Statistik Antwortzeit/Quote, Menü/Settings mit
  Dark Mode via DataStore, CSV-BOM/Opt-Zeilen-Fix; **29/29 Tests grün**). Pause 2026-11-27: Emulator
  `Medium_Phone_API_35` läuft noch (run-and-see debuggt Taps, `/tmp/opencode/emulator-test3.sh`),
  FigCraft aus. Offene Phase-4-Punkte als wachsende Liste in `docs/speicher-design.md` §8.
  Session-Details: `docs/JOURNAL.md`.
- **GitHub:** `nedab/quizbit` (privat, Branch `main`). `gh auth setup-git` ist eingerichtet.
- **Build/Test:** `./gradlew assembleDebug`, `./gradlew testDebugUnitTest`.

## Getroffene Entscheidungen (verbindlich, nur mit Absprache ändern)

1. **L-Bereiche = Level-Bereiche** (L = **Level**, nicht Leitner!) statt „Kasten K1..K5": **L0 = Sammelbecken** für alle neuen Fragen,
   falsch beantwortet → zurück auf **L0**, erstes richtiges Lösen → **L1**, … max. **L4**.
   UI-Labels: „L0: n“ … „L4: n“ (Umstellung in Phase 4, auch im FigCraft-Mockup).
2. **Sets** = importierte Dateien (eine Datei = ein Set). „Kategorien" im Lösch-Dialog
   sind die **L-Bereiche** (Lernstand), nicht Themen.
3. **Löschen zweistufig:** „Ganzes Set löschen" ODER „nur ausgewählte L-Bereiche löschen"
   (Checkboxen mit Fragenanzahl), danach Sicherheitsabfrage „wirklich löschen?“.
4. **Sammlungen:** Sets können in benannten Sammlungen gruppiert werden (Filter in der Setliste).
5. **Sicherheit = Priorität 1:** nur SAF (keine Permissions), Größen-/Zeilen-/Feld-Limits
   vor dem Parsen, CSV-Formel-Injection neutralisieren (`'` vor `= + - @`), JSON-Parser
   mit Tiefenlimit (aktuell rekursiv → StackOverflow-Risiko), Parsing auf `Dispatchers.IO`,
   Fehler als `ParseResult` in einfacher Sprache, Release mit R8/minify, keine Nutzdaten in Logs.
6. **Persistenz:** SQLite via **Room** (gewählt statt Flat-File: relationale Daten, Kaskaden,
   Abfragen wie „alle Fragen eines Sets in L0"). DB mit `QuestionSetEntity`, `QuestionEntity`
   (mit `thema`), `LevelStateEntity` (level 0..4 = L0..L4), `CollectionEntity`; IDs als UUID
   (nicht hashCode). DataStore (Preferences) für Settings. Löschen kaskadiert (Set → Fragen → Levelstände).
7. **Architektur:** MVVM + Repository + Room + Flow + Navigation Compose;
   Pakete `data/`, `ui/`, `model/`. Parser-Unit-Tests (Limits, Injection, bösartiges JSON).
8. **Sprache:** UI-Texte (strings, Buttons, Dialoge) auf **Deutsch** (einfache Sätze, Zielgruppe
   zuerst Jugendliche). **Code-Kommentare und KDoc auf Englisch** (2026-11-28, für internationale
   Entwickler:innen und KI-Lesbarkeit).

## Coding-Standards (verbindlich – aktuelle Google/Android-Best-Practices)

- Nur modernes **Kotlin** mit **Coroutines & Flow**.
- **Jetpack Compose + Material 3**, keine XML-Layouts.
- **Type-Safe Navigation 3** (`androidx.navigation3` 1.2.2, `@Serializable`-NavKeys via kotlinx-serialization) – nicht Navigation 2.
- **Hilt** (2.60.1, via KSP) für Dependency Injection.
- **Clean Architecture**: `ui/` (Composables + ViewModels), `data/` (Repository, DataSources, Entities/DTOs), `domain/` optional.
- **UDF:** pro ViewModel genau ein `StateFlow<UiState>`; Events über Methoden/sealed interface.
- Composables zustandslos (State Hoisting); Recomposition minimieren (`@Immutable`/`@Stable`, `remember`, `derivedStateOf`, `key` in Lazy-Listen).
- Flows in der UI nur mit `collectAsStateWithLifecycle()`.
- Nichts Blockierendes auf Main; DB/Datei/IO auf `Dispatchers.IO`.
- Vektorgrafiken/WebP statt schwerer PNGs.
- Fehlerbehandlung: `Result<T>` oder sealed UiState (Loading/Success/Error) – keine un behandelten Exceptions.
- Tests: JUnit + MockK + Turbine + kotlinx-coroutines-test; ViewModels/Repositories testbar halten.
- R8/ProGuard: `@Keep` direkt an betroffenen Datenklassen.
- Code immer vollständig & kompilierbar (keine TODO-Platzhalter); Architekturentscheidungen kurz begründen.

## Quiz-Ansicht: stabiles Layout (verbindlich – 2026-11-21)

- **Max. 3 Antwortoptionen** (`QuestionParser.MAX_OPTIONS = 3`).
- Layout ändert sich nicht bei jeder Frage: feste Höhen (Fragen-Karte 150 dp, Optionen 64 dp,
  Feedback-Bereich fix reserviert); lange Fragen/Antworten scrollen innerhalb der festen Karte
  bzw. werden mit `maxLines` (Optionen: 3) + `TextOverflow.Ellipsis` gekürzt – nie sprengt langer Text das Layout.
  (2026-11-28: 56 dp + Innen-Padding 6 dp hat 2-zeilige Antworten abgeschnitten → 64 dp ohne Innen-Padding.)
- **Optionen nicht zu dicht (2026-11-21):** feste Höhe 64 dp **plus vertikaler Abstand 12 dp**
  (`Arrangement.spacedBy(12.dp)`) – so trifft man beim Navigieren/Tippen gezielt das richtige Feld.
- **Feedback-Tönung (2026-11-21, cheap & a11y-safe):** nach einer Antwort färbt sich der
  Screen-Hintergrund kurz grün (richtig) bzw. rot (falsch) – `animateColorAsState` mit
  `tween(300)`, dezentes Alpha (0.12). Reine Zusatz-Info; Text/Icon tragen die Bedeutung.

## EdTech-Bewertungsrahmen (bei Design-/Feature-Beratung anwenden, Alternativen nennen!)

Vier Säulen (Quelle: Gemini-Skill „Konzeption & Bewertung attraktiver Lern-Apps"):
1. **Motivation & Gamification:** Punkte, Badges, Streaks, Level-Freischaltungen, sanfte Erinnerungen.
2. **Personalisierung & Lerneffizienz:** adaptives Niveau, Spaced Repetition, klare Lernpfade + Fortschrittsanzeige.
3. **Flexibilität & Alltag:** Microlearning (3–10 min), offline, Sync über Geräte.
4. **UX & Design:** aufgeräumt, niedrige Einstiegshürde, multimedial, faire Monetarisierung.

**Stand unserer App dazu:** Spaced Repetition = Level-System L0–L4 ✓; offline & ohne Konto/Werbung ✓ (bewusst: Datenschutz bei Minderjährigen – statt Cloud-Sync später manueller Export/Import); Microlearning: Runden aktuell 10 Fragen (Alternative: 5); Streaks/Erinnerung/Badges geplant; Multimedia (Audio) später via SoundCraft. Soziale Features (Bestenlisten/Duelle) nur lokal oder gar nicht – Alternative: Share-Card statt Leaderboard (Privacy!). Bei jeder Empfehlung ≥1 Alternative vorschlagen.

## LaTeX-Mathe rendern ✅ repariert 2026-11-27 (Nutzer-Meldung: wurde nicht angezeigt)

- Der geplante **KaTeX-in-sandboxed-WebView-Ansatz funktionierte nicht** – nicht weiter verfolgt.
- Stattdessen: eigener **Compose-Math-Renderer** (kein WebView/JS, offline, theme-konform):
  `ui/components/MathLatex.kt` (Parser: `\frac`, `\sqrt[n]`, `^`/`_`, griechische Buchstaben/Operatoren →
  Unicode, Depth-Limit 32 gegen bösartige `$…$`, bei Fehler Klartext-Fallback) + `ui/components/MathText.kt`
  (`$…$`-Segmente inline rendern, sonst normales Text). Eingebunden in QuizScreen (Frage + Optionen).
- Verifiziert: 8 Parser-Tests + Emulator-Screenshot („Was ist 45 ÷ 9 + 2?“ gerendert). Details `docs/speicher-design.md` §8.
- **Darstellung (User-Wunsch 2026-11-27):** Mal-Zeichen als **Punkt `·`** (`\times` → `·`, deutsch üblich, nicht `×`);
  **Brüche einzeilig als `Zähler/Nenner`** (`\frac{a}{b}` → `a/b`) – in den 56-dp-Optionen-Buttons war der
  gestapelte Bruch abgeschnitten. Emulator-verifiziert: „Was ist 1/2 · 10?“ (Screenshot
  `../test-v1-figcraft/screenshots/2026-11-27-emulator/15_quiz_bruch.png`).

## Menü (Feature – 2026-11-21)

- Moderne Variante: **Overflow-Menü (⋮) in der Top-App-Bar** (M3 `DropdownMenu`) + eigener
  **Settings-/Menü-Screen** im FigCraft (Frame „05 Menü/Settings"): Import, Beispielfragen,
  Sammlungen, Erinnerung, Dark Mode, Set löschen, Ergebnis teilen, Über & Lizenz (GPL-3.0).

## Barrierefreiheit – App für ALLE Menschen (verbindlich – 2026-11-21)

- Touch-Ziele ≥ **48 dp** (Buttons `heightIn(min = 48.dp)`).
- TalkBack: dekorative Emojis `clearAndSetSemantics`, interaktive Elemente mit
  `contentDescription`; Quiz-Feedback als `liveRegion = Polite` (wird angesagt).
- Kontrast: nur Theme-Farben (M3-Schemes sind kontrastgeprüft), nie eigene Hex-Werte in UI.
- Schrift skaliert mit Systemeinstellung (keine festen `sp` in UI-Texten).
- Fortschrittsbalken mit Semantik ("Frage x von y").

## Tablet & adaptive Layouts (verbindlich – 2026-11-21)

- `WindowSizeClass` (material3-window-size-class) nutzen: auf Expanded Width zweispaltig
  (Liste links, Detail rechts) bzw. NavigationRail; auf Compact normales Phone-Layout.
- Content auf breiten Screens zentrieren mit `widthIn(max = 600.dp)` – nie gestreckt.

## Google-Play-Readiness (Checkliste – aktualisiert 2026-11-27, Phase 5)

- targetSdk 37 ✓, minSdk 24 ✓, 64-bit ✓; Permissions: **CAMERA** (QR-Scan) + **POST_NOTIFICATIONS** (tägliche Erinnerung) – beide runtime, mit Erklärung in Play-Data-Safety
- App-Name „QuizBit" (strings.xml) ✓; Launcher-Icon adaptiv (mipmap-anydpi-v26 + webp) ✓
- Release: `minifyEnabled` + `shrinkResources` (R8) + `proguard-rules.pro` (Keep: Entities, NavKeys, Serializer) ✓
  Signing: `keystore.properties` (gitignored, Keystore außerhalb Repo) → signiertes AAB via `bundleRelease`;
  ohne properties unsigned (CI-Gate baut unsigned AAB)
- Backup: `allowBackup=true` + `backup_rules.xml`/`data_extraction_rules.xml` ✓
- Datenschutz: offline, kein Konto/Werbung; Data-Safety: CAMERA (QR-Scan) + sonst „no data collected";
  Privacy-Policy-URL in Play-Console trotzdem nötig
- Content-Rating: Educational, keine UGC, keine Werbung/In-App-Käufe
- Vor Publish: Release-APK auf Emulator/Gerät crashfrei testen (Phase 5/6)

## Dokumentation (von Anfang an mitdenken – 2026-11-21)

- **Code + Commits** reichen für die technische Doku (Was/Wie) – KDoc an öffentlichen Klassen.
- **„Warum"-Entscheidungen** stehen in `docs/JOURNAL.md` (Tagebuch, pro Session ein Eintrag).
- **Handbuch für Nutzer:innen** = `README.md` (kurz) + später `docs/handbuch.md`;
  auf GitHub zusätzlich als **Wiki** (aktivieren + `gh repo wiki clone`).
- **API-Doku** später via **Dokka** (generiert aus KDoc) – Phase 6.
- **Mehrsprachigkeit später:** UI-Texte nach `res/values/strings.xml` (+ `values-en/` …),
  Doku unter `docs/` mit Sprachcode (z. B. `docs/handbuch.en.md`).
- Doku immer **mit der App im selben Repo** (GPL), nie extern ohne Versionierung.
- **GitHub Wiki:** später (Repo muss ggf. public oder Wiki in den Settings aktiviert werden:
  github.com/nedab/quizbit → Settings → General → Features → ☑ Wikis).
  Seiten vorbereitet in `../tmp/wiki-staging/` (Home, Handbuch, Architektur – Agent-Temp-Ordner);
  Push nach `nedab/quizbit.wiki.git` erst nach Wiki-Aktivierung + deinem OK.
- **Handbuch/Doku in LaTeX** (Quellen `docs/*.tex` im Repo – diff-/review-bar auf GitHub);
  PDF-Build später via LaTeX-Compiler (CI) – PdfCraft (MCP) nur für nachträgliches PDF-Rendering
  bestehender Dokumente. latex-Skill ist installiert (skills-first-Regel).
- LaTeX in der **App** (Fragen mit $…$): KaTeX gebündelt, siehe „LaTeX-Mathe rendern".

## Meine Performance in dieser Umgebung (Optimierungen, ab 2026-11-21 anwenden)

1. Eine `execute`-Call statt vieler MCP-Roundtrips (FigCraft-Massenänderungen in einem Lauf).
2. Dateien einmal groß lesen (`read` mit `limit`), vorher mit `grep` zielgenau suchen.
3. Unabhängige Tool-Calls parallel bündeln; Background-Shells nie pollen (`background: true`, auf Notification warten).
4. `opencode.json`-Änderungen bündeln (jede Änderung triggert Session-Reload).
5. `AGENTS.md` nicht erneut lesen (wird automatisch als Instructions geladen).
6. Gradle: Configuration Cache an, `assembleDebug` + `testDebugUnitTest` in einem Lauf, kein `--rerun-tasks`.
7. Commits lokal sammeln, Push nur am Meilenstein. Bei Erkundung `subagent` (explore) nutzen.

## Installationen: IMMER zuerst fragen (verbindlich – 2026-11-21)

- Vor **jeder** Installation (npx skills add, apt/pip/npm-Pakete, neue Gradle-Dependencies mit
  neuem Ursprung, Browser-Erweiterungen …) zuerst beim Nutzer nachfragen – auch wenn's praktisch wäre.
- Ausnahme: reine Recherche (websearch/webfetch/npx skills find) ist ohne Nachfrage ok.

## Arbeitsweise: Skills & Recherche IMMER zuerst (verbindlich – 2026-11-21)

- Vor **jeder neuen Aufgabe** zuerst: (1) `npx skills find "<thema>"` (skills.sh durchsuchen,
  Qualität prüfen: Installs ≥ ~100, seriöse Quelle), (2) kurz per Websuche recherchieren,
  (3) passende Skills global installieren (`npx skills add <owner/repo@skill> -g -y`).
- Dann sauber umsetzen – kein „Müll": saubere Architektur, Kommentare, Tests (siehe Standards).
- Installiert (2026-11-21, global in ~/.agents/skills): `figcraft`, `design-mobile-apps`,
  `ui-ux-pro-max`, `android-kotlin`, `kotlin-coroutines-flows`, `kotlin-testing`,
  `mocking-with-mockk` (+ bereits vorhanden: `find-skills`, `effectcraft`, `photocraft`).
- **`compose` / `compose-*` (Compose Kit, 7 Skills)** – MIT, 307 ⭐, Quelle: LinkedIn-Post
  coding-meet → github.com/Meet-Miyani/compose-skill (v6.3, getestet in 120+ agentic Runs,
  **funktioniert auch mit OpenCode**). Deckt genau unseren Stack ab: Navigation 3, Room,
  DataStore, DI, a11y, adaptive Layouts, Testing. Respektiert unser bestehendes Hilt/MVVM.
  Bei Compose-Arbeit zuerst `compose`-Skill laden (picked Pfad + Dateien).

## Code-Verständlichkeit (verbindlich – 2026-11-21, verschärft 2026-11-22)

- **Code muss von anderen verstanden werden können** – menschliche Entwickler UND andere KIs
  sollen später leicht einsteigen und das Projekt vorwärts bringen können. **Kein „KI-Slob“;
  im Zweifel Lesbarkeit vor Funktionalität (User-Entscheidung 2026-11-22).**
- Klares, sprechendes Naming (deutschsprachige Domänenbegriffe: Set, Frage, Level, Sammlung …).
- Kommentare auf Deutsch, dort wo sie WARUM erklären (nicht was offensichtlich ist).
- **KDoc nach dem offiziellen Android Kotlin Style Guide:** jede public/protected Klasse, Funktion
  und Property ist dokumentiert (Ausnahme: wirklich selbst-erklärende wie `getFoo`);
  `@param`/`@return` nur bei längeren Erklärungen, sonst Fließtext.
- Keine kryptischen Abkürzungen; lieber aussagekräftig und etwas länger.
- Kleine, fokussierte Dateien/Funktionen; Logik nicht in UI-Composables verstecken.
- **Wiederverwendete UI-Muster liegen als eigene Komponenten in `ui/components/`**
  (erstes Parameter `modifier: Modifier = Modifier`); in Composables keine vollqualifizierten
  Paketnamen inline, sondern Imports.
- **Toter Code wird entfernt statt aufgehoben** (Template-Reste, ungenutzte Methoden, doppelte
  Singleton-Pfade). Datei-/DB-IO läuft nie auf dem Main-Thread (`Dispatchers.IO`).

## Import-Formate (Entscheidung 2026-11-21)

- **CSV = Hauptformat** ( jede Tabellenkalkulation exportiert CSV mit einem Klick ).
  UI-Text: „CSV-Datei laden“. XLSX: Nutzer kurz anleiten „Speichern unter → CSV" (POI wäre zu schwer).
- **Markdown-Checkboxen = zweites Format** (von Hand tippbar, auch per „Text einfügen" ohne Datei):
  `## Frage?` als Überschrift, Optionen als `- [ ] falsch` / `- [x] richtig` (GFM-Tasklist-Konvention).
- **JSON = unsichtbarer Fallback** (Auto-Erkennung, nicht in der UI bewerben).
- Anki (.apkg/.txt) später optional.

## UI/Design-Best-Practices (verbindlich – Figma-to-Compose & Barrierefreiheit)

Zielgruppe: **Jugendliche UND ältere Nutzer:innen** → besonders wichtig: Barrierefreiheit
(große Schrift skalierbar, hoher Kontrast, TalkBack, Touch-Ziele ≥ 48 dp).

- **Keine hartkodierten Werte in Composables:** Farben nur über `MaterialTheme.colorScheme`
  (bzw. zentrales `ExtendedColors` via `CompositionLocalProvider`), Typo nur über
  `MaterialTheme.typography`, Radien über `MaterialTheme.shapes`.
- **Zentrales Spacing-System** (8-dp-Grid: 4/8/16/24 dp), keine einzelnen `Spacer` für Abstände
  → `Arrangement.spacedBy(X.dp)` in `Row`/`Column`.
- **Layout:** Figma-Auto-Layout → `Column`/`Row`/`Box`. Keine festen Breiten;
  `fillMaxWidth()`, `weight(1f)`, `BoxWithConstraints`/`WindowSizeClass` (Smartphone + Tablet).
- **Edge-to-Edge:** immer System-Insets beachten (`Scaffold`-`innerPadding`,
  `statusBarsPadding()`, `navigationBarsPadding()`).
- **Komponenten:** Atomic Design in `ui/components/`; Slot-API (`content: @Composable () -> Unit`);
  jedes öffentliche Composable: erster Parameter `modifier: Modifier = Modifier`, ans Root weitergeben.
- **Icons:** Vektoren (`Icon(imageVector = …)`); `contentDescription = null` bei dekorativ,
  sinnvoller String bei interaktiv (TalkBack).
- **Previews:** pro Screen/Komponente `@Preview` in Light **und** Dark
  (`uiMode = UI_MODE_NIGHT_YES`) **und** großer Schrift (`fontScale = 1.5f`).

## Design-Inspiration (lizenzrechtlich sauber, 2026-11-21)

- **Material 3 Expressive** (m3.material.io – Googles quelloffenes Design-System, Apache-2.0):
  kräftige Farben, kontrastreiche Shapes, große Typo-Skala, Motion.
- Open-Source-Apps nur als **Screenshots/Ideen** ansehen, nie Code kopieren:
  AnkiDroid (GPL-3.0 – sogar lizenzkompatibel), FlashCardPro (MIT), loopky (MIT), newquiz (Apache-2.0).
- Unser Look: eigene Umsetzung im M3-Expressive-Geist – Indigo-Primary #4361EE,
  Amber-Akzent #F5A623, Teal #00897B, große pill-förmige Buttons (56 dp, Radius 28),
  Header-Bereiche, Karten mit 16 dp Radius, Level-Chips als gefüllte Tonal-Chips.
- **Antwort-Animation (Feature-Idee 2026-11-21):** Nach dem Beantworten fliegt die
  Fragenkarte animiert in den passenden Level-Chip (L0..L4) – im FigCraft-Mockup als
  eigener Frame „03b" gezeigt; in Compose später z. B. per shared-element/animateBounds.
- **Ergebnis teilen (Feature-Idee 2026-11-21):** Nach beendeter Lernrunde „Ergebnis teilen"
  → Share-Card als Bild (Score, Streak, App-Icon/Branding) erzeugen und über den Android-
  ShareSheet (`ACTION_SEND`, Bild) teilen – die üblichen Kanal-Icons (WhatsApp, Instagram …)
  kommen automatisch aus dem System-Share-Sheet als Wiedererkennungsfaktor.

## Feature-Ideen für beide Seiten (Creator & Lernende)

**Ersteller:innen von Fragen-Sets:**
- Vorlagen (CSV + Markdown-Checkboxen) in der App anzeigen/kopierbar + „Beispiel-Set"
- Import-Vorschau vor dem Speichern (geparste Fragen, Warnungen mit Zeilennummer, Set-Name editierbar)
- Duplikat-Erkennung beim Re-Import (Dialog: ersetzen / ergänzen / abbrechen)
- Set exportieren/teilen (CSV oder Markdown per ShareSheet) ✅ 2026-11-27 (Datei via FileProvider)
- **Transfer auf anderes Gerät (AirDrop-ähnlich)** – Stufenplan in `docs/speicher-design.md` §8:
  Stufe 0 fertig (ShareSheet → Quick Share/WhatsApp + SAF-Import + Text einfügen); als Nächstes **Stufe 1:
  QR-Code-Transfer** (zxing + CameraX, Apache-2.0, CAMERA-Permission); Stufe 2: Mini-LAN (experimentell)
- „Text einfügen" statt Datei (Markdown direkt aus WhatsApp/Notizen einfügen)

**Lernende (Anwender:innen):**
- Tägliche Erinnerung (lokale Notification, kein Konto nötig)
- Streak & einfache Statistik („heute gelernt“, Serie) – motivierend
- **Richtigkeitsquote + Ø Antwortzeit pro Set** ✅ umgesetzt 2026-11-27 (Nutzer-Idee 2026-11-22):
  gemessen im Quiz (Uhr per DI), gespeichert in `level_states` (Room v2), angezeigt als Statistik-Card
  im Set-Detail + Ø Zeit auf der Summary – Details `docs/speicher-design.md` §8
- Fortschritt pro Set sichtbar (Level-Verteilung als Balken)
- „Nur fällige Fragen" vs. „alles üben"
- Antwort-Animation + optionale Sounds
- Offline, keine Werbung, kein Konto, keine Cloud (Datenschutz bei Minderjährigen!)
- Dunkelmodus + große Schrift (Systemeinstellungen respektieren) – bereits umgesetzt

## GUI-Abbild-Regel (abgesprochen 2026-11-21)

- Nach **erfolgreichen Änderungen an der GUI** der App kommt ein **Abbild** (Screenshot /
  Render der Screens) in den FigCraft-Ordner `../test-v1-figcraft/` (z. B. `screenshots/`)
  und/oder als Bild-Layer im FigCraft-Dokument – dort wird die UI weiterbearbeitet.
- Umgekehrt: Exporte aus FigCraft laufen über `../sync-figcraft-to-android.sh` zurück ins `res/`.

## Rechtliches / Lizenzen (abgesprochen 2026-11-21 – sehr wichtig)

- **App-Code = GNU GPL-3.0** (`LICENSE`, offizieller Text; GitHub-Lizenz: gpl-3.0).
  Copyleft: Weitergaben nur unter GPL. Kompatibel mit Apache-2.0-Bibliotheken (einseitig).
- **Nur legal nutzbarer Code**: Bibliotheken nur mit offenen Lizenzen (Apache-2.0, MIT, BSD …).
  Verwendete Libs hier: Jetpack/Compose/Room/DataStore/Navigation/Lifecycle = Apache-2.0.
- **Kein fremder Code kopieren**, außer die Lizenz erlaubt es ausdrücklich.
- Keine proprietären APIs/Snippets übernehmen. Eigener Code oder Open Source (mit Lizenzhinweis).
- **CREDITS.md pflegen**: Jede neue Bibliothek mit Name, Version, Lizenz, Link eintragen
  (Namensnennung/Pflichtangaben der Lizenz, z. B. Apache-2.0-Copyright-Hinweise).

## Autonomie-Vereinbarung (2026-11-28, Nutzer)

- Ich darf **eigenständig an der App arbeiten** (neue Features, Fixes, Doku, Tests, CI) bis das Session-Budget
  (~60 $) aufgebraucht ist. Token-Budget wird serverseitig verwaltet – es gibt keine JSON dafür; diese
  Vereinbarung hier ist die verbindliche Dokumentation.
- **Gilt NUR für dieses Projekt in diesem Ordner** (`/stuff/opencode/android`, Repo `test-v1` + `test-v1-figcraft`).
  **Kein Root-Zugriff, keine anderen Ordner/Projekte, keine System-Installationen** – außerhalb dieses Ordners
  wird grundsätzlich nichts angefasst.
- **Einbehaltene Regeln dabei (unverändert verbindlich):** lokal committen jederzeit; **Push nur bei
  Meilensteinen nach kurzer Rückfrage**; **vor jeder Installation (npm/apt/pip/neue Gradle-Deps) erst fragen**;
  CI muss grün bleiben – **niemals pushen, wenn CI lokal nicht grün simuliert wurde** (Mail-Sturm vermeiden!);
  tmp/ nur Scratch, nie Secrets; Keystore nie committen.
- Offene Punkte stehen in `docs/speicher-design.md` §8 (wachsender Plan).

## Nebenprojekt-Regel (verbindlich – User 2026-11-29)
- QuizBit ist ein **Nebenprojekt** – **keine Mails, keine Support-Anfragen, keine Benachrichtigungen an den Nutzer**.
- Bugs/Feedback laufen **ausschließlich über GitHub-Issues** (`nedab/quizbit`), die ich (Agent) auswerte.
- In-App „Bug melden“ verweist daher auf GitHub Issues (bzw. Vorlage ohne Empfänger) – nie mailto an den Nutzer.

## Session-Start: GitHub ZUERST (verbindlich – User 2026-11-28)

- Zu **Beginn jeder Session** zuerst `gh issue list` + `gh pr list --repo nedab/quizbit` checken und dem Nutzer melden.
- **Issue-Fixes haben Vorrang vor Optimierungen/neuen Features** (User 2026-11-28: „Fixen von Issues ist wichtiger als Optimierung“).
- Reihenfolge also: 1) Issues/PRs checken & melden, 2) offene Issues fixen, 3) dann Features/Optimierung aus §8.

## Push/Release nur nach Rückfrage (verbindlich – User 2026-11-29)
- **Vorerst keine Pushes**: Verbesserungen werden lokal gesammelt; Push nur auf ausdrückliche Rückfrage des Nutzers.
- **Release (v0.5.x) erst nach den Verbesserungen und nur nach Rückfrage** – `scripts/release.sh` nur nach OK.

## Git-Workflow (abgesprochen)

- Lokale Commits jederzeit OK (lokale Sicherung).
- **Push nach GitHub nur in größeren Abständen / bei Meilensteinen** und nach kurzer
  Rückfrage – nicht nach jedem Mini-Commit.

## Verwandte Verzeichnisse (außerhalb dieses Repos)

- `../test-v1-figcraft/` – FigCraft-Design-Projekt (Mockups der App-Screens).
  Scripts in `../`: `figcraft.sh` (startet FigCraft-GUI + Control-Server Port 9886),
  `stop-figcraft.sh`, `sync-figcraft-to-android.sh` (export/res → app/src/main/res).
  MCP in `../opencode.json`: `figcraft-cli mcp --attach 9886`
  (lesen: figcraft + android; schreiben: android + figcraft).
