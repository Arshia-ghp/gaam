#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
GRADLE_VERSION=8.13
GRADLE_HOME_LOCAL="$(pwd)/.gradle-local/gradle-${GRADLE_VERSION}"
if [[ ! -x "$GRADLE_HOME_LOCAL/bin/gradle" ]]; then
  mkdir -p .gradle-local
  curl -fL "https://services.gradle.org/distributions/gradle-${GRADLE_VERSION}-bin.zip" -o /tmp/ghaam-gradle.zip
  unzip -q -o /tmp/ghaam-gradle.zip -d .gradle-local
  rm /tmp/ghaam-gradle.zip
fi
if [[ ! -f gradle/wrapper/gradle-wrapper.jar ]]; then
  "$GRADLE_HOME_LOCAL/bin/gradle" wrapper --gradle-version "$GRADLE_VERSION" --distribution-type bin
fi
./gradlew --no-daemon clean assembleDebug
