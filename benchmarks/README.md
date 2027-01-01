# Benchmarks

Measures Helium on the JVM, Node.js and macOS (`macosArm64`, Apple silicon only). It is a separate Gradle build, so the
library's build, its tests and CI never run it.

From the root of the repository:

```shell
./gradlew -p benchmarks benchmark                        # about 12 minutes
./gradlew -p benchmarks benchmark -Pquick                # once and briefly, to check that it works
./gradlew -p benchmarks benchmark -Ptargets=jvm,native   # or any of jvm, js and native
./gradlew -p benchmarks jvmTest macosArm64Test           # the tests
```

## Comparing two commits

```shell
git worktree add --detach ../helium-before <commit>
git worktree add --detach ../helium-after <commit>
./gradlew -p benchmarks benchmark -Phelium=../helium-before -Pname=before1
./gradlew -p benchmarks benchmark -Phelium=../helium-after -Pname=after1
./gradlew -p benchmarks benchmark -Phelium=../helium-before -Pname=before2
./gradlew -p benchmarks benchmark -Phelium=../helium-after -Pname=after2
./gradlew -p benchmarks compareBenchmarks -Pbefore=before1,before2 -Pafter=after1,after2
```

Alternating the commits keeps a computer that slows down from looking like a slower commit.

Every run uses this checkout's benchmarks, pages, Kotlin version and compiler options, and only reads the other checkouts. The
commits don't need to have this folder. `-Phelium` is relative to the root of the repository. Results are in
`benchmarks/build/results/`.

Close other programs first, and don't run other Gradle tasks in the same command. Compare one commit with itself to see how much
the numbers vary, and don't trust a change smaller than that. `(overlaps)` marks a change whose two ranges overlap.

## What is measured

| Operation | |
|---|---|
| `parse` | A new `HTMLParser` parsing a page, after warming up |
| `serialize` | `outerHtml()` of a parsed page, after warming up |
| `parse-serialize` | Both, with a new document each time. Includes work put off until a tree is first read |
| `first-parse` | The first parse in a new process, of `<p>x` |
| `first-reference` | The next parse in that process, of `<p>&eacute;`, the first character reference |
| `first-process` | That whole process from start to exit, including loading the program |

Times are in nanoseconds. `bytes` is what the thread allocated, which only the JVM reports. It can differ by several percent
between processes, since the JIT removes some allocations. Every page and operation runs in its own process, several times. The
comparison shows the median, lowest and highest of those processes.

## Pages

[Pages.kt](src/commonMain/kotlin/com/theakram/helium/benchmarks/Pages.kt) generates every page, so none has another source or
license. The number after a page's name is a hash of its content. All but `malformed` have no parse errors.
