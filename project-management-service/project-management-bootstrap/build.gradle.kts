plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.spring)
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
    implementation("com.vertyll.veds:shared-web")
    implementation("com.vertyll.veds:shared-authz-client")
    implementation("com.vertyll.veds:shared-translation-client")
    implementation("com.vertyll.veds:shared-messaging-kafka")

    implementation(libs.bundles.spring.boot.common)
    implementation(libs.bundles.spring.boot.webmvc.security)
    implementation(libs.spring.boot.starter.flyway)
    implementation(libs.flyway.database.postgresql)

    runtimeOnly(project(":project-infrastructure"))
    runtimeOnly(project(":task-infrastructure"))
    runtimeOnly(libs.postgresql)
}
