package apuw.recepti.storage

import apuw.recepti.model.Recipe
import com.fasterxml.jackson.module.kotlin.readValue
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption
import java.util.UUID
import java.util.logging.Logger
import kotlin.io.path.deleteIfExists
import kotlin.io.path.exists
import kotlin.io.path.extension
import kotlin.io.path.listDirectoryEntries

/**
 * Svaki recept je jedna čitljiva JSON datoteka u mapi [dir] (npr. ~/Recepti/recepti/<id>.json).
 * Mapu je lako kopirati kao sigurnosnu kopiju ili sinkronizirati preko Drivea/iClouda.
 */
class JsonFileRecipeRepository(
    private val dir: Path,
) : RecipeRepository {
    private val log = Logger.getLogger(javaClass.name)

    init {
        Files.createDirectories(dir)
    }

    override fun findAll(): List<Recipe> =
        dir
            .listDirectoryEntries("*.json")
            .mapNotNull { file ->
                runCatching { read(file) }
                    .onFailure { log.warning("Ne mogu pročitati $file: ${it.message}") }
                    .getOrNull()
            }

    override fun findById(id: UUID): Recipe? = fileFor(id).takeIf { it.exists() }?.let(::read)

    override fun save(recipe: Recipe): Recipe {
        val target = fileFor(recipe.id)
        val tmp = Files.createTempFile(dir, ".${recipe.id}", ".tmp")
        try {
            Json.mapper.writeValue(tmp.toFile(), StoredRecipe(SCHEMA_VERSION, recipe))
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        } finally {
            tmp.deleteIfExists()
        }
        return recipe
    }

    override fun delete(id: UUID): Boolean = fileFor(id).deleteIfExists()

    private fun fileFor(id: UUID): Path = dir.resolve("$id.json")

    private fun read(file: Path): Recipe {
        require(file.extension == "json")
        return Json.mapper.readValue<StoredRecipe>(file.toFile()).recipe
    }

    /** Omotnica s verzijom formata, da se kasnije stari zapisi mogu migrirati. */
    data class StoredRecipe(
        val schemaVersion: Int,
        val recipe: Recipe,
    )

    companion object {
        const val SCHEMA_VERSION = 1
    }
}
