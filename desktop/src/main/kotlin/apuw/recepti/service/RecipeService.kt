package apuw.recepti.service

import apuw.recepti.model.Recipe
import apuw.recepti.model.RecipeValidator
import apuw.recepti.storage.RecipeRepository
import java.text.Collator
import java.time.Clock
import java.util.Locale
import java.util.UUID

class RecipeNotFoundException(
    id: UUID,
) : NoSuchElementException("Recept $id ne postoji")

class RecipeService(
    private val repository: RecipeRepository,
    private val clock: Clock = Clock.systemDefaultZone(),
) {
    private val collator: Collator = Collator.getInstance(Locale.of("hr", "HR"))

    /** Recepti poredani po hrvatskoj abecedi (č, ć, dž, đ, š, ž na pravom mjestu). */
    fun list(filter: RecipeFilter = RecipeFilter()): List<Recipe> =
        repository
            .findAll()
            .filter(filter::matches)
            .sortedWith(compareBy(collator) { it.title })

    fun get(id: UUID): Recipe = repository.findById(id) ?: throw RecipeNotFoundException(id)

    /** Sprema novi ili postojeći recept; čisti prazne retke i ažurira vremena. */
    fun save(recipe: Recipe): Recipe {
        val cleaned = clean(recipe)
        RecipeValidator.requireValid(cleaned)
        val now = clock.instant()
        val existing = repository.findById(recipe.id)
        return repository.save(
            cleaned.copy(
                createdAt = existing?.createdAt ?: now,
                updatedAt = now,
            ),
        )
    }

    fun delete(id: UUID) {
        if (!repository.delete(id)) throw RecipeNotFoundException(id)
    }

    fun duplicate(id: UUID): Recipe {
        val original = get(id)
        return save(original.copy(id = UUID.randomUUID(), title = "${original.title} (kopija)", favorite = false))
    }

    fun setFavorite(
        id: UUID,
        favorite: Boolean,
    ): Recipe = save(get(id).copy(favorite = favorite))

    fun allTags(): List<String> =
        repository
            .findAll()
            .flatMap { it.tags }
            .distinctBy { it.lowercase() }
            .sortedWith(collator)

    private fun clean(recipe: Recipe): Recipe =
        recipe.copy(
            title = recipe.title.trim(),
            tags =
                recipe.tags
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .toSet(),
            assemblySteps = recipe.assemblySteps.map { it.trim() }.filter { it.isNotEmpty() },
            components =
                recipe.components.map { c ->
                    c.copy(
                        name = c.name.trim(),
                        ingredients =
                            c.ingredients
                                .map { it.copy(name = it.name.trim(), unit = it.unit.trim(), note = it.note.trim()) }
                                .filterNot { it.name.isEmpty() && it.quantity == null && it.unit.isEmpty() },
                        steps = c.steps.map { it.trim() }.filter { it.isNotEmpty() },
                        baking = c.baking?.takeUnless { it.isEmpty() },
                    )
                },
        )
}
