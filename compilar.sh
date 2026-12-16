#!/usr/bin/env bash
# Compila el mod con un solo comando. Requiere JDK 25 (java -version debe decir 25).
set -e
cd "$(dirname "$0")"
./gradlew build
echo
echo "Listo. Tu mod esta en: build/libs/localizatorbar-1.0.0.jar"
