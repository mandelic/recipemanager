package apuw.recepti.export

import apuw.recepti.model.Recipe
import apuw.recepti.service.RecipeFilter
import apuw.recepti.service.ShoppingList
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.outputStream
import kotlin.io.path.writeText

enum class ExportFormat(
    val extension: String,
) {
    TXT("txt"),
    PDF("pdf"),
}

/** Zapisuje recepte u datoteke; nazivi datoteka bez kvačica i razmaka (npr. "cupavci.pdf"). */
class ExportService(
    private val defaultDir: Path,
) {
    fun export(
        recipe: Recipe,
        format: ExportFormat,
        target: Path = defaultDir.resolve("${fileName(recipe.title)}.${format.extension}"),
    ): Path {
        Files.createDirectories(target.toAbsolutePath().parent)
        when (format) {
            ExportFormat.TXT -> target.writeText(TextExporter.format(recipe))
            ExportFormat.PDF -> target.outputStream().use { PdfExporter.export(recipe, it) }
        }
        return target
    }

    /** Sve odabrane recepte u jedan PDF ili TXT (npr. cijela zbirka za ispis). */
    fun exportCollection(
        recipes: List<Recipe>,
        format: ExportFormat,
        target: Path = defaultDir.resolve("moji-recepti.${format.extension}"),
        title: String = "Moji recepti",
        combineShort: Boolean = false,
    ): Path {
        Files.createDirectories(target.toAbsolutePath().parent)
        when (format) {
            ExportFormat.TXT -> target.writeText(CollectionOrder.sort(recipes).joinToString("\n\n\n") { TextExporter.format(it) })
            ExportFormat.PDF ->
                target.outputStream().use {
                    PdfExporter.exportAll(
                        recipes,
                        it,
                        coverTitle = title,
                        combineShort = combineShort,
                    )
                }
        }
        return target
    }

    fun exportShoppingList(
        recipes: List<Recipe>,
        target: Path = defaultDir.resolve("popis-za-kupnju.txt"),
    ): Path {
        Files.createDirectories(target.toAbsolutePath().parent)
        target.writeText(TextExporter.formatShoppingList(ShoppingList.build(recipes)))
        return target
    }

    companion object {
        fun fileName(title: String): String =
            RecipeFilter
                .fold(title)
                .replace(Regex("[^a-z0-9]+"), "-")
                .trim('-')
                .ifEmpty { "recept" }
    }
}
