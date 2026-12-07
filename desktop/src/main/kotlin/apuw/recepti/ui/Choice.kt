package apuw.recepti.ui

/** Stavka padajućeg izbornika koja može biti i "ništa" (null). */
data class Choice<T>(
    val value: T?,
    val label: String,
) {
    override fun toString() = label

    companion object {
        fun <T> optional(
            values: List<T>,
            none: String = "—",
            label: (T) -> String = { it.toString() },
        ): List<Choice<T>> = listOf(Choice<T>(null, none)) + values.map { Choice(it, label(it)) }
    }
}
