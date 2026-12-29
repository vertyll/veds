pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
    }
}

rootProject.name = "project-management-service"

include(
    ":project-domain",
    ":project-application",
    ":project-infrastructure",
    ":task-domain",
    ":task-application",
    ":task-infrastructure",
    ":project-management-bootstrap",
)

includeBuild("../shared-saga-api")
includeBuild("../shared-error")
includeBuild("../shared-flow")
includeBuild("../shared-paging")
includeBuild("../shared-web")
includeBuild("../shared-archunit")
includeBuild("../shared-authz")
includeBuild("../shared-authz-client")
includeBuild("../shared-translation")
includeBuild("../shared-translation-client")
includeBuild("../shared-saga-engine")
includeBuild("../shared-messaging-kafka")
includeBuild("../project-management-contracts")
includeBuild("../file-contracts")
includeBuild("../mail-contracts")
includeBuild("../iam-contracts")
