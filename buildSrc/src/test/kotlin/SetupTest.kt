import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.awt.Color
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO

class SetupTest {
    @get:Rule val folder = TemporaryFolder()
    private val root get() = folder.root
    private val properties get() = root.resolve("app.properties")

    @Before fun before() {
        properties.writeText("# A note = kept\nname=Starter\nid=com.example.starter\ncolor=#2563eb\nicon.background=#2563eb\napi.dev=https://a/\napi.live=https://a/\nversion=1.0.0\nbuild=0\n")
        code("main", "com/example/starter/ui/Screen.kt", "package com.example.starter.ui\n\nimport com.example.starter.R\nimport com.example.starters.Other\n")
        code("test", "com/example/starter/ScreenTest.kt", "package com.example.starter\n")
        root.resolve("app/schemas/com.example.starter.data.Db").mkdirs()
    }

    private fun code(set: String, path: String, text: String) =
        root.resolve("app/src/$set/kotlin/$path").apply { parentFile.mkdirs() }.writeText(text)

    private fun read(set: String, path: String) = root.resolve("app/src/$set/kotlin/$path").readText()

    private fun start(name: String = "My Shop", id: String = "in.mycompany.shop", colour: String? = null, icon: File? = null, api: String? = null) =
        setUp(root, NewApp(name, id, colour, icon, api))

    private fun files() = root.walk().filter { it.isFile }.associate { it.path to it.readBytes().toList() }

