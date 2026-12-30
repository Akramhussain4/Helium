import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.compose)
}

kotlin {
    jvmToolchain(25)

    // The desktop app, which also runs the shared code's tests
    jvm {
        // The run task uses the Java that Gradle runs on, which can be older than the toolchain's
        compilerOptions { jvmTarget = JvmTarget.JVM_17 }
    }

    // The web app that is published to GitHub Pages
    @OptIn(ExperimentalWasmDsl::class)
    wasmJs {
        outputModuleName = "demo"
        browser {
            commonWebpackConfig { outputFileName = "demo.js" }
            testTask { enabled = false }
        }
        binaries.executable()
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.helium)
            implementation(libs.compose.material3)
            implementation(libs.compose.resources)
            implementation(libs.coroutines.core)
        }
        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }
        jvmMain.dependencies {
            implementation(compose.desktop.currentOs)
            implementation(libs.coroutines.swing)
        }
    }
}

compose.resources {
    packageOfResClass = "com.theakram.helium.demo.resources"
}

compose.desktop.application {
    mainClass = "com.theakram.helium.demo.MainKt"
}
