package apuw.recepti.service

import apuw.recepti.model.Ingredient
import apuw.recepti.model.Nouns
import apuw.recepti.model.Recipe
import apuw.recepti.model.Units

data class ShoppingItem(
    val name: String,
    val quantity: Double?,
    val unit: String,
    val usedIn: List<String>,
)

/** Zbraja sastojke više recepata u jedan popis za kupnju (g/dag/kg i ml/dl/l se pretvaraju). */
object ShoppingList {
    private val toBase =
        mapOf(
            "g" to ("g" to 1.0),
            "dag" to ("g" to 10.0),
            "kg" to ("g" to 1000.0),
            "ml" to ("ml" to 1.0),
            "dl" to ("ml" to 100.0),
            "l" to ("ml" to 1000.0),
        )

    fun build(recipes: List<Recipe>): List<ShoppingItem> {
        data class Key(
            val name: String,
            val unit: String,
        )
        val sums = linkedMapOf<Key, Pair<Double?, MutableSet<String>>>()
        for (recipe in recipes) {
            for (ing in recipe.components.flatMap { it.ingredients }) {
                val (normalizedUnit, qty) = normalize(ing)
                // "1 kom jaje" i "4 jaja" su ista stvar
                val unit = if (normalizedUnit == "kom" && Nouns.isCountable(ing.name)) "" else normalizedUnit
                val key = Key(RecipeFilter.fold(Nouns.lemma(ing.name, ing.unit)), unit)
                val (prev, used) = sums[key] ?: (null to mutableSetOf())
                val sum = if (qty == null) prev else (prev ?: 0.0) + qty
                used += recipe.title
                sums[key] = sum to used
            }
        }
        val displayNames =
            recipes
                .flatMap { r ->
                    r.components.flatMap { it.ingredients }
                }.associateBy({ RecipeFilter.fold(Nouns.lemma(it.name, it.unit)) }, { Nouns.lemma(it.name, it.unit) })
        return sums
            .map { (key, value) ->
                val (q, u) = prettify(value.first, key.unit)
                ShoppingItem(Nouns.inflect(displayNames[key.name] ?: key.name, q, u), q, u, value.second.toList())
            }.sortedBy { RecipeFilter.fold(it.name) }
    }

    private fun normalize(ing: Ingredient): Pair<String, Double?> {
        val unit = Units.canonical(ing.unit)
        val conv = toBase[unit] ?: return unit to ing.quantity
        return conv.first to ing.quantity?.let { it * conv.second }
    }

    private fun prettify(
        q: Double?,
        unit: String,
    ): Pair<Double?, String> =
        when {
            q == null -> null to unit
            unit == "g" && q >= 1000 -> q / 1000 to "kg"
            unit == "ml" && q >= 1000 -> q / 1000 to "l"
            else -> q to unit
        }
}