    private fun picture(size: Int = 512, draw: (java.awt.Graphics2D) -> Unit): File = root.resolve("logo.png").also { file ->
        val image = BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB)
        image.createGraphics().run { draw(this); dispose() }
        ImageIO.write(image, "png", file)
    }

    @Test fun `package IDs are checked`() {
        for (good in listOf("com.mycompany.shop", "in.mycompany.fun", "a.b", "com.My_App2.x")) assertNull(good, problemWithId(good))
        for (bad in listOf("shop", "com.my-shop.app", "com.2go.app", "com..app", ".com.app", "com.app.", "com.new.app", "com.my shop", "", "com.দোকান.app", "com.a".padEnd(160, 'b'))) {
            assertNotNull(bad, problemWithId(bad))
        }
    }

    @Test fun `code moves to the new package, with backticks where Kotlin needs them`() {
        start()
        assertEquals("package `in`.mycompany.shop.ui\n\nimport `in`.mycompany.shop.R\nimport com.example.starters.Other\n", read("main", "in/mycompany/shop/ui/Screen.kt"))
        assertEquals("package `in`.mycompany.shop\n", read("test", "in/mycompany/shop/ScreenTest.kt"))
        assertFalse(root.resolve("app/src/main/kotlin/com").exists())
        assertEquals(listOf("in.mycompany.shop.data.Db"), root.resolve("app/schemas").list().orEmpty().toList())
    }

    @Test fun `it can move again, also into and out of its own folder`() {
        for (id in listOf("in.a.shop", "com.example.starter", "com.example.starter.shop", "com.example", "com.example")) {
            start(id = id)
            val path = id.replace('.', '/')
            assertTrue(read("main", "$path/ui/Screen.kt").startsWith("package ${kotlinPackage(id)}.ui\n"))
            assertEquals(2, root.resolve("app/src").walk().count { it.extension == "kt" })
            assertEquals(id, AppSettings.read(properties)["id"])
        }
    }

    @Test fun `mistakes change nothing`() {
        val notAPicture = root.resolve("logo.txt").apply { writeText("hello") }
        val before = files()
        val mistakes = listOf<() -> Unit>(
            { start(name = "  ") },
            { start(name = "Two\nlines") },
            { start(name = "x".repeat(51)) },
            { start(id = "shop") },
            { start(colour = "red") },
            { start(api = "ftp://x") },
            { start(api = "http://api.mycompany.in/") },
            { start(icon = root.resolve("missing.png")) },
            { start(icon = notAPicture) },
        )
        for (mistake in mistakes) {
            assertThrows(IllegalArgumentException::class.java) { mistake() }
            assertEquals(before, files())
        }
        val small = picture(size = 64) { it.fillRect(0, 0, 64, 64) }
        assertThrows(IllegalArgumentException::class.java) { start(icon = small) }
        assertEquals("Starter", AppSettings.read(properties)["name"])
    }

    @Test fun `settings keep their notes and order`() {
        start(name = "Ma's = \"Best\" & Co", colour = "#E11D48", api = "https://api.mycompany.in/v1")
        val lines = properties.readLines()
        assertEquals("# A note = kept", lines[0])
        assertEquals("name=Ma's = \"Best\" & Co", lines[1])
        val app = AppSettings.read(properties)
        assertEquals("Ma's = \"Best\" & Co", app["name"])
        assertEquals("#e11d48", app["color"])
        assertEquals("https://api.mycompany.in/v1/", app["api.live"])
        start(api = "http://10.0.2.2:8000")
        assertEquals("http://10.0.2.2:8000/", AppSettings.read(properties)["api.dev"])
        assertEquals("https://api.mycompany.in/v1/", AppSettings.read(properties)["api.live"])
    }

    @Test fun `every icon size is made for any name`() {
        for (name in listOf("My Shop", "দোকান", "दुकान", "🍕 Pizza", "7 Days", "- Dash")) {
            start(name = name)
            for ((density, size) in mapOf("mdpi" to 108, "xxxhdpi" to 432)) for (part in listOf("foreground", "monochrome")) {
                val icon = ImageIO.read(root.resolve("app/src/main/res/mipmap-$density/ic_launcher_$part.png"))
                assertEquals(size, icon.width)
                assertTrue("$name $part is empty", (0 until size).any { icon.getRGB(it, size / 2) ushr 24 > 200 })
                assertEquals("$name $part touches the edge", 0, icon.getRGB(2, size / 2) ushr 24)
            }
        }
        assertEquals(512, ImageIO.read(root.resolve("store/icon.png")).width)
    }

    @Test fun `the icon background suits the logo`() {
        fun background(draw: (java.awt.Graphics2D) -> Unit): String {
            start(colour = "#2563eb", icon = picture(draw = draw))
            return AppSettings.read(properties)["icon.background"]
        }
        // A see-through white logo stands out on the brand colour. A blue one would disappear on it.
        assertEquals("#2563eb", background { it.color = Color.WHITE; it.fillOval(100, 100, 300, 300) })
        assertEquals("#ffffff", background { it.color = Color(0x1D4ED8); it.fillOval(100, 100, 300, 300) })
        // A logo with its own background keeps it.
        assertEquals("#00aa55", background { it.color = Color(0x00AA55); it.fillRect(0, 0, 512, 512); it.color = Color.WHITE; it.fillOval(150, 150, 200, 200) })
    }

    @Test fun `versions go up`() {
        assertEquals("1.0.0", nextVersion("1.0.0", 0, null))
        assertEquals("1.0.1", nextVersion("1.0.0", 1, null))
        assertEquals("1.10.0", nextVersion("1.9.9", 5, "1.10.0"))
        assertEquals("1.0.0", nextVersion("1.0.0", 0, "1.0.0"))
        for (wrong in listOf("1.0.0", "0.9.9", "2", "2.0", "v2.0.0", "2.0.0-beta")) {
            assertThrows(wrong, IllegalArgumentException::class.java) { nextVersion("1.0.0", 1, wrong) }
        }
    }

    @Test fun `special characters are escaped for Android and Java`() {
        assertEquals("\"Ma\\'s \\\"Best\\\" \\\\ @home\"", androidString("Ma's \"Best\" \\ @home"))
        assertEquals("\"https://a/\\\"b\"", javaString("https://a/\"b"))
    }
}
