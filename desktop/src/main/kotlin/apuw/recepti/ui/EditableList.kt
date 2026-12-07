package apuw.recepti.ui

import javafx.application.Platform
import javafx.geometry.Insets
import javafx.geometry.Pos
import javafx.scene.Node
import javafx.scene.control.Button
import javafx.scene.control.Label
import javafx.scene.control.Tooltip
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyEvent
import javafx.scene.layout.HBox
import javafx.scene.layout.Priority
import javafx.scene.layout.VBox

/** Popis redaka (sastojci, koraci, dijelovi) s gumbima za pomicanje gore/dolje i brisanje. */
class EditableList<R : EditableList.Row>(
    private val onChange: () -> Unit,
    private val numbered: Boolean = false,
    private val confirmRemove: (R) -> Boolean = { true },
    /** Kamo s fokusom kad se Enterom u praznom zadnjem retku izađe iz popisa. */
    private val onLeave: (() -> Unit)? = null,
    private val factory: () -> R,
) {
    interface Row {
        val node: Node

        fun focus() {}

        /** Poziva se kad korisnik pritisne Enter u retku – dodaje novi redak ispod. */
        fun onEnter(action: () -> Unit) {}

        /** Prazan redak: Enter u njemu (ako je zadnji) briše ga i izlazi iz popisa. */
        fun isBlank(): Boolean = false
    }

    val box = VBox(6.0)
    private val rows = mutableListOf<R>()
    val items: List<R> get() = rows

    fun add(
        row: R = factory(),
        notify: Boolean = true,
        at: Int = rows.size,
    ): R {
        rows.add(at, row)
        row.onEnter { enter(row) }
        rebuild()
        if (notify) {
            onChange()
            Platform.runLater { row.focus() }
        }
        return row
    }

    private fun enter(row: R) {
        val index = rows.indexOf(row)
        if (onLeave != null && index == rows.lastIndex && row.isBlank()) {
            rows.removeAt(index)
            rebuild()
            onChange()
            Platform.runLater { onLeave.invoke() }
        } else {
            add(at = index + 1)
        }
    }

    private fun move(
        index: Int,
        delta: Int,
    ) {
        val target = index + delta
        if (target !in rows.indices) return
        val focused = box.scene?.focusOwner
        rows.add(target, rows.removeAt(index))
        rebuild()
        onChange()
        Platform.runLater { focused?.requestFocus() }
    }

    private fun remove(index: Int) {
        if (!confirmRemove(rows[index])) return
        rows.removeAt(index)
        rebuild()
        onChange()
        Platform.runLater {
            when {
                rows.isNotEmpty() -> rows[minOf(index, rows.lastIndex)].focus()
                else -> onLeave?.invoke()
            }
        }
    }

    /** ⌥↑ / ⌥↓ pomiče redak, ⌘⌫ ga briše – samo za najdublji redak u kojem je fokus. */
    private fun shortcuts(
        wrapper: HBox,
        index: Int,
    ) {
        wrapper.properties[ROW_KEY] = true
        wrapper.addEventFilter(KeyEvent.KEY_PRESSED) { e ->
            if (!isInnermost(e.target as? Node, wrapper)) return@addEventFilter
            when {
                e.isAltDown && e.code == KeyCode.UP -> move(index, -1)
                e.isAltDown && e.code == KeyCode.DOWN -> move(index, 1)
                e.isShortcutDown && e.code == KeyCode.BACK_SPACE -> remove(index)
                else -> return@addEventFilter
            }
            e.consume()
        }
    }

    private fun isInnermost(
        target: Node?,
        wrapper: Node,
    ): Boolean {
        var n = target
        while (n != null && n !== wrapper) {
            if (n.properties[ROW_KEY] == true) return false
            n = n.parent
        }
        return n === wrapper
    }

    private fun rebuild() {
        box.children.setAll(
            rows.mapIndexed { i, row ->
                HBox(4.0).apply {
                    alignment = Pos.TOP_LEFT
                    shortcuts(this, i)
                    if (numbered) {
                        children +=
                            Label("${i + 1}.").apply {
                                minWidth = 24.0
                                padding = Insets(5.0, 0.0, 0.0, 0.0)
                                styleClass += "step-number"
                            }
                    }
                    children += row.node
                    HBox.setHgrow(row.node, Priority.ALWAYS)
                    children += small("↑", "Pomakni gore (⌥↑)") { move(i, -1) }.apply { isDisable = i == 0 }
                    children += small("↓", "Pomakni dolje (⌥↓)") { move(i, 1) }.apply { isDisable = i == rows.lastIndex }
                    children += small("✕", "Obriši (⌘⌫)") { remove(i) }
                }
            },
        )
    }

    private fun small(
        text: String,
        tip: String,
        action: () -> Unit,
    ) = Button(text).apply {
        styleClass += "small-button"
        minWidth = javafx.scene.layout.Region.USE_PREF_SIZE
        tooltip = Tooltip(tip)
        isFocusTraversable = false
        setOnAction { action() }
    }

    private companion object {
        const val ROW_KEY = "editable-list-row"
    }
}
