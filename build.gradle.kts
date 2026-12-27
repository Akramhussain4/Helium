plugins {
    alias(libs.plugins.kotlinMultiplatform) apply false
    alias(libs.plugins.dokka) apply false
    alias(libs.plugins.mavenPublish) apply false
}

// Kotlin's Mocha version depends on releases of these packages with known vulnerabilities. They only run the JS tests
// and aren't part of the published library. Run kotlinUpgradeYarnLock after a change here.
plugins.withType<org.jetbrains.kotlin.gradle.targets.js.yarn.YarnPlugin> {
    the<org.jetbrains.kotlin.gradle.targets.js.yarn.YarnRootExtension>().apply {
        resolution("@isaacs/nonrecursive-glob-match", "1.1.0")
        resolution("diff", "8.0.4")
        resolution("glob", "14.0.6")
        resolution("minimatch", "11.0.13")
        resolution("serialize-javascript", "7.1.3")

        // rootPackageJson doesn't count resolutions as an input, so without this it keeps the old ones after a change
        val pinned = resolutionsProperty.map { all -> all.map { "$it" } }
        tasks.named("rootPackageJson") { inputs.property("resolutions", pinned) }
    }
}
