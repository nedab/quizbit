# F-Droid-Vertrieb für QuizBit (2026-11-28)

**Warum F-Droid:** komplett kostenlos (Play Store kostet 25 $ einmalig), OSS-freundlich, GPL-3.0 passt perfekt.

## Permissions-Audit (Vertrauen – bewusst wenig Rechte)
| Permission | Wann? | Runtime? | Begründung |
|---|---|---|---|
| `CAMERA` | nur beim QR-Scan-Button | ja, optional | Set von anderem Gerät per QR empfangen; `uses-feature required=false` (App läuft ohne Kamera) |
| `POST_NOTIFICATIONS` (ab API 33) | nur wenn Nutzer Erinnerung aktiviert | ja, optional, default aus | tägliche Lern-Erinnerung 18 Uhr, lokal |

Keine weiteren Permissions (kein Internet, keine Location, kein Storage – SAF/FileProvider statt direktem Zugriff).

## F-Droid einrichten (eigenes Repo – empfohlen für GPL-Projekt)
1. Eigenes F-Droid-Repo: dieses Repo `nedab/quizbit` + Ordner `fdroid/` (metadata + apk). `fdroid/metadata/com.nedab.quizbit.yml` ist vorbereitet.
2. Oder offizielles F-Droid: MR in `fdroid/fdroiddata` mit `metadata/com.nedab.quizbit.yml` (Inhalt siehe `fdroid/metadata/`).
3. Build: `./gradlew :app:assembleRelease` – signiert via keystore.properties (gitignored). F-Droid baut selbst aus Source (reproducible).
4. Update-Check: F-Droid scannt GitHub-Releases/Tags.

## APK auf GitHub veröffentlichen (ja, geht!)
- **GitHub Releases**: kostenlos, unbegrenzt für public Repos (Asset-Limit ~2 GB – unsere APK ~2,5 MB passt).
  → GPL-konform: Source im selben Repo + Release-APK als Asset.
  Vorgehen: Tag `v1.0.0` pushen, dann `gh release create v1.0.0 app/build/outputs/apk/release/app-release.apk --title "QuizBit v1.0.0" --notes "..."`.
- GitHub Pages (für Doku/Web später) auch kostenlos.

## Web-App (Smartboard)
- Auf Eis (User 2026-11-28) – siehe `docs/web-port.md`.
