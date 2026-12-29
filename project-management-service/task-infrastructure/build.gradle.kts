plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.spring)
    alias(libs.plugins.kotlin.jpa)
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
    implementation(project(":task-application"))
    implementation(project(":task-domain"))
    implementation(project(":project-domain"))
    implementation("com.vertyll.veds:shared-web")
    implementation("com.vertyll.veds:shared-authz")
    implementation("com.vertyll.veds:shared-translation")
    implementation("com.vertyll.veds:shared-messaging-kafka")
    implementation("com.vertyll.veds:file-contracts")
    implementation("com.vertyll.veds:project-management-contracts")

    implementation(libs.bundles.spring.boot.common)
    implementation(libs.bundles.spring.boot.webmvc.security)
    implementation(libs.springdoc.openapi.starter.webmvc.ui)

    testImplementation(project(":project-management-bootstrap")) {
        // The application class, its configuration and the schema; the modules it assembles
        // are on the test classpath already or added below, so nothing comes back around.
        isTransitive = false
    }
    testImplementation("com.vertyll.veds:shared-archunit")
    testImplementation(libs.spring.boot.starter.flyway)
    testImplementation(libs.flyway.database.postgresql)
    testImplementation(libs.bundles.test.common)

    testRuntimeOnly("com.vertyll.veds:shared-authz-client")
    testRuntimeOnly("com.vertyll.veds:shared-translation-client")
    testRuntimeOnly(project(":project-infrastructure"))
    testRuntimeOnly(libs.postgresql)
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
