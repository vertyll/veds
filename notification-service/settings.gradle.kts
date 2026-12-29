pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
    }
}

rootProject.name = "notification-service"

include(":notification-domain", ":notification-application", ":notification-infrastructure")

includeBuild("../shared-error")
includeBuild("../shared-flow")
includeBuild("../shared-paging")
includeBuild("../shared-web")
includeBuild("../shared-archunit")
includeBuild("../shared-translation")
includeBuild("../shared-translation-client")
includeBuild("../shared-messaging-kafka")
includeBuild("../notification-contracts")
includeBuild("../project-management-contracts")
includeBuild("../mail-contracts")
includeBuild("../iam-contracts")
