package apuw.recepti

import apuw.recepti.service.SampleRecipes
import apuw.recepti.storage.JsonFileRecipeRepository
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.readText
import kotlin.io.path.writeText
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class StorageTest {
    @TempDir
    lateinit var dir: Path

    @Test
    fun `recept se sprema i čita bez gubitka podataka`() {
        val repo = JsonFileRecipeRepository(dir)
        repo.save(SampleRecipes.cupavci)

        val loaded = JsonFileRecipeRepository(dir).findById(SampleRecipes.cupavci.id)
        assertEquals(SampleRecipes.cupavci, loaded)
        assertTrue(dir.resolve("${SampleRecipes.cupavci.id}.json").readText().contains("\"schemaVersion\" : 1"))
    }

    @Test
    fun `brisanje uklanja datoteku`() {
        val repo = JsonFileRecipeRepository(dir)
        repo.save(SampleRecipes.kremsnite)
        assertTrue(repo.delete(SampleRecipes.kremsnite.id))
        assertNull(repo.findById(SampleRecipes.kremsnite.id))
        assertEquals(emptyList(), dir.listDirectoryEntries())
    }

    @Test
    fun `oštećena datoteka ne ruši učitavanje ostalih`() {
        val repo = JsonFileRecipeRepository(dir)
        repo.save(SampleRecipes.cupavci)
        dir.resolve("pokvareno.json").writeText("{ ovo nije json")
        assertEquals(listOf("Čupavci"), repo.findAll().map { it.title })
    }

    @Test
    fun `nepoznata polja u datoteci se ignoriraju`() {
        val repo = JsonFileRecipeRepository(dir)
        repo.save(SampleRecipes.cupavci)
        val file = dir.resolve("${SampleRecipes.cupavci.id}.json")
        Files.writeString(file, file.readText().replaceFirst("\"title\"", "\"buducePolje\" : 1, \"title\""))
        assertEquals("Čupavci", repo.findById(SampleRecipes.cupavci.id)?.title)
    }
}
