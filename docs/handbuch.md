# Handbuch – QuizBit 🃏

*Für Nutzer:innen – in einfacher Sprache.*

## Karteikasten & eigene Fragen (auch mit KI)

QuizBit nutzt ein Karteikasten-System (Level L0–L4): Neue Fragen starten in L0, richtige Antworten steigen ein Level auf (bis L4), falsche fallen zurück auf L0. Du erstellst eigene Fragen-Sets als CSV/Markdown (Vorlage im Menü) – **auch mit KI**: lass dir Fragen zu einem Thema generieren, füge sie in die Vorlage ein, lade sie in die App. Oder lade fertige Sets aus dem Community-Repo (Menü → „Mehr Fragen …“).

## Fragen-Sets online (GitHub)

Sets liegen im Community-Repo [nedab/quizbit-sets](https://github.com/nedab/quizbit-sets). Dateinamen folgen dem Schema `thema__q<qr>__v<version>__<niveau>.csv` – z. B. `dsgvo__q2__v2__b1.csv` = DSGVO, 2 QR-Codes, Version 2, Niveau B1. In der App siehst du pro Set: Name, Sprache, Fragenzahl, QR-Anzahl, Version und Niveau (Detailansicht per Info-Icon). Eigene Sets kannst du per PR beisteuern (siehe CONTRIBUTING.md im Sets-Repo).

## Was ist das?

Eine kostenlose App zum Lernen mit Fragen-Sets. Du lädst Fragen (z. B. als CSV-Datei),
und die App stellt sie dir eine nach der anderen. **Richtig beantwortete Fragen wandern
in höhere Level (L1–L4) und kommen seltener dran; falsch beantwortete fallen zurück auf L0.**

Alles läuft **offline auf deinem Gerät** – kein Konto, keine Werbung, keine Cloud.

Oben siehst du immer, wo du gerade bist (z. B. **Meine Sets › Mathe › Quiz**) – tippe auf einen
e früheren Punkt, um zurückzuspringen.

## Fragen laden (Set importieren)

1. Tippe auf **„CSV-/Markdown-Datei laden“** und wähle eine Datei – oder
2. **„📋 Text einfügen“** (Markdown oder CSV direkt aus WhatsApp/Notizen einkleben), oder
3. **„▶ Beispielfragen laden …“** – Dialog mit Beispielen: 📘 Allgemeinwissen, 🧮 Mathe mit LaTeX,
   🌊 Erdkunde: Nordsee, 🛢️ Chemie: Erdöl (jeweils Hauptschulniveau Niedersachsen).

Vor dem Speichern kommt eine **Vorschau**: Set-Name (änderbar), Anzahl Fragen, Hinweise.
Danach „Importieren“. Gibt es das Set schon, fragt die App: **Ersetzen / Ergänzen / Abbrechen**.

### CSV-Format (z. B. aus Excel / Google Sheets)

```
Set;Thema;Frage;Opt1|Opt2|Opt3;Richtige Antwort
"Mathe 7a";"Grundrechenarten";"Was ist 7 x 8?";"54|56|63";56
```

- Trennzeichen `;` oder `,` wird automatisch erkannt; Kopfzeile mit „Frage“ wird übersprungen.
- Optionen mit `|` trennen (max. 3). Antwort = Text der richtigen Option **oder** 1-basierte Nummer.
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
(Bruch als `3/4`, Mal als Punkt `·`, Wurzel `√`, Hochstellung `x^2` …).

## Lernen (Quiz)

- Auf dem Start tippe **„▶ Heute lernen: {Set}“** – direkt ins Quiz (1 Klick).
- Runde = max. 10 Fragen, niedrige Level zuerst. Fortschrittsbalken + Level-Chips (L0–L4) oben.
- Antworten A/B/C; nach der Antwort: grün/rot + „Richtig/Falsch“ (und die richtige Antwort).
- **🔥 Streak** oben auf dem Start: wie viele Tage in Folge du gelernt hast. Zählt nur, wenn
  Fragen **nicht schon alle auf L4** sitzen – im Set-Detail steht dann
  „✅ Alle Fragen sitzen (L4) – zählt nicht mehr zum Streak“.

## Sets verwalten

- Liste: alle Sets mit Fragenanzahl. Oben: Filter-Chips („Alle“ + Sammlungen).
- Auf ein Set tippen → Detail: Level-Verteilung (L0–L4), **Statistik** (Antworten, Richtig-Quote,
  Ø Antwortzeit), QR-Info („Als QR teilbar: N Code(s)“).
- **„Quiz starten (alle Fragen)“** oder **„Nur fällige Fragen (L0–L1: n)“** – die zweite Option übt nur
  neue/wenig gelernte Fragen (schneller Flow im Alltag).
- Sammlung zuordnen, Set exportieren/teilen (CSV-Datei, Markdown oder QR-Code(s)), Set löschen
  (ganzes Set oder nur bestimmte Level, mit Sicherheitsabfrage).

## Auf ein anderes Gerät übertragen (lokal, ohne Internet)

- **Datei teilen**: Set-Detail → Exportieren → CSV/Markdown → Share-Sheet wählt z. B.
  **Quick Share** (Android), WhatsApp, E-Mail. Auf dem anderen Gerät: Datei laden (SAF) oder Text einfügen.
- **QR-Code**: Set-Detail → Exportieren → „Als QR-Code(s)“ zeigt die Codes (bei größeren Sets mehrere,
  automatisch weiter; im Set-Detail steht „Als QR teilbar: N Code(s)“). Anderes Gerät: Start-Screen →
  **„📷 QR-Code scannen“** (Kamera-Berechtigung nötig) → alle Codes scannen → Vorschau → Importieren.
- **Sehr große Sets**: Datei-Transfer per Share-Sheet reicht. Wer öfter große Dateien lokal tauscht:
  die kostenlose Open-Source-App **LocalSend** (Apache-2.0, localsend.org) – offline im selben WLAN.

## Sammlungen

Menü (⋮) oder 📂 oben → „Sammlungen“: anlegen/löschen (Sets bleiben erhalten). In der Setliste
filtern die Chips oben („Alle“ + jede Sammlung).

## Menü / Einstellungen (⋮ oben rechts)

- **Darstellung**: System folgen / Hell / Dunkel
- **Tägliche Erinnerung um 18 Uhr** (lokale Benachrichtigung; auf Android 13+ fragt die App einmalig
  nach der Berechtigung „Benachrichtigungen")

- **Darstellung**: System folgen / Hell / Dunkel (Dark Mode)
- Sammlungen verwalten
- Über & Lizenz – dort steht auch **Version + Build** (z. B. „Version 1.0 · Build 1“)

## Datenschutz & Lizenz

Alles bleibt lokal auf deinem Gerät. Kein Konto, keine Werbung, keine Tracker.
Einzige Berechtigung: **Kamera** nur fürs QR-Scannen.
Freie Software unter **GNU GPL-3.0** – Quellcode, `LICENSE` und `CREDITS.md` im Repository.

## Technische Doku

- Architektur & Phasenplan: `docs/speicher-design.md`
- Entwicklungstagebuch („Warum“-Entscheidungen): `docs/JOURNAL.md`
- API-Doku (KDoc via Dokka): `./gradlew :app:dokkaHtml`
- Lizenzen der Bibliotheken: `CREDITS.md`
