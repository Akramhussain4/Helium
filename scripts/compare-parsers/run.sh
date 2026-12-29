#!/usr/bin/env bash
# Compares Helium, jsoup, Validator.nu and Ksoup, for the charts in README.md. Downloads the other parsers from Maven
# Central to build/compare-parsers. Needs Java 17+.
#
# Usage:
#   scripts/compare-parsers/run.sh                counts the web-platform-tests tree construction tests they pass
#   scripts/compare-parsers/run.sh page.html...   measures how fast they parse these pages, in MB/s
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
fffe8cdec51c62dc47d599180bfbd9b0c7e03ce208f7bde681450a5a4315f571 nu/validator/validator/26.12.22/validator-26.12.22.jar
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

if [ $# -gt 0 ]; then
    # Each parser runs in its own JVM, five times, taking turns. The middle one of the five results counts.
    # Bash turns off -e in $(), so it is set again to stop at the first error.
    results="$(set -e; for _ in 1 2 3 4 5; do
        for parser in Helium jsoup Validator.nu Ksoup; do
            java -Xms2g -Xmx2g -Dfile.encoding=UTF-8 -cp "$helium:$stdlib$classpath" \
                "$root/scripts/compare-parsers/ParserSpeed.java" "$parser" "$@"
        done
    done)"
    for parser in Helium jsoup Validator.nu Ksoup; do
        echo "$results" | awk -v parser="$parser" '$1 == parser { print $2 }' | sort -n | tr '\n' ' ' |
            awk -v parser="$parser" '{ printf "%-14s%7.0f MB/s  (%.0f to %.0f)\n", parser, $3, $1, $5 }'
    done
    exit
fi

java -Dfile.encoding=UTF-8 -cp "$helium:$stdlib$classpath" "$root/scripts/compare-parsers/ParserComparison.java" \
    "$root/html-parser/src/commonTest/resources/tree-construction"
