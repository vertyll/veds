import dev.detekt.gradle.Detekt

plugins {
    jacoco
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.spring.dependency.management)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
    alias(libs.plugins.dokka)
    alias(libs.plugins.sonarqube)
}

group = "com.vertyll.veds"
version = "0.0.1-SNAPSHOT"
description = "The flow id that names one request in the logs of every service it went through"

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

dependencyManagement {
    imports {
        mavenBom(
            libs.spring.boot.dependencies
                .get()
                .toString(),
        )
    }
}

dependencies {
    implementation(libs.kotlin.stdlib.jdk8)
    implementation(libs.slf4j.api)

    testImplementation(libs.kotlin.test.junit5)
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
    // SLF4J keeps the logging context only where a logging library is there to read it
    testRuntimeOnly(libs.logback.classic)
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
    moduleName.set("shared-flow")
    dokkaPublications.named("html") {
        outputDirectory.set(rootProject.layout.projectDirectory.dir("../docs/dokka/shared-flow"))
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
        property("sonar.projectKey", "veds-shared-flow")
        property("sonar.projectName", "veds shared-flow")
        property("sonar.issue.ignore.multicriteria", "tests")
        property("sonar.issue.ignore.multicriteria.tests.ruleKey", "kotlin:S107")
        property("sonar.issue.ignore.multicriteria.tests.resourceKey", "**/src/test/**/*.kt")
    }
}
