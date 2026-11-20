#!/usr/bin/env bash
set -euo pipefail

cd "$(dirname "$0")"

BUILD_DIR="build"
rm -rf "$BUILD_DIR"
mkdir -p "$BUILD_DIR/classes" "$BUILD_DIR/demo-classes" "$BUILD_DIR/test-classes"

echo "[build] Compilando librería (src/main/java)..."
find src/main/java -name '*.java' -print > "$BUILD_DIR/main-sources.txt"
javac --release 17 -encoding UTF-8 -Xlint:all \
    -d "$BUILD_DIR/classes" @"$BUILD_DIR/main-sources.txt"

echo "[build] Compilando demo y extensiones (demo/src)..."
find demo/src -name '*.java' -print > "$BUILD_DIR/demo-sources.txt"
javac --release 17 -encoding UTF-8 -Xlint:all \
    -cp "$BUILD_DIR/classes" -d "$BUILD_DIR/demo-classes" @"$BUILD_DIR/demo-sources.txt"
cp -R demo/resources/. "$BUILD_DIR/demo-classes/"

echo "[build] Compilando SelfTest (src/test/java)..."
find src/test/java -name '*.java' -print > "$BUILD_DIR/test-sources.txt"
javac --release 17 -encoding UTF-8 -Xlint:all \
    -cp "$BUILD_DIR/classes:$BUILD_DIR/demo-classes" \
    -d "$BUILD_DIR/test-classes" @"$BUILD_DIR/test-sources.txt"

echo "[build] OK"
