package apuw.recepti.model

/** Jedinice koje se sklanjaju po broju: 1 žlica, 2 žlice, 5 žlica, ½ žlice. */
object Units {
    private val feminine = listOf("žlica", "žličica", "šalica", "vrećica", "čaša")
    private val forms: Map<String, String> = feminine.flatMap { listOf(it to it, (it.dropLast(1) + "e") to it) }.toMap()

    /** Osnovni oblik jedinice ("žlice" -> "žlica"), malim slovima. */
    fun canonical(unit: String): String {
        val u = unit.trim().lowercase()
        return forms[u] ?: u
    }

    fun inflect(
        unit: String,
        quantity: Double?,
    ): String {
        val base = forms[unit.trim().lowercase()] ?: return unit
        val plural = base.dropLast(1) + "e"
        if (quantity == null) return unit
        if (quantity % 1.0 != 0.0) return plural
        val n = quantity.toLong()
        return when {
            n % 10 == 1L && n % 100 != 11L -> base
            n % 10 in 2..4 && n % 100 !in 12..14 -> plural
            else -> base
        }
    }
}
