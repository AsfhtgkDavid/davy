// Top-level build file where you can add configuration options common to all sub-projects/modules.
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.hilt.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.kover)
    alias(libs.plugins.ksp) apply false
}

val detektReportMergeSarif = tasks.register<io.gitlab.arturbosch.detekt.report.ReportMergeTask>(
    "detektReportMergeSarif"
) {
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

    detektReportMergeSarif.configure {
        input.from(tasks.withType<io.gitlab.arturbosch.detekt.Detekt>().map { it.sarifReportFile })
    }
}

dependencies {
    kover(project(":core:common"))
    kover(project(":core:data"))
    kover(project(":core:domain"))

    kover(project(":feature:bookmarks"))
    kover(project(":feature:details"))
    kover(project(":feature:history"))
    kover(project(":feature:home"))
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
