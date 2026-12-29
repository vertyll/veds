plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.spring)
    alias(libs.plugins.kotlin.jpa)
    alias(libs.plugins.spring.boot)
    alias(libs.plugins.spring.dependency.management)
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
    implementation(project(":mail-application"))
    implementation(project(":mail-domain"))
    implementation("com.vertyll.veds:shared-web")
    implementation("com.vertyll.veds:shared-translation")
    implementation("com.vertyll.veds:shared-translation-client")
    implementation("com.vertyll.veds:shared-saga-engine")
    implementation("com.vertyll.veds:shared-messaging-kafka")
    implementation("com.vertyll.veds:shared-authz")
    implementation("com.vertyll.veds:shared-authz-client")
    implementation("com.vertyll.veds:iam-contracts")
    implementation("com.vertyll.veds:mail-contracts")

    implementation(libs.bundles.spring.boot.common)
    implementation(libs.bundles.spring.boot.webmvc.security)
    implementation(libs.bundles.spring.boot.mail)
    implementation(libs.springdoc.openapi.starter.webmvc.ui)
    implementation(libs.spring.boot.starter.flyway)
    implementation(libs.flyway.database.postgresql)

    runtimeOnly(libs.postgresql)

    testImplementation("com.vertyll.veds:shared-archunit")

    testImplementation(libs.bundles.test.common)
    testImplementation(libs.bundles.test.mail)
    testRuntimeOnly(libs.junit.platform.launcher)
}

allOpen {
    annotation("jakarta.persistence.Entity")
    annotation("jakarta.persistence.MappedSuperclass")
    annotation("jakarta.persistence.Embeddable")
}

// The description of the API that a test writes out, for the linter; an output, so that the build cache keeps it.
tasks.test {
    outputs.dir(layout.buildDirectory.dir("openapi"))
}
