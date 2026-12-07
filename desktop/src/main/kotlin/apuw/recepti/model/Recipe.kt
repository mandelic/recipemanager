package apuw.recepti.model

import java.time.Instant
import java.util.UUID

data class Ingredient(
    val name: String,
    /** Prazno za "po potrebi" / "po želji". */
    val quantity: Double? = null,
    val unit: String = "",
    /** Npr. "sobne temperature", "mljeveni", "za posipanje". */
    val note: String = "",
) {
    init {
        require(quantity == null || quantity >= 0) { "Količina ne može biti negativna" }
    }
}

data class Baking(
    val temperatureC: Int? = null,
    val minutes: Int? = null,
    val mode: OvenMode? = null,
    /** Npr. "dok ne porumeni", "test čačkalicom". */
    val note: String = "",
    /** Gornja granica kad je vrijeme raspon, npr. 10–12 min. */
    val minutesMax: Int? = null,
) {
    init {
        require(temperatureC == null || temperatureC in 30..300) { "Temperatura pečenja mora biti između 30 i 300 °C" }
        require(minutes == null || minutes >= 0) { "Vrijeme pečenja ne može biti negativno" }
        require(minutesMax == null || (minutes != null && minutesMax > minutes)) { "Vrijeme pečenja: \"do\" mora biti veće od \"od\"" }
    }

    fun isEmpty() = temperatureC == null && minutes == null && mode == null && note.isBlank()
}

/** Sastavni dio kolača: tijesto/kore, krema, fil, glazura, ukras... */
data class Component(
    val name: String,
    val ingredients: List<Ingredient> = emptyList(),
    val steps: List<String> = emptyList(),
    val baking: Baking? = null,
    val note: String = "",
)

data class Recipe(
    val id: UUID = UUID.randomUUID(),
    val title: String,
    val category: Category = Category.OSTALO,
    val description: String = "",
    /** Odakle je recept: baka, knjiga, web adresa... */
    val source: String = "",
    val panSize: PanSize? = null,
    /** Npr. "40 komada", "1 torta". */
    val yield: String = "",
    val prepMinutes: Int? = null,
    /** Gornja granica kad je priprema raspon, npr. 45–60 min. */
    val prepMinutesMax: Int? = null,
    /** Hlađenje/odmaranje, npr. "preko noći u hladnjaku". */
    val resting: String = "",
    val difficulty: Difficulty? = null,
    val components: List<Component> = emptyList(),
    /** Slaganje i završna obrada nakon pripreme svih dijelova. */
    val assemblySteps: List<String> = emptyList(),
    val tips: String = "",
    /** Kako i koliko dugo čuvati. */
    val storage: String = "",
    val tags: Set<String> = emptySet(),
    val favorite: Boolean = false,
    /** Osobna ocjena 1–5. */
    val rating: Int? = null,
    val createdAt: Instant = Instant.now(),
    val updatedAt: Instant = Instant.now(),
) {
    init {
        require(rating == null || rating in 1..5) { "Ocjena mora biti od 1 do 5" }
        require(prepMinutes == null || prepMinutes >= 0) { "Vrijeme pripreme ne može biti negativno" }
        require(prepMinutesMax == null || (prepMinutes != null && prepMinutesMax > prepMinutes)) {
            "Priprema: \"do\" mora biti veće od \"od\""
        }
    }

    /** Ukupno vrijeme pečenja svih dijelova (minute), ako je ijedno upisano. */
    val totalBakeMinutes: Int?
        get() = components.mapNotNull { it.baking?.minutes }.takeIf { it.isNotEmpty() }?.sum()

    /** Gornja granica ukupnog pečenja ako je ijedan dio upisan kao raspon, inače null. */
    val totalBakeMinutesMax: Int?
        get() {
            val bakes = components.mapNotNull { it.baking?.takeIf { b -> b.minutes != null } }
            if (bakes.none { it.minutesMax != null }) return null
            return bakes.sumOf { it.minutesMax ?: it.minutes!! }
        }
}
