# Security-Audit QuizBit (2026-11-28, vor v0.5.1)

Anlass: User-TODO „niemand darf über Injection Schadcode einschleusen – Import gründlich prüfen“ + „andere Einfallstore checken“.

## Ergebnis: keine ausführbare Code-Injection möglich
Die App liest ausschließlich **reinen Text** (CSV/Markdown/JSON/QR-Strings) und rendert ihn
per Compose-`Text` bzw. eigenem Math-Renderer. **Kein WebView, kein JavaScript, kein HTML, keine dynamische Code-Ausführung**.

## Import-Pfad (Datei via SAF, Text einfügen, QR-Scan)
| Vektor | Maßnahme | Status |
|---|---|---|
| Datei nur über SAF (kein Storage-Permission) | `OpenDocument` | ✅ |
| Dateigröße vor dem Lesen | `OpenableColumns.SIZE` + `MAX_CONTENT_CHARS` (5 MB) | ✅ |
| Zeilenlimit | `MAX_LINES` 20.000 | ✅ |
| Fragenlimit | `MAX_QUESTIONS` 5.000 | ✅ |
| Feldlänge | `MAX_FIELD_CHARS` 2.000 (sanitize bei CSV **und** JSON **und** Editor) | ✅ (Editor-Cap nachgereicht v0.5.1) |
| Optionen | min 2, max 3 | ✅ |
| CSV-Formel-Injection (`= + - @`) | `'`-Prefix via `sanitize` | ✅ + Tests |
| JSON StackOverflow | eigener `SimpleJson` mit `MAX_DEPTH` 64 | ✅ + Tests |
| UTF-8 BOM | wird gestrippt | ✅ |
| Lesen auf Main-Thread | `Dispatchers.IO` + suspend | ✅ |
| Fehler | `ParseResult.Error` in Klartext, nie Roh-Exception | ✅ |

## QR-Transfer (Scan von fremdem Gerät)
- Protokoll-Check in `parseChunk` (Präfix, Indizes, Konsistenz) | ✅ |
- **NEU v0.5.1:** Chunk-Größe ≤ 4.096 hex (`MAX_CHUNK_HEX`), Sequenz ≤ 512 Teile (`MAX_TOTAL_PARTS`), Inflate-Output-Cap 8 MB (`MAX_INFLATED_BYTES`, Zip-Bomb-Guard) | ✅ + 2 Tests |
- Danach nochmal voller Parser-Limit-Durchlauf | ✅ |

## Math-Renderer (`$…$`)
- eigener Parser, `MAX_DEPTH` 32, bei Fehler Klartext-Fallback – kein JS | ✅ + Tests |

## Weitere Einfallstore (geprüft)
- **WebView/JS**: nicht vorhanden ✅
- **SQL-Injection**: Room generiert parameterisierte Queries ✅
- **Pfadtraversal beim Export**: Dateiname wird sanitized (`[^A-Za-z0-9._-]` → `_`) ✅
- **FileProvider**: nur `cache-path export/` + `share/` freigegeben ✅
- **Exporte Receiver**: `exported="false"`, nur protected/custom Actions; PendingIntents `FLAG_IMMUTABLE` ✅
- **Deep Links**: keine `VIEW`-Intent-Filter exportiert (nur Launcher) ✅
- **Logs**: keine Nutzdaten (`Log` ohne Inhalte) ✅
- **Secrets**: Keystore + `keystore.properties` gitignored, außerhalb des Repos; Dependency Verification (sha256) aktiv ✅
- **Release**: R8/minify + shrinkResources + ProGuard-Keeps ✅
- **Berechtigungen**: nur CAMERA + POST_NOTIFICATIONS, beide runtime & optional ✅
- **Backup**: `allowBackup` mit backup/data_extraction_rules (nur eigene App-Daten) ✅

## Tests
75/75 grün, inkl. Parser-Injection, JSON-Tiefe, QR-Caps (neu), Exporter-Roundtrip.
