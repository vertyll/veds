import dev.detekt.gradle.Detekt
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.spring)
    alias(libs.plugins.kotlin.kapt)
    alias(libs.plugins.spring.boot)
    alias(libs.plugins.spring.dependency.management)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
    alias(libs.plugins.dokka)
    jacoco
    alias(libs.plugins.sonarqube)
}

group = "com.vertyll.veds"
version = "0.0.1-SNAPSHOT"
description = "Keycloak authentication, HTTP concurrency helpers and shared configuration"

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

tasks.bootJar {
    enabled = false
}

tasks.jar {
    enabled = true
}

dependencies {
    implementation(libs.spring.boot.starter)
    implementation(libs.kotlin.reflect)
    implementation(libs.kotlin.stdlib.jdk8)

    // Security, part of this module's public surface
    api("com.vertyll.veds:shared-authz")
    api("com.vertyll.veds:shared-error")
    api("com.vertyll.veds:shared-flow")
    api("com.vertyll.veds:shared-paging")
    api(libs.bundles.web.api)
    api(libs.springframework.tx)

    // OpenAPI: only contributes a bean when the service already brings springdoc
    compileOnly(libs.swagger.core)
    compileOnly(libs.swagger.core.models)
    compileOnly(libs.springdoc.openapi.starter.common)
    // JPA: only a service with a database reads a list from it
    compileOnly(libs.jakarta.persistence.api)
    // RestClient: only a service that calls another one has it
    compileOnly(libs.spring.boot.restclient)
    // Reactor: only the reactive converter and filter need it, and the gateway brings it
    compileOnly("io.projectreactor:reactor-core")
    // Carries the flow id between the threads of a reactive request: only the gateway brings it
    compileOnly(libs.micrometer.context.propagation)
    // The service brings these: Spring MVC, the container's mapper, which a problem document is serialized with,
    // the servlet API, and the validator that checks the constraints on the configuration properties
    compileOnly(libs.springframework.webmvc)
    compileOnly(libs.jackson.databind)
    compileOnly(libs.jakarta.servlet.api)
    compileOnly(libs.jakarta.validation.api)

    kapt(libs.spring.boot.configuration.processor)

    testImplementation(libs.bundles.test.common)
    testImplementation(libs.swagger.core)
    testImplementation(libs.swagger.core.models)
    testImplementation(libs.springdoc.openapi.starter.common)
    testImplementation(libs.springframework.webmvc)
    testImplementation(libs.jackson.databind)
    testImplementation(libs.jakarta.servlet.api)
    testImplementation(libs.jakarta.persistence.api)
    testImplementation(libs.spring.boot.restclient)
    testImplementation("io.projectreactor:reactor-core")
    testImplementation(libs.micrometer.context.propagation)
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

tasks.withType<KotlinCompile>().configureEach {
    compilerOptions {
        freeCompilerArgs.addAll(
            "-Xjsr305=strict",
        )
    }
}

tasks.withType<Test> {
    jvmArgs("-Xshare:off")
    useJUnitPlatform()
    maxParallelForks = (Runtime.getRuntime().availableProcessors() / 2).coerceAtLeast(1)
}

dokka {
    moduleName.set("shared-web")
    dokkaPublications.named("html") {
        outputDirectory.set(rootProject.layout.projectDirectory.dir("../docs/dokka/shared-web"))
    }
    dokkaSourceSets.named("main") {
        jdkVersion.set(25)
        reportUndocumented.set(false)
        skipDeprecated.set(false)
        suppressGeneratedFiles.set(true)
        sourceLink {
            localDirectory.set(file("src/main/kotlin"))
            remoteUrl("https://github.com/vertyll/veds/tree/main/shared-web/src/main/kotlin")
            remoteLineSuffix.set("#L")
        }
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
        property("sonar.projectKey", "veds-shared-web")
        property("sonar.projectName", "veds shared-web")
        property("sonar.issue.ignore.multicriteria", "tests")
        property("sonar.issue.ignore.multicriteria.tests.ruleKey", "kotlin:S107")
        property("sonar.issue.ignore.multicriteria.tests.resourceKey", "**/src/test/**/*.kt")
    }
}
