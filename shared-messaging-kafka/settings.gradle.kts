pluginManagement {
    repositories {
        mavenCentral()
        gradlePluginPortal()
    }
}

rootProject.name = "shared-messaging-kafka"

includeBuild("../shared-flow")
