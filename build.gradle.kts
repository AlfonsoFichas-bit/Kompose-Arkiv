plugins {
    // this is necessary to avoid the plugins to be loaded multiple times
    // in each subproject's classloader
    alias(libs.plugins.composeMultiplatform) apply false
    alias(libs.plugins.composeCompiler) apply false
    alias(libs.plugins.kotlinJvm) apply false
    alias(libs.plugins.kotlinMultiplatform) apply false
}

tasks.register("assembleDebug") {
    group = "build"
    description = "Builds Desktop JVM artifacts for Kompose-Arkiv"
    dependsOn(":shared:jvmJar", ":desktopApp:jar")
}