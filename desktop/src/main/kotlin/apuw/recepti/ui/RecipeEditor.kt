package apuw.recepti.ui

import apuw.recepti.model.Baking
import apuw.recepti.model.Category
import apuw.recepti.model.CommonUnits
import apuw.recepti.model.Component
import apuw.recepti.model.Difficulty
import apuw.recepti.model.Ingredient
import apuw.recepti.model.OvenMode
import apuw.recepti.model.PanSize
import apuw.recepti.model.Recipe
import apuw.recepti.model.RecipeValidationException
import apuw.recepti.service.NumberInput
import javafx.application.Platform
import javafx.beans.binding.Bindings
import javafx.collections.FXCollections
import javafx.geometry.Insets
import javafx.geometry.Pos
import javafx.scene.Node
import javafx.scene.control.Alert
import javafx.scene.control.ButtonType
import javafx.scene.control.CheckBox
import javafx.scene.control.ComboBox
import javafx.scene.control.Hyperlink
import javafx.scene.control.Label
import javafx.scene.control.MenuButton
import javafx.scene.control.MenuItem
import javafx.scene.control.ScrollPane
import javafx.scene.control.TextArea
import javafx.scene.control.TextField
import javafx.scene.control.TitledPane
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyEvent
import javafx.scene.layout.ColumnConstraints
import javafx.scene.layout.GridPane
import javafx.scene.layout.HBox
import javafx.scene.layout.Priority
import javafx.scene.layout.Region
import javafx.scene.layout.VBox

/**
 * Obrazac za uređivanje jednog recepta. [load] ga popuni, [collect] pročita natrag u [Recipe].
 * Svaka promjena poziva [onChange] (za pregled uživo i oznaku nespremljenih promjena).
 */
