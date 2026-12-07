package apuw.recepti

import java.nio.file.Path
import java.nio.file.Paths

/**
 * Gdje aplikacija drži podatke. Zadano je ~/Recepti, a može se promijeniti
 * varijablom okruženja RECEPTI_HOME ili sistemskim svojstvom -Drecepti.home=...
 */
data class AppConfig(
    val homeDir: Path,
) {
    val recipesDir: Path get() = homeDir.resolve("recepti")
    val exportDir: Path get() = homeDir.resolve("izvoz")

    companion object {
        fun default(): AppConfig {
            val override = System.getProperty("recepti.home") ?: System.getenv("RECEPTI_HOME")
            val home = override?.let { Paths.get(it) } ?: Paths.get(System.getProperty("user.home"), "Recepti")
            return AppConfig(home)
        }
    }
}
