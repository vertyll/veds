import dev.detekt.gradle.Detekt
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

plugins {
    jacoco
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.spring)
    alias(libs.plugins.spring.boot)
    alias(libs.plugins.spring.dependency.management)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
    alias(libs.plugins.sonarqube)
}

group = "com.vertyll.veds"
version = "0.0.1-SNAPSHOT"
description = "API Gateway Microservice"

extra["author"] = "Mikołaj Gawron"
extra["email"] = "gawrmiko@gmail.com"

repositories {
    mavenCentral()
    maven { url = uri("https://packages.confluent.io/maven/") }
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
        mavenBom(
            libs.spring.cloud.dependencies
                .get()
                .toString(),
        )
    }
}

dependencies {
    implementation("com.vertyll.veds:shared-web")

    implementation(libs.bundles.spring.boot.common)

    implementation(libs.bundles.spring.boot.gateway)
    implementation(libs.bundles.gateway.kotlin)
    // With spring.reactor.context-propagation, the flow id follows a request from thread to thread
    runtimeOnly(libs.micrometer.context.propagation)

    implementation(libs.springdoc.openapi.starter.webflux.ui)

    if (System.getProperty("os.name").startsWith("Mac")) {
        val arch = if (System.getProperty("os.arch") == "aarch64") "osx-aarch_64" else "osx-x86_64"
        runtimeOnly(variantOf(libs.netty.resolver.dns.native.macos) { classifier(arch) })
    }

    testImplementation(libs.bundles.test.common)
    testImplementation(libs.bundles.test.gateway)
    testRuntimeOnly(libs.junit.platform.launcher)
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
    config.setFrom(files("${rootProject.projectDir}/../config/detekt/detekt.yml"))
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
        property("sonar.projectKey", "veds-api-gateway")
        property("sonar.projectName", "veds api-gateway")
        property("sonar.issue.ignore.multicriteria", "tests")
        property("sonar.issue.ignore.multicriteria.tests.ruleKey", "kotlin:S107")
        property("sonar.issue.ignore.multicriteria.tests.resourceKey", "**/src/test/**/*.kt")
    }
}
