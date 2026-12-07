package apuw.recepti.service

/** Čita brojeve kako ih ljudi upisuju: "2,5", "2.5", "½", "1½", "1/2", "1 1/2". */
object NumberInput {
    private val glyphs = mapOf('¼' to 0.25, '½' to 0.5, '¾' to 0.75)
    private val fraction = Regex("""^(?:(\d+)\s+)?(\d+)\s*/\s*(\d+)$""")

    /** null za prazan unos; baca [NumberFormatException] za neispravan. */
    fun parse(input: String): Double? {
        val t = input.trim().replace(',', '.')
        if (t.isEmpty()) return null
        val value =
            glyphs[t.last()]?.let { frac ->
                val whole = t.dropLast(1).trim()
                (if (whole.isEmpty()) 0.0 else whole.toDouble()) + frac
            } ?: fraction.matchEntire(t)?.let { m ->
                val whole = m.groupValues[1].ifEmpty { "0" }.toDouble()
                whole + m.groupValues[2].toDouble() / m.groupValues[3].toDouble()
            } ?: t.toDouble()
        if (!value.isFinite()) throw NumberFormatException(input)
        return value
    }

    fun parseInt(input: String): Int? {
        val t = input.trim()
        return if (t.isEmpty()) null else t.toInt()
    }

    private val range = Regex("""^(\d+)\s*(?:-|–|—|do)\s*(\d+)$""")

    /**
     * Vrijeme u minutama, jedno ili raspon: "25", "10-12", "10 – 12", "10 do 12" (može i "min" na kraju).
     * Vraća (od, do) gdje je "do" null za jedno vrijeme; null za prazan unos.
     * Baca [NumberFormatException] za neispravan unos ili kad "do" nije veće od "od".
     */
    fun parseMinutes(input: String): Pair<Int, Int?>? {
        val t = input.trim().removeSuffix("min").trim()
        if (t.isEmpty()) return null
        t.toIntOrNull()?.let { return it to null }
        val m = range.matchEntire(t) ?: throw NumberFormatException(input)
        val from = m.groupValues[1].toInt()
        val to = m.groupValues[2].toInt()
        if (to < from) throw NumberFormatException(input)
        return from to to.takeIf { it > from }
    }
}
