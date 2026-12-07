package apuw.recepti.ui

import apuw.recepti.export.PdfExporter
import apuw.recepti.model.Recipe
import javafx.application.Platform
import javafx.beans.binding.Bindings
import javafx.geometry.Insets
import javafx.geometry.Pos
import javafx.scene.control.Label
import javafx.scene.control.ScrollPane
import javafx.scene.image.ImageView
import javafx.scene.image.PixelFormat
import javafx.scene.image.WritableImage
import javafx.scene.layout.VBox
import org.apache.pdfbox.Loader
import org.apache.pdfbox.rendering.PDFRenderer
import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong

/**
 * Pregled ispisa: stvarno generira PDF i prikazuje njegove stranice,
 * tako da je ono što se vidi točno ono što će se ispisati.
 */
class PreviewPane {
    private val pages =
        VBox(18.0).apply {
            alignment = Pos.TOP_CENTER
            padding = Insets(18.0)
            styleClass += "preview-pages"
        }
    val root =
        ScrollPane(pages).apply {
            isFitToWidth = true
            styleClass += "preview"
        }

    private val executor =
        Executors.newSingleThreadExecutor { r -> Thread(r, "pregled-ispisa").apply { isDaemon = true } }
    private val generation = AtomicLong()

    /** Iscrtava recept u pozadini; ako u međuvremenu stigne novija verzija, starija se preskače. */
    fun show(recipe: Recipe) {
        val gen = generation.incrementAndGet()
        executor.execute {
            if (gen != generation.get()) return@execute
            val result = runCatching { render(recipe) }
            Platform.runLater {
                if (gen != generation.get()) return@runLater
                result
                    .onSuccess(::setPages)
                    .onFailure { pages.children.setAll(Label("Pregled nije uspio: ${it.message}")) }
            }
        }
    }

    private fun render(recipe: Recipe): List<WritableImage> {
        val bytes = ByteArrayOutputStream().also { PdfExporter.export(recipe, it) }.toByteArray()
        return Loader.loadPDF(bytes).use { doc ->
            val renderer = PDFRenderer(doc)
            (0 until doc.numberOfPages).map { toFx(renderer.renderImage(it, RENDER_SCALE)) }
        }
    }

    private fun setPages(images: List<WritableImage>) {
        pages.children.setAll(
            images.map { img ->
                ImageView(img).apply {
                    isPreserveRatio = true
                    isSmooth = true
                    fitWidthProperty().bind(Bindings.min(root.widthProperty().subtract(52.0), MAX_PAGE_WIDTH))
                    styleClass += "preview-page"
                }
            },
        )
    }

    private fun toFx(img: BufferedImage): WritableImage {
        val w = img.width
        val h = img.height
        val pixels = img.getRGB(0, 0, w, h, null, 0, w)
        return WritableImage(w, h).apply {
            pixelWriter.setPixels(0, 0, w, h, PixelFormat.getIntArgbInstance(), pixels, 0, w)
        }
    }

    companion object {
        private const val RENDER_SCALE = 2f
        private const val MAX_PAGE_WIDTH = 820.0
    }
}
