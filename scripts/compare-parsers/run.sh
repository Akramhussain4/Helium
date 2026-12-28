#!/usr/bin/env bash
# Counts how many web-platform-tests tree construction tests Helium, jsoup, Validator.nu and Ksoup pass, for the
# comparison in README.md. Downloads the other parsers from Maven Central to build/compare-parsers. Needs Java 17+.
#
# Usage: scripts/compare-parsers/run.sh
set -euo pipefail

root="$(cd "$(dirname "$0")/../.." && pwd)"
jars="$root/build/compare-parsers"
mkdir -p "$jars"

sha256() { if command -v sha256sum > /dev/null; then sha256sum "$1"; else shasum -a 256 "$1"; fi | cut -d ' ' -f 1; }

classpath=""
while read -r expected path; do
    jar="$jars/$(basename "$path")"
    if [ ! -f "$jar" ]; then
        curl -fsSL -o "$jar.part" "https://repo1.maven.org/maven2/$path"
        mv "$jar.part" "$jar"
    fi
    if [ "$(sha256 "$jar")" != "$expected" ]; then
        echo "$jar has the wrong checksum; delete it to download it again" >&2
        exit 1
    fi
    classpath="$classpath:$jar"
done <<'JARS'
fabbb4aaf7fb5340aed0613826ecd110427999d765d8e0367cedde2950d7097c org/jsoup/jsoup/1.24.1/jsoup-1.24.1.jar
1a1da10e010905d03e64b43f90b17190340e9644823cb2af2a58226082552113 nu/validator/htmlparser/1.4.16/htmlparser-1.4.16.jar
ec9c20bc08d0cb28293a38580c6fb107521b4fdb781c1251a3fdd0a7e8ff1f92 com/fleeksoft/ksoup/ksoup-jvm/0.2.6/ksoup-jvm-0.2.6.jar
c3091155ee3acd8ff3a8274e52baf0f8e200cbad2fd440a121943bfceb7dc1f0 com/fleeksoft/io/io-core-jvm/0.0.8/io-core-jvm-0.0.8.jar
0e316c317627280c253372e1c2bc5f0370992f3cfaa26b766eed7572439d9e3b com/fleeksoft/charset/charset-jvm/0.0.8/charset-jvm-0.0.8.jar
86739675892fb1c17d6bd36d05347e89ff313957421bb01a45a743ce774e8e29 co/touchlab/stately-concurrency-jvm/2.1.0/stately-concurrency-jvm-2.1.0.jar
581070db2802cbad81f6e6e2d9d2494835443153b314458d53aa43c68260c9fa co/touchlab/stately-strict-jvm/2.1.0/stately-strict-jvm-2.1.0.jar
JARS

"$root/gradlew" -p "$root" --quiet :html-parser:jvmJar
helium="$(ls -t "$root"/html-parser/build/libs/html-parser-jvm-*.jar | grep -v sources | head -1)"
kotlin="$(sed -n 's/^kotlin = "\(.*\)"/\1/p' "$root/gradle/libs.versions.toml")"
stdlib="$(find "${GRADLE_USER_HOME:-$HOME/.gradle}/caches" -name "kotlin-stdlib-$kotlin.jar" | head -1)"

if [ -z "$stdlib" ]; then
    echo "Could not find kotlin-stdlib-$kotlin.jar in the Gradle cache" >&2
    exit 1
fi

java -Dfile.encoding=UTF-8 -cp "$helium:$stdlib$classpath" "$root/scripts/compare-parsers/ParserComparison.java" \
    "$root/html-parser/src/commonTest/resources/tree-construction"
