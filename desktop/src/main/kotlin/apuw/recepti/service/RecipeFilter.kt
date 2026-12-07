package apuw.recepti.service

import apuw.recepti.model.Category
import apuw.recepti.model.Recipe
import java.text.Normalizer

data class RecipeFilter(
    /** Traži u nazivu, opisu, oznakama i sastojcima; ne pazi na velika slova ni kvačice. */
    val text: String = "",
    val category: Category? = null,
    val tag: String? = null,
    val favoritesOnly: Boolean = false,
    /** Svi navedeni sastojci moraju biti u receptu, npr. ["orasi", "čokolada"]. */
    val withIngredients: List<String> = emptyList(),
) {
    fun matches(recipe: Recipe): Boolean {
        if (category != null && recipe.category != category) return false
        if (favoritesOnly && !recipe.favorite) return false
        if (tag != null && recipe.tags.none { it.equals(tag, ignoreCase = true) }) return false

        val ingredientNames = recipe.components.flatMap { c -> c.ingredients.map { fold(it.name) } }
        if (withIngredients.any { wanted -> ingredientNames.none { it.contains(fold(wanted)) } }) return false

        if (text.isNotBlank()) {
            val haystack =
                buildList {
                    add(recipe.title)
                    add(recipe.description)
                    add(recipe.source)
                    addAll(recipe.tags)
                    addAll(ingredientNames)
                }.joinToString(" ") { fold(it) }
            if (fold(text).split(Regex("\\s+")).any { it !in haystack }) return false
        }
        return true
    }

    companion object {
        /** "Čupavci" -> "cupavci", "Đ" -> "d", tako da pretraga radi i bez kvačica. */
        fun fold(s: String): String =
            Normalizer
                .normalize(s.lowercase().replace("đ", "d"), Normalizer.Form.NFD)
                .replace(Regex("\\p{M}"), "")
                .trim()
    }
}
