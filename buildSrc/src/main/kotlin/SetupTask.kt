import org.gradle.api.DefaultTask
import org.gradle.api.GradleException
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.Internal
import org.gradle.api.tasks.Optional
import org.gradle.api.tasks.TaskAction
import org.gradle.api.tasks.UntrackedTask
import org.gradle.api.tasks.options.Option
import java.awt.Color
import java.io.File

data class NewApp(val name: String, val id: String, val colour: String?, val icon: File?, val api: String?)

/** Turns the project into the new app. Everything is checked before the first file changes. */
fun setUp(root: File, new: NewApp) {
    val file = root.resolve("app.properties")
    val settings = AppSettings.read(file)
    val name = new.name.trim()
    val colour = (new.colour ?: settings["color"]).lowercase()
    val api = new.api?.let { if (it.endsWith("/")) it else "$it/" }

    require(name.isNotEmpty() && name.none { it.isISOControl() }) { "The app needs a name on one line." }
    require(name.length <= 50) { "\"$name\" is too long. The Play Store allows 30 characters." }
    problemWithId(new.id)?.let { throw IllegalArgumentException("$it\nYou gave: ${new.id}") }
    require(colour.matches(Regex("#[0-9a-f]{6}"))) { "Write the colour like #2563eb. You gave: $colour" }
    require(api == null || api.matches(Regex("(https://|http://(10\\.0\\.2\\.2|localhost)[:/])[^\\s\"\\\\]*"))) {
        "The API address must start with https://. For a server on your own computer, use http://10.0.2.2:8000/. You gave: ${new.api}"
    }

    val background = makeIcons(root, new.icon, name, Color.decode(colour))
    renamePackage(root.resolve("app"), settings["id"], new.id)
    val changes = mutableMapOf(
        "name" to name,
        "id" to new.id,
        "color" to colour,
        "icon.background" to "#%02x%02x%02x".format(background.red, background.green, background.blue),
    )
    if (api != null) {
        changes["api.dev"] = api
        // A server on your own computer is only for the test version.
        if (api.startsWith("https://")) changes["api.live"] = api
    }
    settings.with(changes).write(file)
}

@UntrackedTask(because = "It changes the project itself")
abstract class SetupTask : DefaultTask() {
    @get:Internal abstract val root: DirectoryProperty

    @get:Input
    @get:Option(option = "name", description = "The app's name")
    abstract val appName: Property<String>

    @get:Input
    @get:Option(option = "id", description = "The package ID, such as com.example.myshop")
    abstract val appId: Property<String>

    @get:Input @get:Optional
    @get:Option(option = "color", description = "The main colour, such as #2563eb")
    abstract val colour: Property<String>

    @get:Input @get:Optional
    @get:Option(option = "icon", description = "A square PNG or JPG picture")
    abstract val icon: Property<String>

    @get:Input @get:Optional
    @get:Option(option = "api", description = "Where the app gets its data")
    abstract val api: Property<String>

    @TaskAction
    fun run() = friendly {
        setUp(
            root.get().asFile,
            NewApp(appName.get(), appId.get(), colour.orNull, icon.orNull?.let(::File), api.orNull),
        )
    }
}

/** Shows only the message, because these are mistakes to fix and not crashes. */
internal fun friendly(action: () -> Unit) = try {
    action()
} catch (error: IllegalArgumentException) {
    throw GradleException(error.message ?: "Something in the command is not right.")
} catch (error: IllegalStateException) {
    throw GradleException(error.message ?: "Something in the project is not right.")
}
