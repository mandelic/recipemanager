package apuw.recepti.service

import apuw.recepti.export.QuantityFormat
import apuw.recepti.model.PanSize
import apuw.recepti.model.Recipe
import kotlin.math.round

object Scaling {
    /** Faktor za prelazak s jednog pleha/kalupa na drugi (po površini). */
    fun factor(
        from: PanSize,
        to: PanSize,
    ): Double = to.areaCm2 / from.areaCm2

    /**
     * Kopija recepta s pomnoženim količinama. Vremena pečenja se ne mijenjaju.
     * Rezultat se ne sprema – služi za ispis ili pregled.
     */
    fun scale(
        recipe: Recipe,
        factor: Double,
        newPan: PanSize? = null,
    ): Recipe {
        require(factor > 0) { "Faktor mora biti veći od 0" }
        return recipe.copy(
            panSize = newPan ?: recipe.panSize,
            yield = if (factor == 1.0 || recipe.yield.isBlank()) recipe.yield else "${recipe.yield} × ${QuantityFormat.number(factor)}",
            components =
                recipe.components.map { c ->
                    c.copy(ingredients = c.ingredients.map { it.copy(quantity = it.quantity?.let { q -> roundNicely(q * factor) }) })
                },
        )
    }

    fun scaleToPan(
        recipe: Recipe,
        newPan: PanSize,
    ): Recipe {
        val from = requireNotNull(recipe.panSize) { "Recept nema upisanu veličinu pleha" }
        return scale(recipe, factor(from, newPan), newPan)
    }

    /** Velike količine na cijele brojeve, male na četvrtine (½ žlice, ¼ žličice). */
    internal fun roundNicely(q: Double): Double =
        when {
            q >= 20 -> round(q)
            q >= 2 -> round(q * 2) / 2
            else -> round(q * 4) / 4
        }.let { if (it == 0.0 && q > 0) q else it }
}
