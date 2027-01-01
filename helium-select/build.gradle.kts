import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.dokka)
}

// Test working directories differ per platform (Node runs from build/js), so tests locate their
// resources through an absolute path baked in at build time
val generateTestResourcesPath = tasks.register("generateTestResourcesPath") {
    val resourcesDir = layout.projectDirectory.dir("src/commonTest/resources").asFile.invariantSeparatorsPath
    val outputDir = layout.buildDirectory.dir("generated/testResourcesPath")
    inputs.property("resourcesDir", resourcesDir)
    outputs.dir(outputDir)
    doLast {
        val file = outputDir.get().file("com/theakram/helium/select/TestResources.kt").asFile
        file.parentFile.mkdirs()
        file.writeText(
            """
            |package com.theakram.helium.select
            |
            |internal const val TEST_RESOURCES_DIR: String = "$resourcesDir"
            |""".trimMargin()
        )
    }
}

kotlin {
    explicitApi()

    // Builds and tests on JDK 25, but emits Java 11 bytecode so consumers on older JVMs and Android can use it
    jvmToolchain(25)
    jvm {
        compilerOptions {
            jvmTarget = JvmTarget.JVM_11
            freeCompilerArgs.add("-Xjdk-release=11")
        }
        testRuns.named("test") {
            executionTask.configure { useJUnitPlatform() }
        }
    }

    // Tests read files from disk, which only Node can do, so browser test runs are disabled.
    // Mocha's default 2s timeout is too short for the largest tests on slow CI hosts.
    js {
        browser { testTask { enabled = false } }
        nodejs { testTask { useMocha { timeout = "5m" } } }
    }
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        browser { testTask { enabled = false } }
        nodejs { testTask { useMocha { timeout = "5m" } } }
    }

    iosArm64()
    iosSimulatorArm64()
    macosArm64()
    tvosArm64()
    tvosSimulatorArm64()
    watchosArm32()
    watchosArm64()
    watchosDeviceArm64()
    watchosSimulatorArm64()
    linuxX64()
    linuxArm64()
    mingwX64()
    androidNativeArm32()
    androidNativeArm64()
    androidNativeX86()
    androidNativeX64()

    // Fails `check` when the public API changes without an updated dump in api/ (run updateKotlinAbi)
    @OptIn(ExperimentalAbiValidation::class)
    abiValidation()

    sourceSets {
        commonMain.dependencies {
            api(projects.htmlParser)
        }
        commonTest {
            kotlin.srcDir(generateTestResourcesPath)
            dependencies {
                implementation(libs.kotlin.test)
                implementation(libs.kotlinx.io.core)
            }
        }
        jvmTest.dependencies {
            // kotlin-test-junit5 brings an old JUnit by default; the BOM aligns it to the latest release
            implementation(project.dependencies.platform(libs.junit.bom))
        }
    }
}

// Gives Java module-path consumers a stable module name instead of one derived from the jar file name
tasks.named<Jar>("jvmJar") {
    manifest { attributes("Automatic-Module-Name" to "com.theakram.helium.select") }
    // In a folder of their own, since Android builds fail when two libraries have a file with the same path
    from(files(rootProject.file("LICENSE"), "THIRD_PARTY_NOTICES.md")) { into("META-INF/helium-select") }
}

dokka {
    moduleName = "Helium Select"
    dokkaSourceSets.configureEach {
        sourceLink {
            localDirectory = layout.projectDirectory.dir("src")
            // The release's tag, since line numbers on master change after the docs are published
            remoteUrl("https://github.com/Akramhussain4/Helium/tree/v${project.version}/helium-select/src")
            remoteLineSuffix = "#L"
        }
    }
}
