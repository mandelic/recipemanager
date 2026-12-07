plugins {
    kotlin("jvm")
    id("org.jlleitschuh.gradle.ktlint")
    id("org.openjfx.javafxplugin") version "0.1.0"
    application
}

group = "apuw"
version = "0.1.0"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

repositories {
    mavenCentral()
}

dependencies {
    implementation("com.fasterxml.jackson.module:jackson-module-kotlin:2.18.2")
    implementation("com.fasterxml.jackson.datatype:jackson-datatype-jsr310:2.18.2")
    implementation("com.github.librepdf:openpdf:2.0.3")
    implementation("com.github.librepdf:openpdf-fonts-extra:2.0.3")
    implementation("org.apache.pdfbox:pdfbox:3.0.3")

    testImplementation(kotlin("test"))
    testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

ktlint {
    version.set("1.5.0")
}

javafx {
    version = "23.0.1"
    modules = listOf("javafx.controls")
}

application {
    mainClass = "apuw.recepti.MainKt"
    applicationName = "recepti"
}

tasks.test {
    useJUnitPlatform()
}

// Mac aplikacija (Recepti.app) koja se otvara dvoklikom: ./gradlew :desktop:packageApp
val packageApp by tasks.registering(Exec::class) {
    group = "distribution"
    description = "Napravi Recepti.app u desktop/build/app"
    dependsOn(tasks.installDist)
    val libDir = layout.buildDirectory.dir("install/recepti/lib")
    val outDir = layout.buildDirectory.dir("app")
    val jdk = javaToolchains.launcherFor { languageVersion = JavaLanguageVersion.of(21) }
    doFirst { delete(outDir) }
    executable =
        jdk
            .get()
            .metadata.installationPath
            .file("bin/jpackage")
            .asFile.absolutePath
    args(
        "--type",
        "app-image",
        "--name",
        "Recepti",
        "--app-version",
        version.toString().substringBefore('-').let { if (it.startsWith("0")) "1.0.0" else it },
        "--input",
        libDir.get().asFile.absolutePath,
        "--main-jar",
        "desktop-$version.jar",
        "--main-class",
        "apuw.recepti.MainKt",
        "--dest",
        outDir.get().asFile.absolutePath,
        "--java-options",
        "-Xmx512m",
        "--icon",
        layout.projectDirectory
            .file("packaging/Recepti.icns")
            .asFile.absolutePath,
    )
}
