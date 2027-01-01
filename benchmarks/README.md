# Benchmarks

Measures Helium on the JVM, Node.js and macOS (`macosArm64`, Apple silicon only). It is a separate Gradle build, so the library's
build, its tests and CI never run it.

From the root of the repository:

```shell
./gradlew -p benchmarks benchmark                        # about 8 minutes
./gradlew -p benchmarks benchmark -Pquick                # only checks that it works
./gradlew -p benchmarks benchmark -Ptargets=jvm,native   # or any of jvm, js and native
./gradlew -p benchmarks jvmTest macosArm64Test           # the tests
```

## Comparing two commits

```shell
git worktree add --detach ../helium-before <commit>
git worktree add --detach ../helium-after <commit>
./gradlew -p benchmarks benchmark -Phelium=../helium-before -Pname=before
./gradlew -p benchmarks benchmark -Phelium=../helium-after -Pname=after
./gradlew -p benchmarks compareBenchmarks -Pbefore=before -Pafter=after
```

Both runs use this checkout's benchmarks, pages and Kotlin version, and only read the other checkouts. The commits don't need to
have this folder. `-Phelium` is relative to the root of the repository. Results are in `benchmarks/build/results/`.

Close other programs first. Compare one commit with itself to see how much the numbers vary, and don't trust a change smaller
than that.

## What is measured

| Operation | |
|---|---|
| `parse` | A new `HTMLParser` parsing a page, after warming up |
| `serialize` | `outerHtml()` of a parsed page, after warming up |
| `first-parse` | The first parse in a new process, of `<p>x` |
| `first-reference` | The next parse in that process, of `<p>&eacute;`, the first character reference |
| `first-process` | That whole process from start to exit, including loading the program |

Times are in nanoseconds. `bytes` is what the thread allocated, which only the JVM reports. Every page and operation runs in its own
process, several times. The comparison shows the median, lowest and highest of those processes.

## Pages

[Pages.kt](src/commonMain/kotlin/com/theakram/helium/benchmarks/Pages.kt) generates every page, so none has another source or
license. The number after a page's name is a hash of its content. All but `malformed` have no parse errors.
