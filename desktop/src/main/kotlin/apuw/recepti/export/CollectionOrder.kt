package apuw.recepti.export

import apuw.recepti.model.Recipe
import java.text.Collator
import java.util.Locale

/** Redoslijed recepata u zbirci: po vrsti (kao u kazalu), unutar vrste abecedno po hrvatskoj abecedi. */
object CollectionOrder {
    private val collator = Collator.getInstance(Locale.of("hr", "HR"))

    fun sort(recipes: List<Recipe>): List<Recipe> =
        recipes.sortedWith(compareBy<Recipe> { it.category.ordinal }.thenComparator { a, b -> collator.compare(a.title, b.title) })
}
