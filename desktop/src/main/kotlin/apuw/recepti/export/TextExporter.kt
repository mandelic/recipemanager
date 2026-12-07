package apuw.recepti.export

import apuw.recepti.model.Recipe
import apuw.recepti.service.ShoppingItem

/** Običan tekst (UTF-8) – čitljiv u bilo kojem uređivaču i lijep za ispis fiksnim fontom. */
object TextExporter {
    private const val WIDTH = 64

    fun format(recipe: Recipe): String =
        buildString {
            val heavy = "═".repeat(WIDTH)
            appendLine(heavy)
            appendLine(center(recipe.title.uppercase()))
            if (recipe.favorite || recipe.rating != null) {
                appendLine(
                    center(
                        listOfNotNull(
                            if (recipe.favorite) "♥ omiljeni" else null,
                            recipe.rating?.let {
                                "★".repeat(it) +
                                    "☆".repeat(5 - it)
                            },
                        ).joinToString("   "),
                    ),
                )
            }
            appendLine(heavy)

            val facts = QuantityFormat.facts(recipe)
            val labelWidth = facts.maxOfOrNull { it.first.length } ?: 0
            facts.forEach { (label, value) -> appendLine("${(label + ":").padEnd(labelWidth + 2)}$value") }

            if (recipe.description.isNotBlank()) {
                appendLine()
                appendLine(wrap(recipe.description, WIDTH))
            }

            recipe.components.forEach { c ->
                section(c.name)
                if (c.ingredients.isNotEmpty()) {
                    val amountWidth = c.ingredients.maxOf { QuantityFormat.amount(it).length }
                    appendLine("Sastojci:")
                    c.ingredients.forEach { ing ->
                        appendLine("  • ${QuantityFormat.amount(ing).padEnd(amountWidth)}  ${QuantityFormat.ingredientText(ing)}".trimEnd())
                    }
                }
                if (c.steps.isNotEmpty()) {
                    if (c.ingredients.isNotEmpty()) appendLine()
                    appendLine("Postupak:")
                    steps(c.steps)
                }
                c.baking?.let {
                    appendLine()
                    appendLine("Pečenje: ${QuantityFormat.baking(it)}")
                }
                if (c.note.isNotBlank()) {
                    appendLine()
                    appendLine(wrap("Napomena: ${c.note}", WIDTH))
                }
            }

            if (recipe.assemblySteps.isNotEmpty()) {
                section("Slaganje i završna obrada")
                steps(recipe.assemblySteps)
            }
            if (recipe.tips.isNotBlank()) {
                section("Savjeti")
                appendLine(wrap(recipe.tips, WIDTH))
            }
            if (recipe.storage.isNotBlank()) {
                section("Čuvanje")
                appendLine(wrap(recipe.storage, WIDTH))
            }
        }

    fun formatShoppingList(items: List<ShoppingItem>): String =
        buildString {
            appendLine("POPIS ZA KUPNJU")
            appendLine("─".repeat(WIDTH))
            val recipes = items.flatMap { it.usedIn }.distinct()
            if (recipes.isNotEmpty()) {
                appendLine(wrap("Za: ${recipes.joinToString(", ")}", WIDTH))
                appendLine()
            }
            val amounts = items.map { QuantityFormat.amount(it.quantity, it.unit) }
            val w = amounts.maxOfOrNull { it.length } ?: 0
            items.zip(amounts).forEach { (item, amount) -> appendLine("[ ] ${amount.padEnd(w)}  ${item.name}".trimEnd()) }
        }

    private fun StringBuilder.section(title: String) {
        appendLine()
        appendLine(title.uppercase())
        appendLine("─".repeat(WIDTH))
    }

    private fun StringBuilder.steps(steps: List<String>) {
        val numWidth = steps.size.toString().length
        steps.forEachIndexed { i, s ->
            val prefix = "  ${(i + 1).toString().padStart(numWidth)}. "
            appendLine(
                wrap(s, WIDTH - prefix.length)
                    .lines()
                    .mapIndexed { j, line ->
                        (if (j == 0) prefix else " ".repeat(prefix.length)) +
                            line
                    }.joinToString("\n"),
            )
        }
    }

    private fun center(s: String) = " ".repeat(((WIDTH - s.length) / 2).coerceAtLeast(0)) + s

    internal fun wrap(
        text: String,
        width: Int,
    ): String =
        text.lines().joinToString("\n") { paragraph ->
            val out = StringBuilder()
            var line = StringBuilder()
            for (word in paragraph.split(' ').filter { it.isNotEmpty() }) {
                if (line.isNotEmpty() && line.length + 1 + word.length > width) {
                    out.appendLine(line)
                    line = StringBuilder()
                }
                if (line.isNotEmpty()) line.append(' ')
                line.append(word)
            }
            out.append(line).toString()
        }
}
