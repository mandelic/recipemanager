package apuw.recepti.model

class RecipeValidationException(
    val problems: List<String>,
) : IllegalArgumentException(problems.joinToString("; "))

object RecipeValidator {
    /** Vraća popis problema na hrvatskom; prazan popis znači da je recept ispravan. */
    fun validate(recipe: Recipe): List<String> =
        buildList {
            if (recipe.title.isBlank()) add("Recept mora imati naziv")
            recipe.components.forEachIndexed { i, c ->
                val label = c.name.ifBlank { "Dio ${i + 1}" }
                if (c.name.isBlank()) add("$label: sastavni dio mora imati naziv")
                c.ingredients.forEachIndexed { j, ing ->
                    if (ing.name.isBlank()) add("$label: sastojak ${j + 1} nema naziv")
                }
            }
        }

    fun requireValid(recipe: Recipe) {
        val problems = validate(recipe)
        if (problems.isNotEmpty()) throw RecipeValidationException(problems)
    }
}
