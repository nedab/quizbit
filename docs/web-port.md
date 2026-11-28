# Web-App fürs Smartboard – **AUF EIS** (User 2026-11-28) – Notizen kept 2026-11-28

**User-PS:** Erstellen/Speichern „auf dem Smartboard unmöglich" – stimmt so nicht ganz: in einer
Browser-PWA liegt ALLES lokal (IndexedDB/localStorage), kein Admin nötig. Bestehende Sets anzeigen
 UND lokal bearbeiten/erstellen geht im Browser genauso. Import dann per Browser-File-Picker (kein SAF).

## Machbarkeit (Schätzung)
- **Ja, als KMP-Wasm-PWA** (Compose Multiplatform Web, 2026 stabil): läuft im Smartboard-Browser,
  komplett offline/lokal, „zum Homescreen hinzufügen" ohne Admin.
- Aufwand: **1–2 Wochen** Portierung, weil Android-APIs ersetzt werden müssen:
  - Room → SQLDelight (wasm, Apache-2.0) oder DataStore allein
  - Hilt → Koin (MIT); SAF → `<input type=file>`; CameraX/QR-Scan → `getUserMedia`; AlarmManager → Web Notifications
  - UI (Compose) bleibt weitgehend gleich – unsere ui/ + data-Schichten sind sauber getrennt.
- QR-Transfer zwischen Geräten: im Browser per WebRTC/getUserMedia-Scan oder URL-Sharing (lokal/LAN).
- Lizenz: alles GPL-kompatibel (Apache-2.0/MIT).

## iOS
- KMP + Compose Multiplatform → iOS ohne Lizenzkosten; Build braucht macOS/Xcode (Mac-CI ~20 $/Monat);
  App-Store-Distribution 99 $/Jahr Apple Developer (Pflicht).
