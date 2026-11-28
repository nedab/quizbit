# Release-Workflow für QuizBit (Vorschlag 2026-11-28 – vor dem ersten Release)

## Branching & PRs (statt direkter Pushes auf main)
- `main` = geschützt (GitHub Branch Protection: PR + CI grün erforderlich).
- Features auf `feature/<name>` → PR → Review (Mensch) → merge.
- Hotfixes auf `hotfix/<name>` → PR.
- Ab jetzt: keine direkten Pushes auf main mehr (CI ist das Gate).

## Versioning & Releases
- SemVer: bis 1.0 ist die App **0.x (aktuell v0.5.0 = early/alpha; v1 = präsentierfähig)**, danach `v1.0.0`, `v1.1.0`, …
- **One-Command-Release:** `scripts/release.sh 0.6.0 "Notiz"` – setzt versionName, führt lokal den Green-Gate
  (assembleDebug + tests + lint + signiertes assembleRelease) aus, committet, taggt `vX.Y.Z`, pusht main+Tag
  (CI-Job `release-build` baut unsigned Artefakte) und legt das **GitHub Release mit der signierten APK** an.
  Nie pushen ohne lokalen grünen Gate (Mail-Sturm-Regel).
- Changelog automatisch aus Commit-Messages (conventional commits: `feat:`, `fix:`, `docs:`, `chore:`).

## CI-Gates (schon da + neu)
- ci.yml: tests + lint + detekt + bundleRelease auf jedem PR/push.
- **NEU:** Tag-Push → Release-Job (AAB/APK + GitHub Release).
- **NEU:** Dependabot (`.github/workflows/../dependabot.yml`) für Gradle-Android-Deps + GitHub Actions → wöchentliche PRs, OSV-Scan in security.yml fängt CVEs.
- security.yml: OSV-Scan wöchentlich (haben wir) + dependency-check mit NVD-Key.
- Optional später: Kover-Coverage-Gate, gitleaks (keine Secrets im Repo – keystore gitignored ✓).

## Sicherheit & Rechte (bereits gut, Audit 2026-11-28)
- Nur 2 runtime-Permissions, beide optional: CAMERA (QR-Scan), POST_NOTIFICATIONS (Erinnerung, default aus).
- Kein Internet/Location/Storage-Zugriff; SAF + FileProvider; keine Nutzdaten in Logs.
- Dependency Verification (sha256) + OSV 0 CVEs + R8/minify + Backup-Regeln.

## Distribution (Reihenfolge)
1. GitHub Release v1.0.0 mit signierter APK (kostenlos, GPL-konform).
2. F-Droid (gratis) – Unterlagen in `fdroid/` + `docs/f-droid.md`.
3. Play Store (25 $ einmalig) – nur wenn gewünscht; Data-Safety in `docs/play-console.md`.
4. Wiki-Seiten pushen (Repo public, Wiki enabled).

## Vor jedem Release (Checkliste)
- [ ] CI grün auf main (tests, lint, detekt, bundleRelease)
- [ ] `assembleRelease` lokal crashfrei auf Emulator getestet
- [ ] Doku aktuell (README, handbuch, JOURNAL)
- [ ] Version gebumpt (versionCode/Name), Tag gesetzt
- [ ] Privacy-Policy-URL steht (Play), Permissions begründet
