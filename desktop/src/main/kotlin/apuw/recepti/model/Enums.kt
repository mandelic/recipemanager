package apuw.recepti.model

/** Vrsta kolača – služi za grupiranje i filtriranje recepata. */
enum class Category(
    val label: String,
) {
    SITNI_KOLACI("Sitni kolači i keksi"),
    KOLACI_IZ_PLEHA("Kolači iz pleha"),
    TORTE("Torte"),
    KREMASTI_KOLACI("Kremasti kolači"),
    DIZANA_TIJESTA("Dizana tijesta"),
    PITE_I_SAVIJACE("Pite i savijače"),
    BEZ_PECENJA("Bez pečenja"),
    BOZICNI_KOLACI("Božićni kolači"),
    OSTALO("Ostalo"),
    ;

    override fun toString() = label
}

enum class Difficulty(
    val label: String,
) {
    LAGANO("Lagano"),
    SREDNJE("Srednje"),
    ZAHTJEVNO("Zahtjevno"),
    ;

    override fun toString() = label
}

/** Način pečenja u pećnici. */
enum class OvenMode(
    val label: String,
) {
    GORNJI_DONJI("gornji i donji grijač"),
    VENTILATOR("ventilator"),
    DONJI("donji grijač"),
    GORNJI("gornji grijač"),
    ;

    override fun toString() = label
}

/** Najčešće jedinice – UI ih nudi kao prijedloge, ali jedinica je slobodan tekst. */
object CommonUnits {
    val ALL =
        listOf(
            "g",
            "dag",
            "kg",
            "ml",
            "dl",
            "l",
            "kom",
            "žlica",
            "žličica",
            "šalica",
            "vrećica",
            "prstohvat",
            "po potrebi",
        )
}
