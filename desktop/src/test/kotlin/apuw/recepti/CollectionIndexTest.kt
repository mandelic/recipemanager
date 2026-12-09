package apuw.recepti

import apuw.recepti.export.PdfExporter
import apuw.recepti.model.Category
import apuw.recepti.model.Component
import apuw.recepti.model.Ingredient
import apuw.recepti.model.Recipe
import apuw.recepti.service.SampleRecipes
import com.lowagie.text.pdf.PdfReader
import com.lowagie.text.pdf.parser.PdfTextExtractor
import java.io.ByteArrayOutputStream
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CollectionIndexTest {
    private fun pages(
        recipes: List<Recipe>,
        combineShort: Boolean = false,
    ): List<String> {
        val out = ByteArrayOutputStream()
        PdfExporter.exportAll(recipes, out, combineShort = combineShort)
        val reader = PdfReader(out.toByteArray())
        val extractor = PdfTextExtractor(reader)
        return (1..reader.numberOfPages).map { extractor.getTextFromPage(it) }
    }

    /** Parovi (naziv, stranica) iz kazala na prvih [coverPages] stranica. */
    private fun index(
        pages: List<String>,
        titles: Set<String>,
    ): List<Pair<String, Int>> =
        pages
            .flatMap { it.lines() }
            .mapNotNull { Regex("""^(.+?)\s+(\d+)$""").matchEntire(it.trim()) }
            .filter { it.groupValues[1] in titles }
            .map { it.groupValues[1] to it.groupValues[2].toInt() }

    @Test
    fun `kazalo prati redoslijed i pokazuje na pravu stranicu`() {
        // dovoljno recepata da kazalo prijeđe na drugu stranicu, a neki recepti imaju više stranica
        val many =
            (1..45).map { i ->
                Recipe(
                    title = "Kolač ${"%02d".format(i)}",
                    category = Category.entries[i % Category.entries.size],
                    components =
                        listOf(
                            Component(
                                "Tijesto",
                                ingredients = (1..(if (i % 7 == 0) 60 else 3)).map { Ingredient("sastojak $it", 100.0, "g") },
                                steps = listOf("Umijesiti."),
                            ),
                        ),
                )
            } + SampleRecipes.all
        val text = pages(many.shuffled(kotlin.random.Random(1)))
        val titles = many.map { it.title }.toSet()
        val entries = index(text, titles).distinctBy { it.first }
        assertEquals(titles.size, entries.size, "svaki recept je u kazalu")

        // kazalo je po vrsti, kao i stranice
        val categoryOf = many.associate { it.title to it.category }
        val categories = entries.map { categoryOf.getValue(it.first).ordinal }
        assertEquals(categories.sorted(), categories)
        assertEquals(entries.map { it.second }.sorted(), entries.map { it.second }, "stranice rastu redom")
        assertTrue(entries.first().second > 2, "kazalo ima više od jedne stranice: ${entries.first()}")

        for ((title, page) in entries) {
            val firstLine = text[page - 1].lines().first { it.isNotBlank() }.trim()
            assertEquals(title, firstLine, "stranica $page")
        }
    }

    @Test
    fun `kratki recepti dijele stranicu a nijedan se ne prelomi`() {
        val recipes =
            (1..12).map { i ->
                val size = listOf(2, 4, 8, 14)[i % 4]
                Recipe(
                    title = "Keksi ${"%02d".format(i)}",
                    category = Category.SITNI_KOLACI,
                    components =
                        listOf(
                            Component(
                                "Tijesto",
                                ingredients = (1..size).map { Ingredient("sastojak $it", 100.0, "g") },
                                steps = (1..size / 2).map { "Korak $it." } + "Kraj recepta $i.",
                            ),
                        ),
                )
            } + SampleRecipes.cupavci
        val separate = pages(recipes)
        val combined = pages(recipes, combineShort = true)
        assertTrue(combined.size < separate.size, "manje stranica: ${combined.size} < ${separate.size}")

        val titles = recipes.map { it.title }.toSet()
        val entries = index(combined, titles).distinctBy { it.first }
        assertEquals(titles.size, entries.size)
        assertTrue(entries.groupBy { it.second }.values.any { it.size > 1 }, "barem dva recepta na istoj stranici")
        for ((title, page) in entries) {
            val text = combined[page - 1]
            assertTrue(text.lines().any { it.trim() == title }, "$title je na stranici $page")
            val n = title.takeLast(2).toIntOrNull() ?: continue
            assertTrue("Kraj recepta $n." in text, "$title stane cijeli na stranicu $page")
        }
        // u podnožju stranice s više recepata stoje svi nazivi
        val shared = entries.groupBy { it.second }.entries.first { it.value.size > 1 }
        assertTrue(shared.value.joinToString("  ·  ") { it.first } in combined[shared.key - 1])
    }
}
