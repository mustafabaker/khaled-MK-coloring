#!/bin/sh
set -e
if command -v gradle >/dev/null 2>&1; then
  exec gradle "$@"
fi
DIST=gradle-8.9
ROOT="$HOME/.gradle-khaled"
if [ ! -x "$ROOT/$DIST/bin/gradle" ]; then
  mkdir -p "$ROOT"
  curl -fsSL -o "$ROOT/$DIST-bin.zip" "https://services.gradle.org/distributions/$DIST-bin.zip"
  unzip -q -o "$ROOT/$DIST-bin.zip" -d "$ROOT"
fi
exec "$ROOT/$DIST/bin/gradle" "$@"
