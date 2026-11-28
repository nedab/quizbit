# CREDITS / Lizenzhinweise

## Eigener Code

- **Lernkarten-Quiz (diese App)** – Copyright © 2026 nedab
  Lizenz: **GNU GPL-3.0** (siehe `LICENSE`). Freie Software: Nutzung, Änderung und
  Weitergabe nur unter den Bedingungen der GPL-3.0 (Copyleft – Weitergaben müssen
  ebenfalls unter GPL stehen).

## Verwendete Open-Source-Bibliotheken (Namensnennung / Lizenzhinweise)

Alle hier verwendeten Bibliotheken stehen unter einer freien Lizenz. Apache-2.0 verlangt,
dass Copyright- und Lizenzhinweise erhalten bleiben (verlinkt hier je Projekt):

| Bibliothek | Version | Lizenz | Projekt |
|---|---|---|---|
| Kotlin Standard Library | 2.2.10 | Apache-2.0 | https://kotlinlang.org |
| Jetpack Compose (UI, Material 3, BOM) | 2026.02.01 | Apache-2.0 | https://developer.android.com/jetpack/compose |
| androidx.core:core-ktx | 1.10.1 | Apache-2.0 | https://developer.android.com/jetpack/androidx |
| androidx.activity:activity-compose | 1.8.0 | Apache-2.0 | https://developer.android.com/jetpack/androidx |
| androidx.lifecycle (runtime, viewmodel-compose) | 2.11.1 | Apache-2.0 | https://developer.android.com/jetpack/androidx |
| androidx.room (runtime, compiler via KSP) | 2.8.5 | Apache-2.0 | https://developer.android.com/training/data-storage/room |
| androidx.datastore:datastore-preferences | 1.3.0 | Apache-2.0 | https://developer.android.com/topic/libraries/architecture/datastore |
| androidx.navigation3 (runtime, ui, type-safe NavKeys) | 1.2.2 | Apache-2.0 | https://developer.android.com/guide/navigation/navigation-3 |
| androidx.lifecycle:lifecycle-viewmodel-navigation3 (NavEntry-Decorators) | 2.11.1 | Apache-2.0 | https://developer.android.com/jetpack/androidx |
| Hilt (DI, via KSP) + hilt-navigation-compose | 2.60.1 / 1.3.0 | Apache-2.0 | https://dagger.dev/hilt |
| kotlinx-serialization-core (@Serializable NavKeys) | 1.9.0 | Apache-2.0 | https://github.com/Kotlin/kotlinx.serialization |
| Compose Material Icons Core (Icons.Default.*) + animation + window-size-class | via BOM | Apache-2.0 | https://developer.android.com/jetpack/androidx |
| zxing-core (QR-Code encode/decode für Geräte-Transfer) | 3.5.3 | Apache-2.0 | https://github.com/zxing/zxing |
| Nav3 ListDetailScene (Master-Detail zweispaltig, adaptiert aus dem offiziellen Recipe) | nav3-recipes main | Apache-2.0 | https://github.com/android/nav3-recipes |
| Tabler Icons (outline) – alle UI-Icons als Vector-Drawables (`res/drawable/ic_*.xml`, u. a. bell/star/rocket/chevron_down/qr/flame/chevron_right/home/settings/info/clipboard/flask/map/language/book/play/delete/share_variant/folder_open/check/plus/close/chevron_right/upload/quiz/launcher_background/launcher_foreground) | master | **MIT** (Nutzungsrecht: frei, Copyright-Vermerk bleibt – siehe `app/src/main/assets/licenses/Tabler-Icons-LICENSE.txt`) | https://tabler.io/icons |
| CameraX (camera-camera2/lifecycle/view – QR-Scan) | 1.5.1 | Apache-2.0 | https://developer.android.com/training/camerax |
| Gradle Wrapper | (Projekt-Setup) | Apache-2.0 | https://gradle.org |
| JUnit 4 (nur Unit-Tests) | 4.13.2 | EPL-1.0 | https://junit.org |
| MockK / Turbine / kotlinx-coroutines-test (nur Tests) | 1.14.12 / 1.2.1 / 1.10.2 | Apache-2.0 | https://mockk.io · https://app.cash/turbine |
| Material Design Icons (MDI) – App-Icons als Vector-Drawables (`res/drawable/ic_*.xml`, konvertiert via FigCraft) | via Iconify/mdi | Apache-2.0 | https://materialdesignicons.com |
| Android SDK / AGP (nur Build-Werkzeug) | 9.5.1 | Apache-2.0 | https://developer.android.com/studio |

## Build-/Analyse-Tools (nur zur Build-Zeit, nicht in der App)

| Tool | Version | Lizenz | Zweck |
|---|---|---|---|
| detekt (dev.detekt) | 2.0.0-alpha.6 | Apache-2.0 | Static Analysis Kotlin – `./gradlew :app:detekt`, Config `app/config/detekt/detekt.yml` |
| OWASP Dependency-Check | 12.1.8 | Apache-2.0 | CVE-Scan der Dependencies – `./gradlew dependencyCheckAnalyze` (report-only) |
| Android Lint (im AGP integriert) | – | Apache-2.0 | `./gradlew :app:lintDebug` – 0 Errors (2026-11-27) |
| Gradle Dependency Verification | (Gradle built-in) | Apache-2.0 | `gradle/verification-metadata.xml` – sha256-Checksums aller Dependencies |

**Hinweis zur Kompatibilität:** Apache-2.0-Code darf in ein GPL-3.0-Projekt übernommen
werden (einseitig kompatibel). Umgekehrt nicht – deshalb ist diese App als GPL-3.0 lizenziert.

*Neue Bibliothek? → hier eintragen (Name, Version, Lizenz, Link).*
