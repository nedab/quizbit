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

## Offene Bugs (2026-11-21)

- **CSV-Laden über Datei-Picker** meldet im Emulator: „erste Zeile hat keine …“
  (vermutlich: UTF-8-BOM am Dateianfang oder Spaltennamen nicht erkannt).
  Zu prüfen in Phase 5: BOM strippen (`\uFEFF` entfernen), Delimiter robuster,
  Fehlermeldung mit den erkannten Spaltennamen. Reproduktion: beliebige CSV per Picker laden.
