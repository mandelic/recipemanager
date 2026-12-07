package apuw.recepti.storage

import apuw.recepti.model.Recipe
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class InMemoryRecipeRepository : RecipeRepository {
    private val store = ConcurrentHashMap<UUID, Recipe>()

    override fun findAll() = store.values.toList()

    override fun findById(id: UUID) = store[id]

    override fun save(recipe: Recipe): Recipe {
        store[recipe.id] = recipe
        return recipe
    }

    override fun delete(id: UUID) = store.remove(id) != null
}
