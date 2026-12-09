package apuw.recepti.model

/**
 * Sastojci koji se broje i sklanjaju po količini: 1 jaje, 3 jaja, 8 jaja; 1 limun, 2 limuna.
 * Prepoznaje se samo kad je cijeli naziv sastojka jedan od oblika (npr. "jaje" ili "jaja", ali ne "korica limuna"),
 * i samo kad je jedinica prazna ili "kom" – "300 g jabuka" ostaje kako je upisano.
 */
object Nouns {
    private class Forms(
        val one: String,
        val few: String,
        val many: String,
    )

    private val all =
        listOf(
            Forms("jaje", "jaja", "jaja"),
            Forms("žumanjak", "žumanjka", "žumanjaka"),
            Forms("bjelanjak", "bjelanjka", "bjelanjaka"),
            Forms("limun", "limuna", "limuna"),
            Forms("naranča", "naranče", "naranči"),
            Forms("mandarina", "mandarine", "mandarina"),
            Forms("jabuka", "jabuke", "jabuka"),
            Forms("kruška", "kruške", "krušaka"),
            Forms("banana", "banane", "banana"),
            Forms("breskva", "breskve", "breskava"),
            Forms("marelica", "marelice", "marelica"),
            Forms("šljiva", "šljive", "šljiva"),
            Forms("dunja", "dunje", "dunja"),
            Forms("piškota", "piškote", "piškota"),
            Forms("oblatna", "oblatne", "oblatni"),
            Forms("klinčić", "klinčića", "klinčića"),
            Forms("mahuna vanilije", "mahune vanilije", "mahuna vanilije"),
            Forms("štapić cimeta", "štapića cimeta", "štapića cimeta"),
            Forms("list želatine", "lista želatine", "listova želatine"),
        )

    private val byForm: Map<String, Forms> =
        buildMap {
            all.forEach { f -> listOf(f.one, f.few, f.many).forEach { putIfAbsent(it, f) } }
            // česti oblici koje ljudi upišu umjesto osnovnog
            put("žumanjci", all.first { it.one == "žumanjak" })
            put("bjelanjci", all.first { it.one == "bjelanjak" })
            put("limuni", all.first { it.one == "limun" })
            put("klinčići", all.first { it.one == "klinčić" })
            put("listovi želatine", all.first { it.one == "list želatine" })
        }

    private fun applies(unit: String) = unit.isBlank() || unit.trim().equals("kom", ignoreCase = true)

    private fun forms(name: String) = byForm[name.trim().lowercase()]

    /** Naziv u obliku koji odgovara količini; nepoznate sastojke vraća kako su upisani. */
    fun inflect(
        name: String,
        quantity: Double?,
        unit: String = "",
    ): String {
        if (quantity == null || !applies(unit)) return name
        val f = forms(name) ?: return name
        val word =
            when (CroatianNumber.of(quantity)) {
                CroatianNumber.ONE -> f.one
                CroatianNumber.FEW -> f.few
                CroatianNumber.MANY -> f.many
            }
        return if (name.trim().firstOrNull()?.isUpperCase() == true) word.replaceFirstChar { it.uppercase() } else word
    }

    /** Je li ovo sastojak koji se broji (jaje, limun…). */
    fun isCountable(name: String) = forms(name) != null

    /** Osnovni oblik ("jaja" -> "jaje") da se na popisu za kupnju zbroje; ostalo bez promjene. */
    fun lemma(
        name: String,
        unit: String = "",
    ): String = if (applies(unit)) forms(name)?.one ?: name else name
}

/** Hrvatsko slaganje broja i imenice: 1 (21, 31…), 2–4 (22–24…), ostalo; razlomci kao 2–4 (½ limuna). */
enum class CroatianNumber {
    ONE,
    FEW,
    MANY,
    ;

    companion object {
        fun of(quantity: Double): CroatianNumber {
            if (quantity % 1.0 != 0.0) return FEW
            val n = quantity.toLong()
            return when {
                n % 10 == 1L && n % 100 != 11L -> ONE
                n % 10 in 2..4 && n % 100 !in 12..14 -> FEW
                else -> MANY
            }
        }
    }
}
