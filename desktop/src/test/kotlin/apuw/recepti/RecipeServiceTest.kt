package apuw.recepti

import apuw.recepti.model.Category
import apuw.recepti.model.Component
import apuw.recepti.model.Ingredient
import apuw.recepti.model.Recipe
import apuw.recepti.model.RecipeValidationException
import apuw.recepti.service.RecipeFilter
import apuw.recepti.service.RecipeNotFoundException
import apuw.recepti.service.RecipeService
import apuw.recepti.service.SampleRecipes
import apuw.recepti.storage.InMemoryRecipeRepository
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class RecipeServiceTest {
    private val service =
        RecipeService(InMemoryRecipeRepository()).apply {
            SampleRecipes.all.forEach { save(it) }
            save(
                Recipe(
                    title = "Orahnjača",
                    category = Category.DIZANA_TIJESTA,
                    components = listOf(Component("Fil", listOf(Ingredient("mljeveni orasi", 300.0, "g")))),
                ),
            )
            save(Recipe(title = "Ćevapi nisu kolač", tags = setOf("šala")))
            save(Recipe(title = "Bajadera", category = Category.BEZ_PECENJA))
        }

    @Test
    fun `popis je poredan po hrvatskoj abecedi`() {
        assertEquals(listOf("Bajadera", "Čupavci", "Ćevapi nisu kolač", "Kremšnite", "Orahnjača"), service.list().map { it.title })
    }

    @Test
    fun `pretraga radi bez kvačica i po sastojcima`() {
        assertEquals(listOf("Čupavci"), service.list(RecipeFilter(text = "cupav")).map { it.title })
        assertEquals(listOf("Orahnjača"), service.list(RecipeFilter(text = "orasi")).map { it.title })
        assertEquals(listOf("Čupavci"), service.list(RecipeFilter(withIngredients = listOf("kokos", "čokolada"))).map { it.title })
    }

    @Test
    fun `filtriranje po vrsti, oznaci i omiljenima`() {
        assertEquals(listOf("Kremšnite"), service.list(RecipeFilter(category = Category.KREMASTI_KOLACI)).map { it.title })
        assertEquals(listOf("Čupavci", "Kremšnite"), service.list(RecipeFilter(tag = "ZA GOSTE")).map { it.title })
        assertEquals(listOf("Čupavci"), service.list(RecipeFilter(favoritesOnly = true)).map { it.title })
    }

    @Test
    fun `spremanje čisti prazne retke i čuva datum nastanka`() {
        val t1 = Instant.parse("2026-01-01T10:00:00Z")
        val t2 = Instant.parse("2026-02-01T10:00:00Z")
        var now = t1
        val clocked =
            RecipeService(
                InMemoryRecipeRepository(),
                object : Clock() {
                    override fun getZone() = ZoneOffset.UTC

                    override fun withZone(zone: java.time.ZoneId?) = this

                    override fun instant() = now
                },
            )
        val saved =
            clocked.save(
                Recipe(
                    title = "  Medenjaci ",
                    components =
                        listOf(
                            Component(
                                "Tijesto",
                                listOf(Ingredient("med", 200.0, "g"), Ingredient("")),
                                steps = listOf("Zagrijati med.", "  "),
                            ),
                        ),
                    assemblySteps = listOf(""),
                ),
            )
        assertEquals("Medenjaci", saved.title)
        assertEquals(1, saved.components[0].ingredients.size)
        assertEquals(listOf("Zagrijati med."), saved.components[0].steps)
        assertEquals(emptyList(), saved.assemblySteps)

        now = t2
        val updated = clocked.save(saved.copy(description = "Božićni"))
        assertEquals(t1, updated.createdAt)
        assertEquals(t2, updated.updatedAt)
    }

    @Test
    fun `recept bez naziva se ne sprema`() {
        val e = assertFailsWith<RecipeValidationException> { service.save(Recipe(title = " ")) }
        assertTrue("Recept mora imati naziv" in e.problems)
    }

    @Test
    fun `kopija dobiva novi id i naziv`() {
        val copy = service.duplicate(SampleRecipes.cupavci.id)
        assertNotEquals(SampleRecipes.cupavci.id, copy.id)
        assertEquals("Čupavci (kopija)", copy.title)
        assertEquals(SampleRecipes.cupavci.components, copy.components)
    }

    @Test
    fun `nepostojeći recept baca grešku`() {
        assertFailsWith<RecipeNotFoundException> { service.get(UUID.randomUUID()) }
        assertFailsWith<RecipeNotFoundException> { service.delete(UUID.randomUUID()) }
    }

    @Test
    fun `oznake su jedinstvene i poredane`() {
        assertEquals(listOf("klasik", "krema", "šala", "za goste"), service.allTags())
    }
}
