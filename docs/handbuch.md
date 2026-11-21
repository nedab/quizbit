# Handbuch – Lernkarten-Quiz

*Für Nutzer:innen – in einfacher Sprache.*

## Was ist das?

Eine kostenlose App zum Lernen mit Fragen-Sets. Du lädst Fragen (z. B. als CSV-Datei),
und die App stellt sie dir eine nach der anderen. **Richtig beantwortete Fragen wandern
in höhere Level (L1–L4) und kommen seltener dran; falsch beantwortete fallen zurück auf L0.**

Alles läuft **offline auf deinem Gerät** – kein Konto, keine Werbung, keine Cloud.

## Fragen laden (Set importieren)

1. Tippe auf **„CSV-/Markdown-Datei laden“** und wähle eine Datei.
2. Oder tippe auf **„▶ Beispielfragen laden“** (bzw. „🧮 Beispiel: Mathe mit LaTeX“).

### CSV-Format (z. B. aus Excel / Google Sheets)

```
Set;Thema;Frage;Opt1|Opt2|Opt3;Richtige Antwort
"Mathe 7a";"Grundrechenarten";"Was ist 7 x 8?";"54|56|63";56
```

- Trennzeichen `;` oder `,` wird automatisch erkannt; Kopfzeile mit „Frage“ wird übersprungen.
- Optionen mit `|` trennen (max. 3).
- Antwort = Text der richtigen Option **oder** 1-basierte Nummer.
- `Set` und `Thema` sind optional (ohne Set-Spalte heißt das Set wie die Datei).
- In Excel/Sheets: *Datei → Speichern unter → CSV*.

### Markdown-Format (zum Eintippen)

```markdown
## Was ist 7 x 8?
- [ ] 54
- [x] 56
- [ ] 63
```

### Mathe mit LaTeX

Formeln in `$…$` werden als Mathe angezeigt, z. B. `Was ist $\frac{3}{4} + \frac{1}{4}$?`

## Sets verwalten

- In der Liste auf ein Set tippen → Detail mit Level-Verteilung (L0–L4).
- **„▶ Quiz starten“** beginnt eine Runde (max. 10 Fragen, niedrige Level zuerst).
- **„🗑️ Set löschen“**: entweder das ganze Set – oder nur bestimmte Level
  (z. B. nur die neuen Fragen in L0 löschen, die gut gelernten behalten).

## Menü (⋮ oben rechts)

Beispielfragen laden, Infos & Lizenz (die App ist freie Software unter GPL-3.0).

## Datenschutz

Alles bleibt lokal auf deinem Gerät. Kein Konto, keine Werbung, keine Tracker.
Quellcode und Lizenz: `LICENSE` und `CREDITS.md` im Repository.

## Technische Doku

- Architektur & Speicher-Design: `docs/speicher-design.md`
- Entwicklungstagebuch („Warum“-Entscheidungen): `docs/JOURNAL.md`
- Lizenzen der Bibliotheken: `CREDITS.md`
