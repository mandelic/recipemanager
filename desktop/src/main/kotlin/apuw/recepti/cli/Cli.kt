package apuw.recepti.cli

import apuw.recepti.AppConfig
import apuw.recepti.export.ExportFormat
import apuw.recepti.export.ExportService
import apuw.recepti.model.PanSize
import apuw.recepti.model.Recipe
import apuw.recepti.service.RecipeFilter
import apuw.recepti.service.RecipeService
import apuw.recepti.service.SampleRecipes
import apuw.recepti.service.Scaling
import apuw.recepti.storage.JsonFileRecipeRepository
import kotlin.system.exitProcess

/**
 * Privremeno sučelje iz naredbenog retka, dok ne napravimo JavaFX ekrane.
 * ./gradlew :desktop:run --args="pomoc"  (bez argumenata se otvara aplikacija)
 */
fun runCli(args: Array<String>) {
    val config = AppConfig.default()
    val service = RecipeService(JsonFileRecipeRepository(config.recipesDir))
    val export = ExportService(config.exportDir)

    fun find(name: String): Recipe =
        service.list(RecipeFilter(text = name)).firstOrNull()
            ?: run {
                System.err.println("Nema recepta koji odgovara: \"$name\"")
                exitProcess(1)
            }

    fun format(s: String?) = if (s?.lowercase() == "txt") ExportFormat.TXT else ExportFormat.PDF

    when (args.firstOrNull()) {
        "lista" -> {
            val recipes = service.list(RecipeFilter(text = args.drop(1).joinToString(" ")))
            if (recipes.isEmpty()) println("Nema recepata. Pokreni s argumentom \"primjeri\" za dva primjera.")
            recipes.forEach { println("${if (it.favorite) "♥" else " "} ${it.title.padEnd(30)} ${it.category.label}") }
        }
        "primjeri" -> {
            SampleRecipes.all.forEach { service.save(it) }
            println("Dodani primjeri u ${config.recipesDir}")
        }
        "izvoz" -> {
            val name = args.getOrNull(1) ?: return usage()
            println("Spremljeno: ${export.export(find(name), format(args.getOrNull(2)))}")
        }
        "pleh" -> {
            // pleh <naziv> <širina> <dužina>  ili  pleh <naziv> <promjer>
            val recipe = find(args.getOrNull(1) ?: return usage())
            val nums = args.drop(2).map { it.replace(',', '.').toDouble() }
            val pan = if (nums.size == 1) PanSize.Round(nums[0]) else PanSize.Rectangle(nums[0], nums[1])
            println(
                "Spremljeno: ${export.export(
                    Scaling.scaleToPan(recipe, pan),
                    ExportFormat.PDF,
                    config.exportDir.resolve("${ExportService.fileName(recipe.title)}-${ExportService.fileName(pan.label)}.pdf"),
                )}",
            )
        }
        "zbirka" -> {
            val opts = args.drop(1).map { it.lowercase() }
            val fmt = format(opts.firstOrNull { it == "pdf" || it == "txt" })
            println("Spremljeno: ${export.exportCollection(service.list(), fmt, combineShort = "zajedno" in opts)}")
        }
        "kupnja" -> println("Spremljeno: ${export.exportShoppingList(args.drop(1).map(::find))}")
        else -> usage()
    }
}

private fun usage() {
    println(
        """
        Recepti – naredbe:
          lista [tekst]                 popis recepata (s pretragom)
          primjeri                      doda dva primjera recepata
          izvoz <naziv> [pdf|txt]       ispis jednog recepta
          pleh <naziv> <š> <d> | <Ø>    PDF preračunat na drugi pleh/kalup
          zbirka [pdf|txt] [zajedno]    svi recepti u jednoj datoteci ("zajedno": kratki recepti dijele stranicu)
          kupnja <naziv> [<naziv>...]   popis za kupnju
        Podaci: ${AppConfig.default().homeDir}
        """.trimIndent(),
    )
}
