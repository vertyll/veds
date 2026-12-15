// Resolves every dependency and plugin of the build, its included builds and buildSrc through the Nexus mirror when CI
// provides its address and credentials; without them the build resolves from the repositories it declares.
val mirrorUrl: String? = System.getenv("NEXUS_MIRROR_URL")
val mirrorUsername: String? = System.getenv("NEXUS_USERNAME")
val mirrorPassword: String? = System.getenv("NEXUS_PASSWORD")

if (!mirrorUrl.isNullOrBlank() && !mirrorUsername.isNullOrBlank() && !mirrorPassword.isNullOrBlank()) {
    fun RepositoryHandler.useMirror() {
        all {
            if (this !is MavenArtifactRepository || url.toString() != mirrorUrl) {
                remove(this)
            }
        }
        maven {
            url = uri(mirrorUrl)
            credentials {
                username = mirrorUsername
                password = mirrorPassword
            }
        }
    }

    beforeSettings {
        pluginManagement.repositories.useMirror()
        dependencyResolutionManagement.repositories.useMirror()
    }
    allprojects {
        buildscript.repositories.useMirror()
        repositories.useMirror()
    }
}
