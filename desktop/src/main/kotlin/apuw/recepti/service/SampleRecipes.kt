package apuw.recepti.service

import apuw.recepti.model.Baking
import apuw.recepti.model.Category
import apuw.recepti.model.Component
import apuw.recepti.model.Difficulty
import apuw.recepti.model.Ingredient
import apuw.recepti.model.OvenMode
import apuw.recepti.model.PanSize
import apuw.recepti.model.Recipe

/** Primjeri za prvo pokretanje – pokazuju kako se upisuju dijelovi, pečenje i slaganje. */
object SampleRecipes {
    val cupavci =
        Recipe(
            title = "Čupavci",
            category = Category.KOLACI_IZ_PLEHA,
            description = "Klasični sočni biskvit umočen u čokoladni preljev i uvaljan u kokos. Kolač s kojim se ne može pogriješiti.",
            source = "bakina bilježnica",
            panSize = PanSize.Rectangle(30.0, 40.0),
            yield = "oko 48 kocki",
            prepMinutes = 60,
            resting = "2 h da se preljev stegne",
            difficulty = Difficulty.LAGANO,
            tags = setOf("klasik", "za goste"),
            favorite = true,
            rating = 5,
            components =
                listOf(
                    Component(
                        name = "Biskvit",
                        ingredients =
                            listOf(
                                Ingredient("jaja", 4.0, "kom", "sobne temperature"),
                                Ingredient("šećer", 250.0, "g"),
                                Ingredient("mlijeko", 2.5, "dl"),
                                Ingredient("ulje", 1.5, "dl"),
                                Ingredient("glatko brašno", 400.0, "g"),
                                Ingredient("prašak za pecivo", 1.0, "vrećica"),
                            ),
                        steps =
                            listOf(
                                "Jaja i šećer pjenasto izmiksati, oko 5 minuta.",
                                "Dodati mlijeko i ulje pa kratko izmiješati.",
                                "Postupno umiješati brašno pomiješano s praškom za pecivo.",
                                "Smjesu izliti u pleh obložen papirom za pečenje.",
                            ),
                        baking = Baking(180, 25, OvenMode.GORNJI_DONJI, "test čačkalicom"),
                        note = "Biskvit ostaviti da se potpuno ohladi, najbolje dan ranije.",
                    ),
                    Component(
                        name = "Čokoladni preljev",
                        ingredients =
                            listOf(
                                Ingredient("mlijeko", 5.0, "dl"),
                                Ingredient("šećer", 200.0, "g"),
                                Ingredient("čokolada za kuhanje", 200.0, "g"),
                                Ingredient("maslac", 125.0, "g"),
                            ),
                        steps =
                            listOf(
                                "Sve sastojke staviti u lonac i na laganoj vatri miješati dok se čokolada i maslac ne otope.",
                                "Preljev skloniti s vatre i ostaviti da bude topao, ne vruć.",
                            ),
                    ),
                    Component(
                        name = "Za valjanje",
                        ingredients = listOf(Ingredient("kokosovo brašno", 300.0, "g")),
                    ),
                ),
            assemblySteps =
                listOf(
                    "Ohlađeni biskvit izrezati na kocke 5 × 5 cm.",
                    "Svaku kocku umočiti u topao preljev, ocijediti i uvaljati u kokos.",
                    "Slagati na rešetku ili pladanj i ostaviti da se preljev stegne.",
                ),
            tips = "Ako se preljev previše zgusne, kratko ga zagrijati. Kocke je lakše umakati vilicom.",
            storage = "Na hladnom mjestu, u zatvorenoj posudi, do 5 dana.",
        )

    val kremsnite =
        Recipe(
            title = "Kremšnite",
            category = Category.KREMASTI_KOLACI,
            description = "Lisnato tijesto, visoka vanilija krema i šlag – samoborski stil u domaćoj izvedbi.",
            panSize = PanSize.Rectangle(25.0, 35.0),
            yield = "15 komada",
            prepMinutes = 75,
            resting = "preko noći u hladnjaku",
            difficulty = Difficulty.SREDNJE,
            tags = setOf("krema", "za goste"),
            components =
                listOf(
                    Component(
                        name = "Kore",
                        ingredients = listOf(Ingredient("lisnato tijesto", 2.0, "kom", "gotovo, oko 500 g")),
                        steps =
                            listOf(
                                "Svako tijesto razvaljati na veličinu pleha i izbockati vilicom.",
                                "Peći jednu po jednu koru, pritisnuti drugim plehom da ne nabubri previše.",
                            ),
                        baking = Baking(200, 15, OvenMode.GORNJI_DONJI, "dok ne porumeni"),
                    ),
                    Component(
                        name = "Krema",
                        ingredients =
                            listOf(
                                Ingredient("mlijeko", 1.0, "l"),
                                Ingredient("jaja", 8.0, "kom", "odvojeni žumanjci i bjelanjci"),
                                Ingredient("šećer", 250.0, "g"),
                                Ingredient("gustin", 80.0, "g"),
                                Ingredient("vanilin šećer", 2.0, "vrećice"),
                                Ingredient("želatina", 1.0, "vrećica", "po želji, za čvršću kremu"),
                            ),
                        steps =
                            listOf(
                                "Žumanjke, pola šećera, gustin i vanilin šećer razmutiti s malo hladnog mlijeka.",
                                "Ostatak mlijeka zakuhati, umiješati smjesu i kuhati uz stalno miješanje dok se ne zgusne.",
                                "Bjelanjke s ostatkom šećera istući u čvrsti snijeg.",
                                "Snijeg umiješati u vruću kremu.",
                            ),
                    ),
                    Component(
                        name = "Šlag",
                        ingredients =
                            listOf(
                                Ingredient("slatko vrhnje za šlag", 4.0, "dl"),
                                Ingredient("šećer u prahu", 2.0, "žlice"),
                            ),
                        steps = listOf("Hladno vrhnje istući sa šećerom u prahu u čvrsti šlag."),
                    ),
                ),
            assemblySteps =
                listOf(
                    "Jednu koru staviti u pleh i odmah preliti vrućom kremom.",
                    "Kad se krema ohladi, premazati šlagom.",
                    "Drugu koru prethodno izrezati na kocke i složiti na vrh.",
                    "Ohladiti preko noći, rezati oštrim nožem po izrezanim kockama i posuti šećerom u prahu.",
                ),
            storage = "U hladnjaku do 3 dana.",
        )

    val all = listOf(cupavci, kremsnite)
}
