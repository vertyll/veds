plugins {
    java
    `java-library`
    // ktlint-gradle needs the Kotlin Gradle plugin's classes, though this build compiles no Kotlin.
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.ktlint)
}

group = "com.vertyll.veds"
version = "0.0.1-SNAPSHOT"
description = "Notification bounded-context Avro contracts"

extra["author"] = "Mikołaj Gawron"
extra["email"] = "gawrmiko@gmail.com"

repositories {
    mavenCentral()
}

ktlint {
    version.set(
        libs.versions.ktlint.engine
            .get(),
    )
}

configure<JavaPluginExtension> {
    toolchain {
        languageVersion = JavaLanguageVersion.of(libs.versions.java.get())
    }
}

val avroTools: Configuration = configurations.create("avroTools")
val avroContractsDir = file("$rootDir/../contracts/notification-service")
val avroGeneratedDir = layout.buildDirectory.dir("generated/sources/avro/main/java")
val avroSchemas = fileTree(avroContractsDir) { include("**/*.avsc") }

val generateAvroJava =
    tasks.register<JavaExec>("generateAvroJava") {
        group = "build"
        description = "Generate Java SpecificRecord classes from all Avro schemas owned by the notification bounded context."
        inputs
            .files(avroSchemas)
            .withPropertyName("avroSchemas")
            .withPathSensitivity(PathSensitivity.RELATIVE)
        outputs.dir(avroGeneratedDir).withPropertyName("avroGeneratedDir")
        classpath = avroTools
        mainClass = "org.apache.avro.tool.Main"

        doFirst {
            val outDir = avroGeneratedDir.get().asFile
            outDir.deleteRecursively()
            outDir.mkdirs()
        }
        argumentProviders.add(
            CommandLineArgumentProvider {
                listOf("compile", "schema", "-string") +
                    avroSchemas.files.map { it.absolutePath } +
                    listOf(avroGeneratedDir.get().asFile.absolutePath)
            },
        )
    }

sourceSets {
    main {
        java.srcDir(generateAvroJava)
    }
}

dependencies {
    avroTools(libs.avro.tools) {
        exclude(group = "org.apache.avro", module = "trevni-avro")
        exclude(group = "org.apache.avro", module = "trevni-core")
    }

    api(libs.avro)
}

tasks.jar {
    enabled = true
}
