#!/usr/bin/env bash
set -euo pipefail

./build.sh

java -jar lib/junit-platform-console-standalone-1.14.4.jar execute --class-path "out:lib/password4j-1.8.4.jar:lib/slf4j-api-2.0.12.jar" --scan-class-path --fail-if-no-tests
