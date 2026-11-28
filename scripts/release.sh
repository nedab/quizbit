#!/usr/bin/env bash
# One-Command-Release für QuizBit (GPL-3.0, siehe docs/release-workflow.md).
#
#   scripts/release.sh 0.6.0 "optional: Release-Notiz"
#
# Ablauf (alles lokal, CI bleibt grün – nie pushen ohne lokalen Green-Gate):
#   1. versionName in app/build.gradle.kts setzen
#   2. Green-Gate: assembleDebug + testDebugUnitTest + lintDebug + assembleRelease (signiert via keystore.properties)
#   3. commit + Tag vX.Y.Z + push (main + Tag) -> CI job "release-build" baut unsigned Artefakte
#   4. GitHub Release vX.Y.Z mit der SIGNIERTEN APK anlegen (gh release create)
#
# Voraussetzung: keystore.properties + Keystore lokal vorhanden (gitignored), gh authentifiziert.
set -euo pipefail

VERSION="${1:?Usage: scripts/release.sh <version> [notes]}"
NOTES="${2:-QuizBit v${VERSION}}"
cd "$(dirname "$0")/.."

if ! [[ "$VERSION" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]]; then
  echo "Version muss SemVer sein (z. B. 0.6.0), war: $VERSION" >&2; exit 1
fi
if git rev-parse "v$VERSION" >/dev/null 2>&1; then
  echo "Tag v$VERSION existiert schon." >&2; exit 1
fi

echo "==> versionName auf $VERSION setzen"
sed -i.bak -E "s/versionName = \"[^\"]+\"/versionName = \"$VERSION\"/" app/build.gradle.kts && rm app/build.gradle.kts.bak

echo "==> Green-Gate lokal: assembleDebug + tests + lint + assembleRelease (signiert)"
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:assembleRelease --console=plain

echo "==> commit + tag + push"
git add -A
git commit -q -m "chore(release): v$VERSION"
git tag "v$VERSION" -m "QuizBit v$VERSION"
git push origin main
git push origin "v$VERSION"

echo "==> GitHub Release mit signierter APK"
gh release create "v$VERSION" \
  app/build/outputs/apk/release/app-release.apk \
  --title "QuizBit v$VERSION" \
  --notes "$NOTES

Signierte APK (Keystore außerhalb des Repos). Quellcode: Tag v$VERSION (GPL-3.0)."

echo "==> fertig: https://github.com/nedab/quizbit/releases/tag/v$VERSION"
