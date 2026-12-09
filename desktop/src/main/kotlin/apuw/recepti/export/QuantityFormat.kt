package apuw.recepti.export

import apuw.recepti.model.Baking
import apuw.recepti.model.Ingredient
import apuw.recepti.model.Nouns
import apuw.recepti.model.PanSize
import apuw.recepti.model.Recipe
import apuw.recepti.model.Units
import kotlin.math.abs
import kotlin.math.floor

/** Hrvatski zapis brojeva i količina: decimalni zarez, ½ ¼ ¾ za žlice i komade. */
object QuantityFormat {
    private val metric = setOf("g", "dag", "kg", "ml", "dl", "l")
    private val fractions = mapOf(0.25 to "¼", 0.5 to "½", 0.75 to "¾")

    fun number(d: Double): String {
        val rounded = Math.round(d * 100) / 100.0
        return if (rounded % 1.0 == 0.0) {
            rounded.toLong().toString()
        } else {
            rounded.toString().replace('.', ',')
        }
    }

    fun quantity(
        q: Double,
        unit: String,
    ): String {
        if (unit.lowercase() !in metric) {
            val whole = floor(q)
            val frac = fractions.entries.firstOrNull { abs(q - whole - it.key) < 0.001 }?.value
            if (frac != null) return if (whole == 0.0) frac else "${whole.toLong()}$frac"
        }
        return number(q)
    }

    /** "250 g", "½ žličice", "2 vrećice"... prazno ako nema ni količine ni jedinice. */
    fun amount(ing: Ingredient): String = amount(ing.quantity, ing.unit)

    fun amount(
        q: Double?,
        unit: String,
    ): String = listOfNotNull(q?.let { quantity(it, unit) }, unit.ifBlank { null }?.let { Units.inflect(it, q) }).joinToString(" ")

    /** Naziv sastojka složen s količinom: 1 jaje, 3 jaja, 8 jaja. */
    fun ingredientName(ing: Ingredient): String = Nouns.inflect(ing.name, ing.quantity, ing.unit)

    fun ingredientText(ing: Ingredient): String = ingredientName(ing).let { if (ing.note.isBlank()) it else "$it, ${ing.note}" }

    fun minutes(min: Int): String {
        val h = min / 60
        val m = min % 60
        return when {
            h == 0 -> "$m min"
            m == 0 -> "$h h"
            else -> "$h h $m min"
        }
    }

    /** "10–12 min", "50 min – 1 h 10 min"; bez [max] isto kao [minutes]. */
    fun minutes(
        min: Int,
        max: Int?,
    ): String =
        when {
            max == null -> minutes(min)
            min < 60 && max < 60 -> "$min–$max min"
            min % 60 == 0 && max % 60 == 0 -> "${min / 60}–${max / 60} h"
            else -> "${minutes(min)} – ${minutes(max)}"
        }

    fun baking(b: Baking): String =
        listOfNotNull(
            b.temperatureC?.let { "$it °C" },
            b.minutes?.let { minutes(it, b.minutesMax) },
            b.mode?.label,
            b.note.ifBlank { null },
        ).joinToString(", ")

    /** Kratki podaci o receptu kao parovi (oznaka, vrijednost), samo popunjeni. */
    fun facts(r: Recipe): List<Pair<String, String>> =
        buildList {
            add("Vrsta" to r.category.label)
            r.difficulty?.let { add("Težina" to it.label) }
            r.panSize?.let { add(if (it is PanSize.Round) "Kalup" to it.dimensions else "Pleh" to it.dimensions) }
            if (r.yield.isNotBlank()) add("Količina" to r.yield)
            r.prepMinutes?.let { add("Priprema" to minutes(it, r.prepMinutesMax)) }
            r.totalBakeMinutes?.let { add("Pečenje" to minutes(it, r.totalBakeMinutesMax)) }
            if (r.resting.isNotBlank()) add("Hlađenje" to r.resting)
            if (r.source.isNotBlank()) add("Izvor" to r.source)
            if (r.tags.isNotEmpty()) add("Oznake" to r.tags.joinToString(", "))
        }
}
