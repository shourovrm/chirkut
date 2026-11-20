plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.ksp) apply false
    alias(libs.plugins.google.services) apply false
    alias(libs.plugins.ktlint) apply false
    alias(libs.plugins.detekt)
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom(layout.projectDirectory.file("detekt.yml"))
    source.setFrom(
        fileTree(layout.projectDirectory) {
            include("**/src/**/*.kt")
            exclude("**/build/**")
            // Agent worktrees live under .claude/worktrees; their unfinished code is not ours yet.
            exclude(".claude/**")
        },
    )
}

dependencies {
    // Only so detekt.yml's `formatting` section validates; those rules stay off and ktlint formats.
    detektPlugins(libs.detekt.formatting)
}

subprojects {
    apply(plugin = "org.jlleitschuh.gradle.ktlint")
}
