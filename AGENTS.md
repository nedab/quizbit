# AGENTS.md – Projekt-Gedächtnis „Lernkarten-Quiz" (test-v1)

Dieses File ist das dauerhafte Gedächtnis des Projekts. Jede neue OpenCode-Session
in diesem Verzeichnis lädt es automatisch (und auch ACP-Sessions aus Android Studio).
**Vor jeder Arbeit hier kurz lesen, nach jeder Arbeit aktualisieren.**

## Was ist das Projekt?

Android-App **„Lernkarten-Quiz"** (Jetpack Compose, Material 3), Paket
`com.example.android_app_test_v1`. Nutzer laden Fragen per CSV/JSON (SAF-Dateipicker)
und lernen sie im Karteikasten-System (Leitner).

- **Master-Plan:** `docs/speicher-design.md` (Phasen 0–6 mit Checkboxes, Sicherheitskonzept,
  Dateiformat-Spezifikation). Vor Arbeiten Plan lesen, danach Checkboxen aktualisieren.
- **Aktueller Stand:** Phase 0 (Plan) erledigt. Phase 1 (Room-Datenmodell) als Nächstes.
- **GitHub:** `nedab/test-v1` (privat, Branch `main`). `gh auth setup-git` ist eingerichtet.
- **Build/Test:** `./gradlew assembleDebug`, `./gradlew testDebugUnitTest`.

## Getroffene Entscheidungen (verbindlich, nur mit Absprache ändern)

1. **L-Bereiche** statt „Kasten K1..K5": **L0 = Sammelbecken** für alle neuen Fragen,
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
6. **Persistenz:** Room-DB mit `QuestionSetEntity`, `QuestionEntity` (mit `category`),
   `BoxStateEntity` (box 0..4 = L0..L4), `CollectionEntity`; IDs als UUID (nicht hashCode).
   DataStore (Preferences) für Settings. Löschen kaskadiert (Set → Fragen → Kastenstände).
7. **Architektur:** MVVM + Repository + Room + Flow + Navigation Compose;
   Pakete `data/`, `ui/`, `model/`. Parser-Unit-Tests (Limits, Injection, bösartiges JSON).
8. **Sprache:** App-Texte und Code-Kommentare auf **Deutsch**, einfache Sätze,
   Zielgruppe zuerst **Jugendliche** (kurz, aktiv, Emojis).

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
