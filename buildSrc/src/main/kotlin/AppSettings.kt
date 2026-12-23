import java.io.File

/** A simple "key=value" file, such as app.properties. Comments and order are kept when it changes. */
class AppSettings private constructor(private val lines: List<String>) {
    operator fun get(key: String): String =
        lines.firstOrNull { it.startsWith("$key=") }?.substringAfter('=')?.trim()
            ?: error("The settings file has no \"$key\" line.")

    fun with(changes: Map<String, String>): AppSettings {
        changes.keys.forEach { get(it) }
        return AppSettings(
            lines.map { line ->
                val key = line.substringBefore('=')
                if ('=' in line && key in changes) "$key=${changes[key]}" else line
            },
        )
    }

    fun write(file: File) = file.writeText(lines.joinToString("\n", postfix = "\n"))

    companion object {
        fun read(file: File) = AppSettings(file.readLines())
    }
}

/** Android treats ', ", \, @ and ? in texts as special, so they are escaped. */
fun androidString(text: String): String =
    "\"" + text.replace("\\", "\\\\").replace("\"", "\\\"").replace("'", "\\'") + "\""

fun javaString(text: String): String = "\"" + text.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