class RecipeEditor(
    private val onChange: () -> Unit,
) {
    private val content = VBox(10.0).apply { padding = Insets(14.0, 16.0, 24.0, 16.0) }
    val root = ScrollPane(content).apply { isFitToWidth = true }

    private var suppress = false
    var dirty = false
        private set
    private lateinit var form: Form

    fun load(recipe: Recipe) {
        suppress = true
        form = Form(recipe)
        content.children.setAll(form.nodes)
        root.vvalue = 0.0
        suppress = false
        dirty = false
    }

    fun markClean() {
        dirty = false
    }

    fun focusTitle() = form.title.requestFocus()

    /** Otvori izbornik "+ Dodaj dio" (⌘⇧N). */
    fun showAddComponent() {
        form.addComponent.requestFocus()
        form.addComponent.show()
    }

    /** Recept iz obrasca; [base] daje id i datume. Baca [RecipeValidationException] za neispravne brojeve. */
    fun collect(base: Recipe): Recipe = form.collect(base)

    private fun changed() {
        if (!suppress) {
            dirty = true
            onChange()
        }
    }

    // ---------- pomoćne tvornice polja ----------

    private fun text(
        value: String,
        prompt: String = "",
        width: Double? = null,
    ) = TextField(value).apply {
        promptText = prompt
        width?.let {
            prefWidth = it
            minWidth = it
            maxWidth = it
        }
        textProperty().addListener { _, _, _ -> changed() }
    }

    private fun area(
        value: String,
        prompt: String = "",
        rows: Int = 3,
    ) = TextArea(value).apply {
        promptText = prompt
        prefRowCount = rows
        isWrapText = true
        textProperty().addListener { _, _, _ -> changed() }
        // Tab prelazi na sljedeće polje umjesto da upiše tabulator (Ctrl+Tab je standardni prijelaz).
        addEventFilter(KeyEvent.KEY_PRESSED) { e ->
            if (e.code == KeyCode.TAB && !e.isControlDown) {
                e.consume()
                fireEvent(KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.TAB, e.isShiftDown, true, false, false))
            }
        }
    }

    private fun <T> combo(
        items: List<T>,
        value: T,
    ) = ComboBox(FXCollections.observableArrayList(items)).apply {
        this.value = value
        valueProperty().addListener { _, _, _ -> changed() }
    }

    private fun <T> choiceCombo(
        items: List<Choice<T>>,
        value: T?,
    ) = combo(items, items.first { it.value == value })

    private fun label(text: String) =
        Label(text).apply {
            styleClass += "field-label"
            minWidth = Region.USE_PREF_SIZE
        }

    /** Kratka oznaka uz polje (cm, min, ×) koja se nikad ne skraćuje. */
    private fun unitLabel(text: String) = Label(text).apply { minWidth = Region.USE_PREF_SIZE }

    private fun section(
        title: String,
        hint: String? = null,
    ): Node =
        VBox(2.0).apply {
            padding = Insets(10.0, 0.0, 0.0, 0.0)
            children += Label(title).apply { styleClass += "section" }
            hint?.let { children += Label(it).apply { styleClass += "hint" } }
        }

    private fun addLink(
        text: String,
        action: () -> Unit,
    ) = Hyperlink(text).apply {
        setOnAction { action() }
        // Tab dolazi i na "+ sastojak"/"+ korak"; Enter ili razmaknica ga aktiviraju.
        addEventHandler(KeyEvent.KEY_PRESSED) { e ->
            if (e.code == KeyCode.ENTER) {
                e.consume()
                fire()
            }
        }
    }

    private fun spacer() = Region().apply { HBox.setHgrow(this, Priority.ALWAYS) }

    /** Skupljač grešaka pri čitanju brojeva. */
    private class Problems {
        val list = mutableListOf<String>()

        fun number(
            field: TextField,
            label: String,
        ): Double? =
            try {
                NumberInput.parse(field.text)
            } catch (e: NumberFormatException) {
                list += "$label: \"${field.text.trim()}\" nije broj"
                null
            }

        /** Minute, jedno vrijeme ili raspon "10-12". */
        fun minutes(
            field: TextField,
            label: String,
        ): Pair<Int, Int?>? =
            try {
                NumberInput.parseMinutes(field.text)
            } catch (e: NumberFormatException) {
                list += "$label: \"${field.text.trim()}\" – upiši minute, npr. 25 ili 10-12"
                null
            }

        fun int(
            field: TextField,
            label: String,
            range: IntRange? = null,
        ): Int? {
            val value =
                try {
                    NumberInput.parseInt(field.text)
                } catch (e: NumberFormatException) {
                    list += "$label: \"${field.text.trim()}\" nije cijeli broj"
                    return null
                }
            if (value != null && range != null && value !in range) {
                list += "$label: mora biti između ${range.first} i ${range.last}"
                return null
            }
            return value
        }
    }

    // ---------- obrazac ----------

    private inner class Form(
        r: Recipe,
    ) {
        val title = text(r.title, "npr. Orahnjača").apply { styleClass += "title-field" }
        val tips = area(r.tips, "Savjeti, zamjene, što pripaziti", 3)
        val storage = area(r.storage, "npr. u hladnjaku do 5 dana", 2)
        val category = combo(Category.entries.toList(), r.category)
        val difficulty = choiceCombo(Choice.optional(Difficulty.entries.toList()), r.difficulty)
        val panShape = combo(listOf(PAN_NONE, PAN_RECT, PAN_ROUND), panShapeOf(r.panSize)).apply { minWidth = 118.0 }
        val panA = text(panA(r.panSize), "", 56.0)
        val panX = unitLabel("×")
        val panB = text(panB(r.panSize), "", 56.0)
        val panUnit = unitLabel("cm")
        val yieldField = text(r.yield, "npr. 40 komada, 1 torta")
        val prep = text(minutesText(r.prepMinutes, r.prepMinutesMax), "npr. 45-60", 84.0)
        val resting = text(r.resting, "npr. preko noći u hladnjaku")
        val source = text(r.source, "baka, knjiga, web adresa…")
        val rating = choiceCombo(Choice.optional((1..5).toList()) { "★".repeat(it) }, r.rating).apply { minWidth = 110.0 }
        val favorite =
            CheckBox("Omiljeni").apply {
                minWidth = Region.USE_PREF_SIZE
                isSelected = r.favorite
                selectedProperty().addListener {
                    _,
                    _,
                    _,
                    ->
                    changed()
                }
            }
        val tags = text(r.tags.joinToString(", "), "odvojene zarezom: Božić, posno, za goste")
        val description = area(r.description, "Kratki opis kolača", 2)

        val components =
            EditableList(::changed, confirmRemove = ::confirmRemoveComponent) { ComponentRow(Component("")) }.apply {
                r.components.forEach { add(ComponentRow(it), notify = false) }
            }
        val assembly =
            EditableList(::changed, numbered = true, onLeave = { tips.requestFocus() }) { StepRow("") }.apply {
                r.assemblySteps.forEach { add(StepRow(it), notify = false) }
            }

        val nodes: List<Node>
        val addComponent = MenuButton("+ Dodaj dio")

        init {
            panShape.valueProperty().addListener { _, _, _ -> updatePanFields() }
            updatePanFields()

            val grid =
                GridPane().apply {
                    hgap = 10.0
                    vgap = 8.0
                    columnConstraints +=
                        listOf(
                            ColumnConstraints().apply { minWidth = Region.USE_PREF_SIZE },
                            ColumnConstraints().apply {
                                hgrow = Priority.ALWAYS
                                minWidth = 0.0
                                percentWidth = 40.0
                            },
                            ColumnConstraints().apply { minWidth = Region.USE_PREF_SIZE },
                            ColumnConstraints().apply {
                                hgrow = Priority.ALWAYS
                                minWidth = 0.0
                            },
                        )
                    add(label("Naziv"), 0, 0)
                    add(title, 1, 0, 3, 1)
                    add(label("Vrsta"), 0, 1)
                    add(category, 1, 1)
                    add(label("Težina"), 2, 1)
                    add(difficulty, 3, 1)
                    add(label("Pleh/kalup"), 0, 2)
                    add(HBox(6.0, panShape, panA, panX, panB, panUnit).apply { alignment = Pos.CENTER_LEFT }, 1, 2, 3, 1)
                    add(label("Količina"), 0, 3)
                    add(yieldField, 1, 3)
                    add(label("Priprema"), 2, 3)
                    add(HBox(6.0, prep, unitLabel("min")).apply { alignment = Pos.CENTER_LEFT }, 3, 3)
                    add(label("Hlađenje"), 0, 4)
                    add(resting, 1, 4)
                    add(label("Izvor"), 2, 4)
                    add(source, 3, 4)
                    add(label("Ocjena"), 0, 5)
                    add(HBox(12.0, rating, favorite).apply { alignment = Pos.CENTER_LEFT }, 1, 5, 3, 1)
                    add(label("Oznake"), 0, 6)
                    add(tags, 1, 6, 3, 1)
                    add(label("Opis"), 0, 7)
                    add(description, 1, 7, 3, 1)
                }
            listOf(category, difficulty).forEach {
                it.maxWidth = Double.MAX_VALUE
                it.minWidth = 0.0
                it.prefWidth = 120.0
            }

            addComponent.apply {
                items +=
                    COMPONENT_PRESETS.map { name ->
                        MenuItem(name.ifEmpty { "Drugo…" }).apply {
                            setOnAction { components.add(ComponentRow(Component(name))) }
                        }
                    }
            }

            nodes =
                listOf(
                    grid,
                    section("Dijelovi kolača", "Svaki dio (kore, krema, fil, glazura…) ima svoje sastojke, postupak i pečenje."),
                    components.box,
                    addComponent,
                    section(
                        "Slaganje i završna obrada",
                        "Neobavezno – npr. slaganje kora, spajanje keksa pekmezom, umakanje u čokoladu, rezanje. Prazno se ne ispisuje.",
                    ),
                    assembly.box,
                    addLink("+ korak") { assembly.add() },
                    section("Savjeti"),
                    tips,
                    section("Čuvanje"),
                    storage,
                )
        }

        private fun updatePanFields() {
            val shape = panShape.value
            listOf(panA, panUnit).forEach { it.isVisible = shape != PAN_NONE }
            listOf(panX, panB).forEach { it.isVisible = shape == PAN_RECT }
            panA.promptText = if (shape == PAN_ROUND) "Ø" else "širina"
            panB.promptText = "dužina"
        }

        fun collect(base: Recipe): Recipe {
            val p = Problems()
            val panTyped = panA.text.isNotBlank() || (panShape.value == PAN_RECT && panB.text.isNotBlank())
            val pan =
                when (panShape.value.takeIf { panTyped }) {
                    PAN_RECT -> {
                        val a = p.number(panA, "Širina pleha")
                        val b = p.number(panB, "Dužina pleha")
                        if (a != null &&
                            b != null &&
                            a > 0 &&
                            b > 0
                        ) {
                            PanSize.Rectangle(a, b)
                        } else {
                            null.also {
                                if (a == null ||
                                    b == null ||
                                    a <= 0 ||
                                    b <= 0
                                ) {
                                    p.list += "Pleh: upiši i širinu i dužinu u cm (ili ostavi oboje prazno)"
                                }
                            }
                        }
                    }
                    PAN_ROUND -> {
                        val d = p.number(panA, "Promjer kalupa")
                        if (d != null && d > 0) PanSize.Round(d) else null.also { p.list += "Kalup: upiši promjer u cm" }
                    }
                    else -> null
                }
            val prepMinutes = p.minutes(prep, "Priprema")
            val comps = components.items.mapIndexed { i, row -> row.collect(p, i) }
            if (p.list.isNotEmpty()) throw RecipeValidationException(p.list)
            return base.copy(
                title = title.text,
                category = category.value,
                difficulty = difficulty.value.value,
                panSize = pan,
                yield = yieldField.text.trim(),
                prepMinutes = prepMinutes?.first,
                prepMinutesMax = prepMinutes?.second,
                resting = resting.text.trim(),
                source = source.text.trim(),
                rating = rating.value.value,
                favorite = favorite.isSelected,
                tags =
                    tags.text
                        .split(',')
                        .map { it.trim() }
                        .filter { it.isNotEmpty() }
                        .toSet(),
                description = description.text.trim(),
                components = comps,
                assemblySteps = assembly.items.map { it.text() }.filter { it.isNotEmpty() },
                tips = tips.text.trim(),
                storage = storage.text.trim(),
            )
        }
    }

    private fun confirmRemoveComponent(row: ComponentRow): Boolean {
        if (row.isEmpty()) return true
        val alert =
            Alert(
                Alert.AlertType.CONFIRMATION,
                "Obrisati dio \"${row.name.text.ifBlank { "bez naziva" }}\" sa svim sastojcima i koracima?",
                ButtonType.OK,
                ButtonType.CANCEL,
            )
        alert.headerText = null
        alert.title = "Brisanje dijela"
        return alert.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK
    }

    // ---------- retci ----------

    private inner class ComponentRow(
        c: Component,
    ) : EditableList.Row {
        val name = text(c.name, "naziv dijela, npr. Krema")
        val temp = text(c.baking?.temperatureC?.toString() ?: "", "°C", 64.0)
        val minutes = text(minutesText(c.baking?.minutes, c.baking?.minutesMax), "npr. 10-12", 84.0)
        val addIngredient = addLink("+ sastojak") { ingredients.add() }
        val addStep = addLink("+ korak") { steps.add() }
        val ingredients: EditableList<IngredientRow> =
            EditableList(::changed, onLeave = { (steps.items.firstOrNull()?.area ?: addStep).requestFocus() }) {
                IngredientRow(Ingredient(""))
            }.apply {
                c.ingredients.forEach { add(IngredientRow(it), notify = false) }
            }
        val steps: EditableList<StepRow> =
            EditableList(::changed, numbered = true, onLeave = { temp.requestFocus() }) { StepRow("") }.apply {
                c.steps.forEach { add(StepRow(it), notify = false) }
            }
        val mode = choiceCombo(Choice.optional(OvenMode.entries.toList(), "način pečenja") { it.label }, c.baking?.mode)
        val bakeNote = text(c.baking?.note ?: "", "npr. dok ne porumeni")
        val note = area(c.note, "Napomena za ovaj dio", 2)

        override val node: Node =
            TitledPane().apply {
                textProperty().bind(Bindings.createStringBinding({ name.text.ifBlank { "Novi dio" } }, name.textProperty()))
                maxWidth = Double.MAX_VALUE
                styleClass += "component"
                content =
                    VBox(
                        8.0,
                        HBox(8.0, label("Naziv"), name).apply {
                            alignment = Pos.CENTER_LEFT
                            HBox.setHgrow(name, Priority.ALWAYS)
                        },
                        Label("Sastojci").apply { styleClass += "subsection" },
                        ingredientHeader(),
                        ingredients.box,
                        addIngredient,
                        Label("Postupak").apply { styleClass += "subsection" },
                        steps.box,
                        addStep,
                        Label("Pečenje").apply { styleClass += "subsection" },
                        HBox(6.0, temp, unitLabel("°C"), minutes, unitLabel("min"), mode, bakeNote).apply {
                            alignment = Pos.CENTER_LEFT
                            HBox.setHgrow(bakeNote, Priority.ALWAYS)
                        },
                        note,
                    )
            }

        override fun focus() = name.requestFocus()

        fun isEmpty() =
            name.text.isBlank() &&
                ingredients.items.all { it.isEmpty() } &&
                steps.items.all { it.text().isEmpty() }

        fun collect(
            p: Problems,
            index: Int,
        ): Component {
            val label = name.text.ifBlank { "Dio ${index + 1}" }
            val t = p.int(temp, "$label – temperatura", 30..300)
            val m = p.minutes(minutes, "$label – vrijeme pečenja")
            val baking = Baking(t, m?.first, mode.value.value, bakeNote.text.trim(), minutesMax = m?.second)
            return Component(
                name = name.text.trim(),
                ingredients = ingredients.items.mapNotNull { it.collect(p, label) },
                steps = steps.items.map { it.text() }.filter { it.isNotEmpty() },
                baking = baking.takeUnless { it.isEmpty() },
                note = note.text.trim(),
            )
        }
    }

    private fun ingredientHeader() =
        HBox(
            4.0,
            Label("Količina").apply { prefWidth = QTY_W },
            Label("Jedinica").apply { prefWidth = UNIT_W },
            Label("Sastojak").apply {
                HBox.setHgrow(this, Priority.ALWAYS)
                maxWidth = Double.MAX_VALUE
            },
            Label("Napomena").apply { prefWidth = NOTE_W },
            Region().apply { minWidth = 96.0 },
        ).apply { styleClass += "hint" }

    private inner class IngredientRow(
        ing: Ingredient,
    ) : EditableList.Row {
        val qty = text(ing.quantity?.let { formatNumber(it) } ?: "", "", QTY_W)
        val unit =
            ComboBox(FXCollections.observableArrayList(CommonUnits.ALL)).apply {
                isEditable = true
                prefWidth = UNIT_W
                minWidth = UNIT_W
                editor.text = ing.unit
                editor.textProperty().addListener { _, _, _ -> changed() }
            }
        val name = text(ing.name, "npr. glatko brašno").apply { minWidth = 110.0 }
        val note = text(ing.note, "npr. sobne temp.", NOTE_W)

        override val node: Node =
            HBox(4.0, qty, unit, name, note).apply {
                HBox.setHgrow(name, Priority.ALWAYS)
                maxWidth = Double.MAX_VALUE
            }

        override fun focus() = qty.requestFocus()

        override fun onEnter(action: () -> Unit) {
            listOf(qty, name, note).forEach { it.setOnAction { action() } }
            unit.addEventFilter(KeyEvent.KEY_PRESSED) { e ->
                if (e.code == KeyCode.ENTER && !unit.isShowing) Platform.runLater(action)
            }
        }

        override fun isBlank() = isEmpty() && note.text.isBlank()

        fun isEmpty() = qty.text.isBlank() && unit.editor.text.isBlank() && name.text.isBlank()

        fun collect(
            p: Problems,
            component: String,
        ): Ingredient? {
            if (isEmpty() && note.text.isBlank()) return null
            val q = p.number(qty, "$component – količina za \"${name.text.trim()}\"")
            if (q != null && q < 0) p.list += "$component: količina ne može biti negativna"
            if (name.text.isBlank()) p.list += "$component: sastojak bez naziva"
            return Ingredient(name.text.trim(), q?.takeIf { it >= 0 }, unit.editor.text.trim(), note.text.trim())
        }
    }

    private inner class StepRow(
        value: String,
    ) : EditableList.Row {
        val area = area(value, "Opiši korak… (Enter = novi korak, ⇧Enter = novi red)", 2)
        override val node: Node = area.apply { maxWidth = Double.MAX_VALUE }

        override fun focus() = area.requestFocus()

        override fun onEnter(action: () -> Unit) {
            area.addEventFilter(KeyEvent.KEY_PRESSED) { e ->
                if (e.code == KeyCode.ENTER) {
                    e.consume()
                    if (e.isShiftDown) area.replaceSelection("\n") else action()
                }
            }
        }

        override fun isBlank() = text().isEmpty()

        fun text() = area.text.trim()
    }

    companion object {
        private const val QTY_W = 56.0
        private const val UNIT_W = 96.0
        private const val NOTE_W = 110.0
        private const val PAN_NONE = "bez pleha"
        private const val PAN_RECT = "pravokutni"
        private const val PAN_ROUND = "okrugli"
        private val COMPONENT_PRESETS = listOf("Tijesto", "Kore", "Biskvit", "Krema", "Fil", "Glazura", "Preljev", "Ukras", "")

        private fun panShapeOf(p: PanSize?) =
            when (p) {
                is PanSize.Rectangle -> PAN_RECT
                is PanSize.Round -> PAN_ROUND
                null -> PAN_NONE
            }

        private fun panA(p: PanSize?) =
            when (p) {
                is PanSize.Rectangle -> formatNumber(p.widthCm)
                is PanSize.Round -> formatNumber(p.diameterCm)
                null -> ""
            }

        private fun minutesText(
            min: Int?,
            max: Int?,
        ) = when {
            min == null -> ""
            max == null -> "$min"
            else -> "$min-$max"
        }

        private fun panB(p: PanSize?) = (p as? PanSize.Rectangle)?.let { formatNumber(it.lengthCm) } ?: ""

        fun formatNumber(d: Double): String =
            apuw.recepti.export.QuantityFormat
                .number(d)
    }
}
