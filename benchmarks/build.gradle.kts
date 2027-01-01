import org.gradle.process.ExecOperations
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.plugin.mpp.KotlinNativeTarget
import org.jetbrains.kotlin.gradle.targets.js.dsl.ExperimentalMainFunctionArgumentsDsl
import org.jetbrains.kotlin.gradle.targets.js.ir.KotlinJsIrTarget
import org.jetbrains.kotlin.gradle.targets.js.nodejs.NodeJsEnvSpec
import org.jetbrains.kotlin.gradle.targets.js.nodejs.NodeJsPlugin
import java.io.ByteArrayOutputStream
import javax.inject.Inject

plugins {
    alias(libs.plugins.kotlinMultiplatform)
}

val repository: File = rootDir.parentFile
val helium: File = repository.resolve(providers.gradleProperty("helium").getOrElse("."))
val heliumSources: File = helium.resolve("html-parser/src")
require(heliumSources.resolve("commonMain").isDirectory) { "No Helium sources in $heliumSources" }

kotlin {
    jvmToolchain(25)
    jvm {
        // As in html-parser
        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
            freeCompilerArgs.add("-Xjdk-release=11")
        }
        testRuns.named("test") {
            executionTask.configure { useJUnitPlatform() }
        }
    }
    js {
        @OptIn(ExperimentalMainFunctionArgumentsDsl::class)
        nodejs {
            passCliArgumentsToMainFunction()
            testTask { enabled = false }
        }
        binaries.executable()
    }
    macosArm64 {
        binaries.executable { entryPoint = "com.theakram.helium.benchmarks.main" }
    }

    // Compiles Helium's sources instead of depending on its build, so that another checkout can be measured
    // without writing to it
    sourceSets.matching { it.name.endsWith("Main") }.configureEach {
        kotlin.srcDir(heliumSources.resolve("$name/kotlin"))
    }
    sourceSets {
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
        jvmTest.dependencies {
            implementation(project.dependencies.platform(libs.junit.bom))
        }
    }
}

/** Runs the programs one at a time. Separate tasks could run while another one is measured or compiled. */
abstract class BenchmarkTask : DefaultTask() {
    @get:Inject
    abstract val execOperations: ExecOperations

    /** The command line of each target, without the benchmark's arguments. */
    @get:Internal
    abstract val commands: MapProperty<String, List<String>>

    @get:Internal
    abstract val heliumDirectory: DirectoryProperty

    @get:Internal
    abstract val quick: Property<Boolean>

    @get:OutputFile
    abstract val results: RegularFileProperty

    @TaskAction
    fun run() {
        val file = results.get().asFile
        // So that a failed run doesn't leave older results to compare
        file.delete()
        // Without --no-optional-locks, git status can write to the other checkout's index
        val git = listOf("git", "--no-optional-locks", "-C", heliumDirectory.get().asFile.path)
        val commit = output(git + listOf("rev-parse", "--short", "HEAD")).trim()
        val changes = output(git + listOf("status", "--porcelain", "--", "html-parser/src")).isNotBlank()

        val pages = commands.get().values.first().let { output(it + "pages").lines().filter(String::isNotBlank) }
        val speed = if (quick.get()) "quick" else "full"
        val lines = mutableListOf("# $speed $commit${if (changes) " with uncommitted changes" else ""}")
        // Every process measures one thing, so that it isn't affected by what ran before it
        repeat(if (quick.get()) 1 else 4) { round ->
            for ((target, command) in commands.get()) {
                logger.lifecycle("Round ${round + 1}: $target")
                for (page in pages) {
                    for (operation in listOf("parse", "serialize", "parse-serialize")) {
                        lines += output(command + listOf(operation, page, speed)).lines()
                            .filter(String::isNotBlank).map { "$target\t$it" }
                    }
                }
                repeat(if (quick.get()) 1 else 5) {
                    val start = System.nanoTime()
                    val first = output(command + "first")
                    val elapsed = System.nanoTime() - start
                    lines += first.lines().filter(String::isNotBlank).map { "$target\t$it" }
                    lines += "$target\tfirst-process\t-\tns\t$elapsed"
                }
                if (target == "jvm") {
                    lines += output(command + "first-allocation").lines()
                        .filter(String::isNotBlank).map { "$target\t$it" }
                }
            }
        }
        file.writeText(lines.joinToString("\n", postfix = "\n"))
        logger.lifecycle("Wrote $file")
    }

    private fun output(command: List<String>): String {
        val output = ByteArrayOutputStream()
        execOperations.exec {
            commandLine(command)
            standardOutput = output
        }
        return output.toString()
    }
}

val targets = providers.gradleProperty("targets").getOrElse("jvm,js,native").split(",")
val jvmMain = kotlin.jvm().compilations.getByName("main")
val java = javaToolchains.launcherFor { languageVersion = JavaLanguageVersion.of(25) }

tasks.register<BenchmarkTask>("benchmark") {
    group = "benchmark"
    description = "Measures Helium on each of -Ptargets"
    heliumDirectory = helium
    quick = providers.gradleProperty("quick").isPresent
    results = layout.buildDirectory.file("results/${providers.gradleProperty("name").getOrElse("latest")}.tsv")
    outputs.upToDateWhen { false }

    for (target in targets) {
        when (target) {
            "jvm" -> {
                val classpath = files(jvmMain.output.allOutputs, jvmMain.runtimeDependencyFiles)
                dependsOn(classpath)
                commands.put(target, java.map {
                    listOf(
                        it.executablePath.asFile.path, "-Xms1g", "-Xmx1g",
                        "-cp", classpath.asPath, "com.theakram.helium.benchmarks.MainKt"
                    )
                })
            }
            "js" -> {
                val binary = (kotlin.js() as KotlinJsIrTarget).binaries
                    .first { it.mode.name == "PRODUCTION" }
                dependsOn(binary.linkSyncTask)
                plugins.withType<NodeJsPlugin> {
                    val node = project.the<NodeJsEnvSpec>()
                    dependsOn("kotlinNodeJsSetup")
                    commands.put(target, node.executable.zip(binary.mainFileSyncPath) { executable, file ->
                        listOf(executable, file.asFile.path)
                    })
                }
            }
            "native" -> {
                val binary = (kotlin.macosArm64() as KotlinNativeTarget).binaries.getExecutable("RELEASE")
                dependsOn(binary.linkTaskProvider)
                commands.put(target, listOf(binary.outputFile.path))
            }
            else -> error("Unknown target $target")
        }
    }
}

tasks.register<JavaExec>("compareBenchmarks") {
    group = "benchmark"
    description = "Compares the results named in -Pbefore and -Pafter, each one name or several separated by commas"
    javaLauncher = java
    classpath(jvmMain.output.allOutputs, jvmMain.runtimeDependencyFiles)
    mainClass = "com.theakram.helium.benchmarks.CompareKt"
    val directory = layout.buildDirectory.dir("results").get()
    for (property in listOf("before", "after")) {
        val names = providers.gradleProperty(property).getOrElse(property).split(",")
        args(names.joinToString(File.pathSeparator) { directory.file("$it.tsv").asFile.path })
    }
}
