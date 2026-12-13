#!/usr/bin/env bash
set -euo pipefail

ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"

export ANDROID_HOME="${ANDROID_HOME:-$HOME/Android/Sdk}"
if [ -z "${ANDROID_NDK_HOME:-}" ] && [ -d "$ANDROID_HOME/ndk" ]; then
  ANDROID_NDK_HOME="$(find "$ANDROID_HOME/ndk" -maxdepth 1 -mindepth 1 -type d | sort -V | tail -n 1)"
  export ANDROID_NDK_HOME
fi

echo "==> Building host app-core library (unstripped) for UniFFI bindgen..."
cargo build -p app-core

echo "==> Generating Kotlin UniFFI bindings..."
cargo run -p app-core --features uniffi-cli --bin uniffi-bindgen generate \
  --library target/debug/libapp_core.so \
  --language kotlin \
  --out-dir android/app/src/main/kotlin

echo "==> Building Android native libraries with cargo-ndk (NDK: ${ANDROID_NDK_HOME:-unset})..."
cargo ndk \
  -t arm64-v8a \
  -t armeabi-v7a \
  -t x86_64 \
  -o android/app/src/main/jniLibs \
  build -p app-core --release

echo "==> Done! Native libs in android/app/src/main/jniLibs and Kotlin bindings in android/app/src/main/kotlin/uniffi/app_core/"
