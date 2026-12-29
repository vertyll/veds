import dev.detekt.gradle.Detekt

plugins {
    jacoco
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
    alias(libs.plugins.dokka)
    alias(libs.plugins.sonarqube)
}

group = "com.vertyll.veds"
version = "0.0.1-SNAPSHOT"
description = "Translation catalogue files and ICU message rendering, shared across services"

extra["author"] = "Mikołaj Gawron"
extra["email"] = "gawrmiko@gmail.com"

repositories {
    mavenCentral()
}

configure<JavaPluginExtension> {
    toolchain {
        languageVersion = JavaLanguageVersion.of(libs.versions.java.get())
    }
}

dependencies {
    // ICU4J and a JSON parser, and nothing from Spring.
    //
    // `java.text.MessageFormat` cannot do this job: it has no CLDR plural rules,
    // so Polish `one/few/many/other` — "1 zadanie", "3 zadania", "5 zadań" —
    // is simply not expressible. ICU4J carries the CLDR data.
    //
    // This module is referenced by application layers, which must stay
    // framework-free, so it deliberately depends on nothing else. Jackson reads the
    // catalogue files and is `implementation`, so no layer can use it through here;
    // the BOM only gives it the version Spring Boot manages.
    implementation(libs.kotlin.stdlib.jdk8)
    api(libs.icu4j)
    implementation(platform(libs.spring.boot.dependencies))
    implementation(libs.jackson.databind)

    testImplementation(libs.kotlin.test.junit5)
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.withType<Test> {
    jvmArgs("-Xshare:off")
    useJUnitPlatform()
}

// ktlint and detekt run on the Kotlin compiler they declare, which the Spring Boot BOM would replace with the Kotlin it manages.
configurations.matching { it.name.startsWith("ktlint") || it.name == "detekt" }.configureEach {
    resolutionStrategy.eachDependency {
        if (requested.group == "org.jetbrains.kotlin") {
            requested.version?.let(::useVersion)
        }
    }
}

configure<org.jlleitschuh.gradle.ktlint.KtlintExtension> {
    version.set(
        libs.versions.ktlint.engine
            .get(),
    )
    debug.set(false)
    verbose.set(true)
    android.set(false)
    outputToConsole.set(true)
    outputColorName.set("RED")
    ignoreFailures.set(false)
    enableExperimentalRules.set(true)
    filter {
        exclude { element -> element.file.path.contains("generated/") }
    }
}

tasks.withType<Detekt>().configureEach {
    config.setFrom(
        files(
            "${rootProject.projectDir}/../config/detekt/detekt.yml",
            "${rootProject.projectDir}/../config/detekt/detekt-libraries.yml",
        ),
    )
    buildUponDefaultConfig = true
    allRules = true
}

tasks.matching { it.name == "detekt" }.configureEach {
    dependsOn(tasks.matching { it.name == "detektMain" || it.name == "detektTest" })
}

tasks.named("check") {
    dependsOn("detekt")
}

dokka {
    moduleName.set("shared-translation")
    dokkaPublications.named("html") {
        outputDirectory.set(rootProject.layout.projectDirectory.dir("../docs/dokka/shared-translation"))
    }
    dokkaSourceSets.named("main") {
        jdkVersion.set(25)
        reportUndocumented.set(false)
        skipDeprecated.set(false)
    }
}

tasks.withType<JacocoReport>().configureEach {
    reports {
        xml.required = true
        html.required = true
    }
}

tasks.named("test") {
    finalizedBy("jacocoTestReport")
}

tasks.named("sonar") {
    dependsOn("jacocoTestReport")
}

sonar {
    properties {
        property("sonar.projectKey", "veds-shared-translation")
        property("sonar.projectName", "veds shared-translation")
        property("sonar.issue.ignore.multicriteria", "tests")
        property("sonar.issue.ignore.multicriteria.tests.ruleKey", "kotlin:S107")
        property("sonar.issue.ignore.multicriteria.tests.resourceKey", "**/src/test/**/*.kt")
    }
}
