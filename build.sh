#!/usr/bin/env bash
set -euo pipefail

rm -rf out
mkdir -p out

javac --release 17 -cp "lib/*" -d out newbank/server/*.java newbank/client/*.java newbank/test/*.java

echo "Build succeeded (JDK 17). Classes written to out/"
