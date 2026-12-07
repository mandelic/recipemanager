package apuw.recepti.ui

import javafx.application.ColorScheme
import javafx.application.Platform
import javafx.collections.ListChangeListener
import javafx.scene.Scene
import javafx.stage.Window
import java.util.prefs.Preferences

enum class ThemeMode(
    val label: String,
) {
    AUTO("Prati sustav"),
    LIGHT("Svijetla"),
    DARK("Tamna"),
}

/**
 * Svijetla/tamna tema za sve prozore aplikacije (i dijaloge).
 * U načinu AUTO prati postavku macOS-a (Svijetlo/Tamno) i mijenja se odmah kad se ona promijeni.
 * Odabir se pamti između pokretanja; -Drecepti.theme=light|dark|auto ga privremeno nadjačava.
 */
object Theme {
    private val prefs = Preferences.userNodeForPackage(Theme::class.java)
    private val baseCss = css("/app.css")
    private val darkCss = css("/dark.css")

    var mode: ThemeMode =
        System.getProperty("recepti.theme")?.let { p -> ThemeMode.entries.firstOrNull { it.name.equals(p, true) } }
            ?: runCatching { ThemeMode.valueOf(prefs.get("theme", ThemeMode.AUTO.name)) }.getOrDefault(ThemeMode.AUTO)
        set(value) {
            field = value
            prefs.put("theme", value.name)
            applyAll()
        }

    val isDark: Boolean
        get() =
            when (mode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.AUTO -> Platform.getPreferences().colorScheme == ColorScheme.DARK
            }

    /** Pozvati jednom, nakon pokretanja JavaFX-a. */
    fun install() {
        Window.getWindows().addListener(
            ListChangeListener { change ->
                while (change.next()) change.addedSubList.forEach { it.scene?.let(::apply) }
            },
        )
        Platform.getPreferences().colorSchemeProperty().addListener { _, _, _ -> applyAll() }
    }

    fun apply(scene: Scene) {
        val sheets = scene.stylesheets
        if (baseCss !in sheets) sheets.add(0, baseCss)
        if (isDark) {
            if (darkCss !in sheets) sheets += darkCss
        } else {
            sheets -= darkCss
        }
    }

    private fun applyAll() = Window.getWindows().forEach { it.scene?.let(::apply) }

    private fun css(path: String) = requireNotNull(Theme::class.java.getResource(path)) { path }.toExternalForm()
}
