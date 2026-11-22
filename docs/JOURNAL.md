# JOURNAL – Entwicklungstagebuch Lernkarten-Quiz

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

- Alles gepusht: `nedab/test-v1` main = aktuell (0 unpushed). Design-Repo `test-v1-figcraft` lokal committet (kein Remote – bei Bedarf morgen `gh repo create` + push mit OK).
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

## Offene Bugs (2026-11-21)

- **CSV-Laden über Datei-Picker** meldet im Emulator: „erste Zeile hat keine …“
  (vermutlich: UTF-8-BOM am Dateianfang oder Spaltennamen nicht erkannt).
  Zu prüfen in Phase 5: BOM strippen (`\uFEFF` entfernen), Delimiter robuster,
  Fehlermeldung mit den erkannten Spaltennamen. Reproduktion: beliebige CSV per Picker laden.
