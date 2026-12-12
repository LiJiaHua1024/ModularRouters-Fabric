#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
out=verification/upstream/modular-routers-13.2.7+mc1.21.1.jar
if [[ -s "$out" ]]; then
  echo "upstream reference jar: $out"
  exit 0
fi
mkdir -p verification/upstream
src=build/upstream-reference-src
if [[ ! -d "$src/.git" ]]; then
  rm -rf "$src"
  git clone --depth 1 --branch v13.2.7 https://github.com/desht/ModularRouters.git "$src"
fi
(
  cd "$src"
  JAVA_HOME=/usr/lib/jvm/java-21-openjdk-amd64 ./gradlew build --no-daemon
)
cp "$src/build/libs/modular-routers-13.2.7+mc1.21.1.jar" "$out"
echo "built upstream reference jar: $out"
