package apuw.recepti

import apuw.recepti.export.ExportFormat
import apuw.recepti.export.ExportService
import apuw.recepti.export.QuantityFormat
import apuw.recepti.export.TextExporter
import apuw.recepti.model.Ingredient
import apuw.recepti.service.SampleRecipes
import com.lowagie.text.pdf.PdfReader
import com.lowagie.text.pdf.parser.PdfTextExtractor
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path
import kotlin.io.path.name
import kotlin.io.path.readBytes
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ExportTest {
    @TempDir
    lateinit var dir: Path

    @Test
    fun `količine u hrvatskom zapisu`() {
        assertEquals("250 g", QuantityFormat.amount(Ingredient("šećer", 250.0, "g")))
        assertEquals("2,5 dl", QuantityFormat.amount(Ingredient("mlijeko", 2.5, "dl")))
        assertEquals("½ žličice", QuantityFormat.amount(Ingredient("sol", 0.5, "žličice")))
        assertEquals("1½ kom", QuantityFormat.amount(Ingredient("jaja", 1.5, "kom")))
        assertEquals("po potrebi", QuantityFormat.amount(Ingredient("šećer u prahu", null, "po potrebi")))
        assertEquals("2 vrećice", QuantityFormat.amount(Ingredient("vanilin šećer", 2.0, "vrećica")))
        assertEquals("5 žlica", QuantityFormat.amount(Ingredient("šećer", 5.0, "žlice")))
        assertEquals("21 žlica", QuantityFormat.amount(Ingredient("šećer", 21.0, "žlica")))
        assertEquals("1 h 15 min", QuantityFormat.minutes(75))
    }

    @Test
    fun `tekstualni ispis sadrži sve dijelove`() {
        val txt = TextExporter.format(SampleRecipes.cupavci)
        listOf(
            "ČUPAVCI",
            "Pleh:     30 × 40 cm",
            "BISKVIT",
            "• 250 g",
            "Pečenje: 180 °C, 25 min, gornji i donji grijač",
            "SLAGANJE I ZAVRŠNA OBRADA",
            "ČUVANJE",
        ).forEach { assertTrue(it in txt, "nedostaje \"$it\" u:\n$txt") }
        assertTrue(txt.lines().all { it.length <= 64 }, "redak je preširok")
    }

    @Test
    fun `naziv datoteke bez kvačica`() {
        assertEquals("cupavci", ExportService.fileName("Čupavci"))
        assertEquals("dorina-torta-s-visnjama", ExportService.fileName("Đorina torta s višnjama!"))
    }

    @Test
    fun `pdf sadrži hrvatske znakove i počinje svaki recept na novoj stranici`() {
        val service = ExportService(dir)
        val single = service.export(SampleRecipes.kremsnite, ExportFormat.PDF)
        assertEquals("kremsnite.pdf", single.name)
        val singleReader = PdfReader(single.readBytes())
        val text = (1..singleReader.numberOfPages).joinToString("\n") { PdfTextExtractor(singleReader).getTextFromPage(it) }
        listOf("Kremšnite", "Žumanjke", "šlag", "Čuvanje").forEach { assertTrue(it in text, "nedostaje \"$it\"") }

        val collection = service.exportCollection(SampleRecipes.all, ExportFormat.PDF)
        val reader = PdfReader(collection.readBytes())
        assertTrue(reader.numberOfPages >= 3)
        assertTrue("Moji recepti" in PdfTextExtractor(reader).getTextFromPage(1))
    }

    @Test
    fun `popis za kupnju kao tekst`() {
        val txt =
            TextExporter.formatShoppingList(
                apuw.recepti.service.ShoppingList
                    .build(SampleRecipes.all),
            )
        assertTrue(txt.contains(Regex("""\[ ] 1,75 l\s+mlijeko""")), txt)
        assertTrue(txt.contains(Regex("""\[ ] 2 vrećice\s+vanilin šećer""")), txt)
    }
}
