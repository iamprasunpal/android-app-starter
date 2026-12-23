import java.io.File

private val javaWords = (
    "abstract assert boolean break byte case catch char class const continue default do double else enum extends " +
        "false final finally float for goto if implements import instanceof int interface long native new null package " +
        "private protected public return short static strictfp super switch synchronized this throw throws transient " +
        "true try void volatile while"
    ).split(" ").toSet()

/** Fine in a package ID, but Kotlin needs backticks around them. "in" is common, as in "in.mycompany.shop". */
private val kotlinWords = "as fun in is object typealias typeof val var when".split(" ").toSet()

/** Explains what is wrong with a package ID, or gives null when it is fine. */
fun problemWithId(id: String): String? {
    val parts = id.split(".")
    val word = parts.firstOrNull { it in javaWords }
    return when {
        parts.size < 2 -> "A package ID needs at least two parts with a dot between them, such as com.example.myshop."
        !parts.all { it.matches(Regex("[A-Za-z][A-Za-z0-9_]*")) } ->
            "Each part of a package ID must start with a letter and can only have letters, digits and _."
        word != null -> "\"$word\" is a reserved word in Java, so Android does not allow it in a package ID."
        id.length > 150 -> "This package ID is too long."
        else -> null
    }
}

/** The package ID as it is written in Kotlin code. */
fun kotlinPackage(id: String): String = id.split(".").joinToString(".") { if (it in kotlinWords) "`$it`" else it }

/** Moves the code in every app/src folder to a new package. */
fun renamePackage(app: File, from: String, to: String) {
    if (from == to) return
    val old = Regex("(?<![\\w.`])" + Regex.escape(kotlinPackage(from)) + "(?![\\w`])")
    val new = Regex.escapeReplacement(kotlinPackage(to))

    app.resolve("src").listFiles().orEmpty().map { it.resolve("kotlin") }.filter { it.isDirectory }.forEach { root ->
        val source = root.resolve(from.replace('.', '/'))
        if (!source.isDirectory) return@forEach

        // Moved aside first, because the new folder can be inside the old one.
        val aside = root.resolve(".moving")
        check(source.renameTo(aside)) { "Could not move $source. Close other programs that use it and try again." }
        generateSequence(source.parentFile) { it.parentFile }
            .takeWhile { it != root && it.list().orEmpty().isEmpty() }
            .forEach { it.delete() }

        val target = root.resolve(to.replace('.', '/'))
        target.parentFile.mkdirs()
        check(aside.renameTo(target)) { "Could not move the code to $target." }
        target.walk().filter { it.extension == "kt" }.forEach { it.writeText(it.readText().replace(old, new)) }
    }

    // The notes about each database version are in folders named after the class.
    app.resolve("schemas").listFiles().orEmpty().filter { it.name.startsWith("$from.") }.forEach {
        it.renameTo(it.resolveSibling(to + it.name.removePrefix(from)))
    }
}
