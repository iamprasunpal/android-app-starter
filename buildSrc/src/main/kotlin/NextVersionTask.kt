import org.gradle.api.DefaultTask
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.UntrackedTask
import org.gradle.api.tasks.options.Option

/** The version for the next release. The first release keeps the version it has. */
fun nextVersion(current: String, build: Int, wanted: String?): String {
    fun parts(version: String): List<Int> {
        require(version.matches(Regex("\\d{1,4}\\.\\d{1,4}\\.\\d{1,4}"))) { "Write the version like 1.2.0. You gave: $version" }
        return version.split(".").map { it.toInt() }
    }
    val (major, minor, patch) = parts(current)
    if (wanted == null) return if (build == 0) current else "$major.$minor.${patch + 1}"

    val older = parts(wanted).zip(parts(current)).map { (new, old) -> new.compareTo(old) }.firstOrNull { it != 0 } ?: 0
    require(older > 0 || older == 0 && build == 0) { "Version $wanted is not newer than $current." }
    return wanted
}

@UntrackedTask(because = "It changes the project itself")
abstract class NextVersionTask : DefaultTask() {
    @get:Internal abstract val root: DirectoryProperty

    @get:Input @get:Optional
    @get:Option(option = "to", description = "The new version, such as 1.2.0")
    abstract val to: Property<String>

    @TaskAction
    fun run() = friendly {
        val file = root.get().file("app.properties").asFile
        val app = AppSettings.read(file)
        val build = app["build"].toInt()
        app.with(mapOf("version" to nextVersion(app["version"], build, to.orNull), "build" to "${build + 1}")).write(file)
    }
}
