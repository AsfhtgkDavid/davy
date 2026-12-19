// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.detekt) apply false

    id("com.google.devtools.ksp") version "2.3.10" apply false
    id("com.google.dagger.hilt.android") version "2.60.1" apply false
    kotlin("plugin.serialization") version "2.3.20" apply false

    alias(libs.plugins.kover)
}

val detektReportMergeSarif by tasks.registering(io.gitlab.arturbosch.detekt.report.ReportMergeTask::class) {
    output.set(rootProject.layout.buildDirectory.file("reports/detekt/merge.sarif"))
}

subprojects {
    apply(plugin = rootProject.libs.plugins.detekt.get().pluginId)

    extensions.configure<io.gitlab.arturbosch.detekt.extensions.DetektExtension> {
        buildUponDefaultConfig = true
        allRules = false
        config.setFrom(files("$rootDir/detekt.yml"))
        parallel = true
    }

    dependencies {
        add("detektPlugins", rootProject.libs.detekt.formatting)
    }

    tasks.withType<io.gitlab.arturbosch.detekt.Detekt>().configureEach {
        reports {
            html.required.set(true)
            xml.required.set(false)
            txt.required.set(false)
            sarif.required.set(true)
        }
        finalizedBy(detektReportMergeSarif)
    }

    detektReportMergeSarif {
        input.from(tasks.withType<io.gitlab.arturbosch.detekt.Detekt>().map { it.sarifReportFile })
    }
}

dependencies {
    kover(project(":core:common"))
    kover(project(":core:domain"))
    kover(project(":core:data"))

    kover(project(":feature:home"))
    kover(project(":feature:details"))
    kover(project(":feature:player"))
    kover(project(":feature:search"))
    kover(project(":feature:settings"))
}

kover {
    reports {
        filters {
            excludes {
                annotatedBy(
                    "*Composable",
                    "*Preview",
                    "*Module"
                )

                classes(
                    "hilt_aggregated_deps.*",
                    "*.*_Factory*",
                    "*.*_MembersInjector*",
                    "*HiltModule*",

                    "*.data.api.*",

                    "*.*Destination*",
                    "*.*Destination$*",

                    "*.*ModifierUtils*",
                    "*.*ScreenKt*"
                )

                packages(
                    "*.ui.*"
                )
            }
        }
    }
}