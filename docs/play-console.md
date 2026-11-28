# Google Play Console – Vorbereitung (2026-11-28)

Repo ist noch **privat** → Wiki/Store-Listing später nach Public. Diese Datei ist die Arbeitsgrundlage.

## App-Details
- Name: **QuizBit**
- Kurzbeschreibung (80 Z.): „Offline-Lernkarten-App: Fragen-Sets importieren (CSV/Markdown), Level-System L0–L4, Streak, Statistik, QR-Transfer aufs andere Gerät. Kein Konto, keine Werbung."
- Langbeschreibung (max 4000 Z.): siehe `README.md` Features + `docs/handbuch.md`.
- Kategorie: **Bildung (Educational)**; Content-Rating: Educational, keine UGC, keine Werbung, keine In-App-Käufe.
- Kontakt: nedab (Entwickler-E-Mail im Console-Konto hinterlegen).

## Data Safety (Play)
- **Datenerhebung: NEIN** („no data collected") – App arbeitet vollständig offline.
- **Permissions mit Begründung:**
  - `CAMERA` – nur für „QR-Code scannen" (Set von anderem Gerät empfangen). Wird zur Laufzeit abgefragt, nur wenn der Nutzer scannt. Daten verlassen das Gerät nicht.
  - `POST_NOTIFICATIONS` (ab Android 13) – nur für die optionale tägliche Lern-Erinnerung (18 Uhr, lokal). Wird nur abgefragt, wenn der Nutzer die Erinnerung aktiviert.
- Keine standortbezogenen/personenbezogenen Daten, keine Werbung, kein Tracking, kein Konto.
- **Privacy-Policy-URL nötig** (auch bei „no data collected"): Entwurf siehe unten – auf eigener Domain/Repo-Page hosten (z. B. GitHub Pages der Doku) und in der Console eintragen.

### Privacy-Policy-Entwurf (kurz)
> QuizBit ist eine Offline-App. Es werden keine personenbezogenen Daten erhoben, gespeichert oder übertragen. Die App benötigt keine Internetverbindung.
> Berechtigungen: Kamera nur für den QR-Code-Scan (optional); Benachrichtigungen nur für die optionale tägliche Erinnerung (lokal, 18 Uhr). Alle Daten (Fragen-Sets, Fortschritt, Einstellungen) liegen ausschließlich lokal auf dem Gerät (SQLite/DataStore) und werden über Android-Backup gesichert (allowBackup).
> Lizenz: GNU GPL-3.0 – Quellcode: github.com/nedab/quizbit. Kontakt: <Entwickler-E-Mail>.

## Permissions-Audit (Vertrauen – bewusst wenig Rechte, 2026-11-28)
Nur 2 runtime-Permissions, beide optional und begründet (siehe `docs/f-droid.md`):
- `CAMERA` – nur QR-Scan (`uses-feature required=false`, App läuft ohne Kamera)
- `POST_NOTIFICATIONS` – nur optionale Erinnerung (default aus)
Kein Internet, keine Location, kein direkter Storage-Zugriff (SAF/FileProvider).

## Vertrieb ohne Play-Gebühr
- **F-Droid** (gratis, GPL-ideal): Unterlagen vorbereitet – `fdroid/metadata/com.nedab.quizbit.yml`, Anleitung `docs/f-droid.md`.
- **GitHub Releases**: APK kostenlos veröffentlichbar (`gh release create vX app-release.apk`); Source im selben Repo = GPL-konform.
- Web-App (Smartboard) auf Eis (User 2026-11-28, `docs/web-port.md`).

## Release
- Signiertes AAB: `./gradlew :app:bundleRelease` (Keystore lokal via keystore.properties, nie im Repo).
- Vor Publish: Release-APK auf Gerät testen (crashfrei ✓ 2026-11-27), targetSdk 37, 64-bit ✓.
- Interne Test-Tracks zuerst (Internal Testing), dann Production.

## Offene Punkte
- [ ] Repo public machen (oder Wiki aktivieren) → Wiki-Seiten aus `../tmp/wiki-staging/` pushen
- [ ] Privacy-Policy-URL hosten + in Console eintragen
- [ ] Screenshots für Store-Listing (aus `../test-v1-figcraft/screenshots/`)
- [ ] App-Signing durch Google Play verwaltet (empfohlen) – Keystore dann nur lokal
