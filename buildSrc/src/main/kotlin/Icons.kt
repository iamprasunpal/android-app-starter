import java.awt.Color
import java.awt.Font
import java.awt.RenderingHints
import java.awt.geom.AffineTransform
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.max
import kotlin.math.pow
import kotlin.math.roundToInt

private val densities = mapOf("mdpi" to 108, "hdpi" to 162, "xhdpi" to 216, "xxhdpi" to 324, "xxxhdpi" to 432)

/**
 * Makes every icon size, plus the 512 × 512 picture that the Play Store asks for.
 *
 * Android cuts icons into different shapes and may hide the outer third, so the
 * picture stays inside the middle.
 *
 * @return the background colour that suits the icon
 */
fun makeIcons(root: File, picture: File?, name: String, brand: Color): Color {
    System.setProperty("java.awt.headless", "true")
    val background: Color
    val drawing: BufferedImage
    val share: Double

    if (picture == null) {
        background = brand
        drawing = letter(name, if (contrast(brand, Color.WHITE) >= 3) Color.WHITE else Color(0x1A1C20))
        share = 0.42
    } else {
        val image = readPicture(picture)
        if (hasTransparency(image)) {
            val average = averageColour(image)
            background = listOf(brand, Color.WHITE, Color(0x1A1C20)).first { contrast(it, average) >= 2.5 || it == Color(0x1A1C20) }
            drawing = trim(image)
            share = 0.5
        } else {
            // A picture with its own background fills the icon, and its corner colour goes on around it.
            background = Color(image.getRGB(0, 0))
            drawing = image
            share = 0.67
        }
    }

    densities.forEach { (density, size) ->
        val folder = root.resolve("app/src/main/res/mipmap-$density").apply { mkdirs() }
        val icon = place(drawing, size, share)
        save(icon, folder.resolve("ic_launcher_foreground.png"))
        // Used by phones that recolour icons to match the wallpaper.
        save(silhouette(icon, background), folder.resolve("ic_launcher_monochrome.png"))
    }

    val store = place(drawing, 768, share).getSubimage(128, 128, 512, 512)
    val square = BufferedImage(512, 512, BufferedImage.TYPE_INT_RGB)
    square.createGraphics().run {
        color = background
        fillRect(0, 0, 512, 512)
        drawImage(store, 0, 0, null)
        dispose()
    }
    save(square, root.resolve("store/icon.png").apply { parentFile.mkdirs() })
    return background
}

private fun readPicture(file: File): BufferedImage {
    require(file.isFile) { "There is no picture at $file." }
    val image = ImageIO.read(file) ?: throw IllegalArgumentException("${file.name} is not a PNG or JPG picture.")
    require(image.width >= 192 && image.height >= 192) {
        "${file.name} is ${image.width} × ${image.height}. Use a picture of at least 512 × 512, so the icon is not blurry."
    }
    return BufferedImage(image.width, image.height, BufferedImage.TYPE_INT_ARGB).apply {
        createGraphics().run {
            drawImage(image, 0, 0, null)
            dispose()
        }
    }
}

private fun alpha(rgb: Int) = rgb ushr 24

private fun hasTransparency(image: BufferedImage): Boolean =
    listOf(0 to 0, image.width - 1 to 0, 0 to image.height - 1, image.width - 1 to image.height - 1)
        .any { (x, y) -> alpha(image.getRGB(x, y)) < 128 }

private fun trim(image: BufferedImage): BufferedImage {
    val xs = (0 until image.width).filter { x -> (0 until image.height).any { alpha(image.getRGB(x, it)) > 8 } }
    val ys = (0 until image.height).filter { y -> (0 until image.width).any { alpha(image.getRGB(it, y)) > 8 } }
    require(xs.isNotEmpty() && ys.isNotEmpty()) { "The picture is completely see-through." }
    return image.getSubimage(xs.first(), ys.first(), xs.last() - xs.first() + 1, ys.last() - ys.first() + 1)
}

private fun averageColour(image: BufferedImage): Color {
    var red = 0L; var green = 0L; var blue = 0L; var count = 0L
    for (y in 0 until image.height) for (x in 0 until image.width) {
        val pixel = image.getRGB(x, y)
        if (alpha(pixel) < 128) continue
        red += pixel shr 16 and 255; green += pixel shr 8 and 255; blue += pixel and 255; count++
    }
    count = max(count, 1)
    return Color((red / count).toInt(), (green / count).toInt(), (blue / count).toInt())
}

/** The first letter of the name, or a circle if this computer has no font for it. */
private fun letter(name: String, colour: Color): BufferedImage {
    val first = name.trim().let { it.substring(0, it.offsetByCodePoints(0, 1)) }.uppercase()
    val font = Font(Font.SANS_SERIF, Font.BOLD, 800)
    val image = BufferedImage(1000, 1000, BufferedImage.TYPE_INT_ARGB)
    image.createGraphics().run {
        color = colour
        setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        val outline = font.createGlyphVector(fontRenderContext, first).outline
        val bounds = outline.bounds2D
        if (font.canDisplayUpTo(first) == -1 && !bounds.isEmpty) {
            val scale = 960 / max(bounds.width, bounds.height)
            translate(500.0, 500.0)
            scale(scale, scale)
            translate(-bounds.centerX, -bounds.centerY)
            fill(outline)
        } else {
            fillOval(150, 150, 700, 700)
        }
        dispose()
    }
    return image
}

/** Centres the picture on a clear square, taking up the given share of it. */
private fun place(image: BufferedImage, size: Int, share: Double): BufferedImage {
    val scale = size * share / max(image.width, image.height)
    var source = image
    // Halving step by step keeps small sizes sharp.
    while (source.width * 0.5 > image.width * scale && source.width > 2 && source.height > 2) {
        source = scaled(source, source.width / 2, source.height / 2)
    }
    val width = max(1, (image.width * scale).roundToInt())
    val height = max(1, (image.height * scale).roundToInt())
    return BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB).apply {
        createGraphics().run {
            drawImage(scaled(source, width, height), (size - width) / 2, (size - height) / 2, null)
            dispose()
        }
    }
}

private fun scaled(image: BufferedImage, width: Int, height: Int) =
    BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB).apply {
        createGraphics().run {
            setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC)
            drawImage(image, AffineTransform.getScaleInstance(width.toDouble() / image.width, height.toDouble() / image.height), null)
            dispose()
        }
    }

/** The same shape in one colour. Parts that look like the background become see-through. */
private fun silhouette(image: BufferedImage, background: Color): BufferedImage {
    val result = BufferedImage(image.width, image.height, BufferedImage.TYPE_INT_ARGB)
    for (y in 0 until image.height) for (x in 0 until image.width) {
        val pixel = image.getRGB(x, y)
        val difference = (contrast(Color(pixel), background) - 1).coerceIn(0.0, 1.0)
        result.setRGB(x, y, (alpha(pixel) * difference).roundToInt() shl 24 or 0xFFFFFF)
    }
    return result
}

private fun save(image: BufferedImage, file: File) = check(ImageIO.write(image, "png", file)) { "Could not save $file." }

/** How well two colours stand apart, from 1 (the same) to 21 (black on white). */
fun contrast(a: Color, b: Color): Double {
    fun light(colour: Color): Double {
        val (red, green, blue) = listOf(colour.red, colour.green, colour.blue).map {
            val part = it / 255.0
            if (part <= 0.03928) part / 12.92 else ((part + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * red + 0.7152 * green + 0.0722 * blue
    }
    val (dark, bright) = listOf(light(a), light(b)).sorted()
    return (bright + 0.05) / (dark + 0.05)
}
