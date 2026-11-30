# QuizBit für Lerngruppen – One-Pager (1 Seite)

**Die Idee:** Die Lerngruppe erstellt sich **selbst** Fragen-Sets (auch mit KI) und spielt sie gegenseitig – offline, ohne Konto, ohne Werbung.

## 1. Fragen-Set erstellen (am Handy oder PC)

CSV-Vorlage in der App: **Menü → „📋 CSV-Vorlage fürs PC …“ → kopieren oder als Datei teilen** (z. B. per WhatsApp an die Gruppe).

Format (einfach):

```csv
Set;Thema;Frage;Opt1|Opt2|Opt3;Richtige Antwort
"Klasse 7a Geschichte";"NS-Zeit";"Wann begann der Zweite Weltkrieg?";"1914|1939|1945";1939
```

- Trennzeichen `;`, Text in Anführungszeichen, Optionen mit `|` getrennt, Antwort = Text oder 1–3
- **Mind. 10 Fragen pro Set, gerne 20–30** – alle Antwortmöglichkeiten sollen **gleich lang/plausibel** sein (sonst ist die richtige Antwort erratbar)
- Mathe/Chemie mit `$…$`: `$7*8$`, `$\frac{1}{2} \cdot 10$` → `1/2 · 10`; `$H_2O$` → H₂O
- **Dateiname nach Schema:** `thema__q<QR-Anzahl>__v<version>__<niveau>.csv`, z. B. `geschichte-ns__q2__v1__b1.csv`
- **Auch mit KI:** „Generiere 20 Quizfragen (3 Optionen, eine richtig, gleich lange Optionen) als CSV zum Thema …“ → in Vorlage einfügen

## 2. In der App laden

**„CSV-/Markdown-Datei laden“** (Datei) oder **„Text einfügen“** (Text direkt aus WhatsApp/Notizen). Vor dem Speichern zeigt die App eine Vorschau mit Warnungen.

## 3. Sets teilen (zwischen Handys, ohne Internet)

- **QR-Code:** Set-Detail → „Als QR-Code(s)“ – anderes Gerät scannt („QR-Code scannen“) → Import-Vorschau. Kleine Sets = 1 Code.
- **Datei:** „Set exportieren/teilen“ → CSV/Markdown per WhatsApp/Mail/Threema.
- **Online (nur nach Zustimmung):** Menü → „🌐 Mehr Fragen …“ → 77 Community-Sets (u. a. Berufsschule, Feuerwehr, DSGVO, Musik-Quiz) oder eigene GitHub-Quelle.
- **Alle Sets sichern:** Menü → „Alle Sets sichern/teilen (ZIP)“ – Backup auf jedem Gerät wieder importierbar.

## 4. Lernen & Wettkampf

- Level-System L0–L4 (Karteikasten): richtig → Level +1, falsch → zurück auf L0
- Rundengröße wählbar (3/5/10/20), Runden pausierbar über Tage, „Fehler wiederholen“, Statistik pro Gast
- **Gäste & Rangliste:** pro Gerät mehrere Profile (z. B. „Anna“, „Ben“) – 🥇🥈🥉 lokal, Rangliste als Bild teilbar

## 5. Lehrkräfte: verteilen

- Dieses One-Pager als **PDF** (Repo: `docs/lerngruppen-handbuch.md`) oder **ausgedruckt auf Papier** verteilen
- Vorlage-CSV und Beispiel-Sets liegen im Repo / in der App
- Community-Sets zum Nachladen: [github.com/nedab/quizbit-sets](https://github.com/nedab/quizbit-sets) (Beiträge per PR willkommen – siehe CONTRIBUTING.md dort)

*QuizBit: GPL-3.0, offline, ohne Konto/Werbung. App: [github.com/nedab/quizbit](https://github.com/nedab/quizbit)*
