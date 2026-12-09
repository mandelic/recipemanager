package apuw.recepti.ui

import apuw.recepti.AppConfig
import apuw.recepti.export.ExportFormat
import apuw.recepti.export.ExportService
import apuw.recepti.model.Category
import apuw.recepti.model.PanSize
import apuw.recepti.model.Recipe
import apuw.recepti.model.RecipeValidationException
import apuw.recepti.service.NumberInput
import apuw.recepti.service.RecipeFilter
import apuw.recepti.service.RecipeService
import apuw.recepti.service.Scaling
import apuw.recepti.storage.JsonFileRecipeRepository
import javafx.animation.PauseTransition
import javafx.application.Application
import javafx.application.Platform
import javafx.collections.FXCollections
import javafx.geometry.Insets
import javafx.geometry.Pos
import javafx.scene.Scene
import javafx.scene.control.Alert
import javafx.scene.control.Button
import javafx.scene.control.ButtonBar
import javafx.scene.control.ButtonType
import javafx.scene.control.CheckBox
import javafx.scene.control.ComboBox
import javafx.scene.control.Dialog
import javafx.scene.control.Label
import javafx.scene.control.ListCell
import javafx.scene.control.ListView
import javafx.scene.control.MenuButton
import javafx.scene.control.RadioMenuItem
import javafx.scene.control.SelectionMode
import javafx.scene.control.Separator
import javafx.scene.control.SplitPane
import javafx.scene.control.TextField
import javafx.scene.control.ToggleButton
import javafx.scene.control.ToggleGroup
import javafx.scene.control.ToolBar
import javafx.scene.control.Tooltip
import javafx.scene.image.Image
import javafx.scene.input.KeyCode
import javafx.scene.input.KeyCodeCombination
import javafx.scene.input.KeyCombination
import javafx.scene.layout.BorderPane
import javafx.scene.layout.GridPane
import javafx.scene.layout.HBox
import javafx.scene.layout.Priority
import javafx.scene.layout.Region
import javafx.scene.layout.VBox
import javafx.stage.FileChooser
import javafx.stage.Stage
import javafx.util.Duration
import java.io.File
import java.nio.file.Files
import java.util.UUID
import java.util.prefs.Preferences
import javax.imageio.ImageIO

class RecipeApp : Application() {
    private val config = AppConfig.default()
    private val service = RecipeService(JsonFileRecipeRepository(config.recipesDir))
    private val exporter = ExportService(config.exportDir)

    private lateinit var stage: Stage
    private val list = ListView<Recipe>()
    private val search = TextField()
    private val categoryFilter = ComboBox(FXCollections.observableArrayList(Choice.optional(Category.entries.toList(), "Sve vrste")))
    private val favoritesOnly = ToggleButton("♥ Omiljeni").apply { minWidth = Region.USE_PREF_SIZE }
    private val status = Label()
    private val preview = PreviewPane()
    private val previewDelay = PauseTransition(Duration.millis(350.0))
    private val editor = RecipeEditor(onChange = ::onEditorChanged)

    /** Recept koji se trenutno uređuje (spremljena verzija ili novi, još nespremljeni). */
    private var current: Recipe = Recipe(title = "")
    private var ignoreSelection = false

    override fun start(stage: Stage) {
        this.stage = stage
        previewDelay.setOnFinished { refreshPreview() }

        val root =
            BorderPane().apply {
                top = toolbar()
                center =
                    SplitPane(listPane(), editor.root, preview.root).apply {
                        setDividerPositions(0.15, 0.62)
                    }
                bottom = status.apply { styleClass += "status" }
            }
        SplitPane.setResizableWithParent(root.center.let { (it as SplitPane).items[0] }, false)

        val scene = Scene(root, 1440.0, 900.0)
        Theme.install()
        Theme.apply(scene)
        scene.accelerators[KeyCodeCombination(KeyCode.S, KeyCombination.SHORTCUT_DOWN)] = Runnable { save() }
        scene.accelerators[KeyCodeCombination(KeyCode.N, KeyCombination.SHORTCUT_DOWN)] = Runnable { newRecipe() }
        scene.accelerators[KeyCodeCombination(KeyCode.F, KeyCombination.SHORTCUT_DOWN)] = Runnable { search.requestFocus() }
        scene.accelerators[KeyCodeCombination(KeyCode.N, KeyCombination.SHORTCUT_DOWN, KeyCombination.SHIFT_DOWN)] =
            Runnable { editor.showAddComponent() }
        scene.accelerators[KeyCodeCombination(KeyCode.D, KeyCombination.SHORTCUT_DOWN)] = Runnable { duplicate() }
        scene.accelerators[KeyCodeCombination(KeyCode.P, KeyCombination.SHORTCUT_DOWN)] = Runnable { exportCurrent(ExportFormat.PDF) }
        scene.accelerators[KeyCodeCombination(KeyCode.L, KeyCombination.SHORTCUT_DOWN)] = Runnable { list.requestFocus() }
        scene.accelerators[KeyCodeCombination(KeyCode.F1)] = Runnable { showShortcuts() }

        stage.scene = scene
        javaClass.getResourceAsStream("/icon.png")?.use { stage.icons += Image(it) }
        stage.setOnCloseRequest { e -> if (!confirmDiscard()) e.consume() }
        stage.show()

        refreshList()
        if (list.items.isNotEmpty()) {
            list.selectionModel.select(0)
        } else {
            open(Recipe(title = ""))
            setStatus("Još nema recepata – upiši prvi i spremi ga (⌘S). Podaci se spremaju u ${config.recipesDir}")
        }

        System.getProperty("recepti.snapshot")?.let { scheduleSnapshot(scene, File(it)) }
    }

    // ---------- izgled ----------

    private fun toolbar(): ToolBar {
        fun button(
            text: String,
            tip: String,
            action: () -> Unit,
        ) = Button(text).apply {
            tooltip = Tooltip(tip)
            setOnAction { action() }
        }
        return ToolBar(
            button("+ Novi", "Novi recept (⌘N)") { newRecipe() },
            button("Spremi", "Spremi recept (⌘S)") { save() }.apply { styleClass += "primary" },
            button("Kopiraj", "Napravi kopiju recepta (⌘D)") { duplicate() },
            button("Obriši", "Obriši recept") { delete() },
            Separator(),
            button("Ispis PDF", "Spremi ovaj recept kao PDF za ispis (⌘P)") { exportCurrent(ExportFormat.PDF) },
            button("Ispis TXT", "Spremi ovaj recept kao običan tekst") { exportCurrent(ExportFormat.TXT) },
            button("Drugi pleh…", "PDF s količinama preračunatim na drugi pleh ili kalup") { exportScaled() },
            Region().apply { HBox.setHgrow(this, Priority.ALWAYS) },
            button("Zbirka PDF", "Svi recepti s popisa (prema filtru) u jednom PDF-u") { exportCollection() },
            button("Popis za kupnju", "Za označene recepte (⌘/Shift + klik za više)") { exportShopping() },
            Separator(),
            button("⌨ Prečaci", "Popis tipkovničkih prečaca (F1)") { showShortcuts() },
            themeMenu(),
        )
    }

    private fun showShortcuts() {
        val rows =
            listOf(
                "Recepti" to "",
                "⌘N" to "novi recept",
                "⌘S" to "spremi",
                "⌘D" to "kopija recepta",
                "⌘P" to "ispis PDF",
                "⌘F" to "traži",
                "⌘L" to "popis recepata (↑ ↓ za odabir)",
                "Uređivanje" to "",
                "Tab / ⇧Tab" to "sljedeće / prethodno polje (i \"+ sastojak\", \"+ korak\")",
                "Enter" to "u sastojku ili koraku: novi redak ispod",
                "Enter u praznom retku" to "makne prazan redak i prijeđe na sljedeći dio (sastojci → postupak → pečenje)",
                "⇧Enter" to "novi red unutar istog koraka",
                "⌥↑ / ⌥↓" to "pomakni sastojak, korak ili dio gore / dolje",
                "⌘⌫" to "obriši sastojak, korak ili dio",
                "⌘⇧N" to "dodaj dio (kore, krema…) – izaberi strelicama i Enterom",
                "Vremena" to "",
                "25  ili  10-12" to "jedno vrijeme ili raspon, u minutama",
            )
        val grid =
            GridPane().apply {
                hgap = 18.0
                vgap = 5.0
                rows.forEachIndexed { i, (key, text) ->
                    if (text.isEmpty()) {
                        add(Label(key).apply { styleClass += "section" }, 0, i, 2, 1)
                    } else {
                        add(Label(key).apply { styleClass += "primary" }, 0, i)
                        add(Label(text), 1, i)
                    }
                }
            }
        Alert(Alert.AlertType.INFORMATION)
            .apply {
                title = "Prečaci"
                headerText = null
                graphic = null
                initOwner(stage)
                dialogPane.content = grid
            }.showAndWait()
    }

    private fun themeMenu(): MenuButton {
        val group = ToggleGroup()
        return MenuButton("◐ Tema").apply {
            tooltip = Tooltip("Svijetla ili tamna tema")
            items +=
                ThemeMode.entries.map { m ->
                    RadioMenuItem(m.label).apply {
                        toggleGroup = group
                        isSelected = Theme.mode == m
                        setOnAction { Theme.mode = m }
                    }
                }
        }
    }

    private fun listPane(): VBox {
        search.promptText = "Traži (naziv, sastojak…)"
        search.textProperty().addListener { _, _, _ -> refreshList(current.id) }
        categoryFilter.value = categoryFilter.items.first()
        categoryFilter.maxWidth = Double.MAX_VALUE
        categoryFilter.valueProperty().addListener { _, _, _ -> refreshList(current.id) }
        favoritesOnly.selectedProperty().addListener { _, _, _ -> refreshList(current.id) }

        list.selectionModel.selectionMode = SelectionMode.MULTIPLE
        list.setCellFactory { RecipeCell() }
        list.selectionModel.selectedItemProperty().addListener { _, _, selected -> onListSelection(selected) }
        list.placeholder = Label("Nema recepata").apply { styleClass += "hint" }
        VBox.setVgrow(list, Priority.ALWAYS)

        return VBox(
            8.0,
            search,
            HBox(6.0, categoryFilter, favoritesOnly).apply { HBox.setHgrow(categoryFilter, Priority.ALWAYS) },
            list,
        ).apply {
            padding = Insets(10.0)
            minWidth = 220.0
        }
    }

    private class RecipeCell : ListCell<Recipe>() {
        override fun updateItem(
            item: Recipe?,
            empty: Boolean,
        ) {
            super.updateItem(item, empty)
            if (empty || item == null) {
                text = null
                graphic = null
                return
            }
            text = null
            graphic =
                VBox(
                    1.0,
                    Label((if (item.favorite) "♥ " else "") + item.title.ifBlank { "(bez naziva)" }).apply {
                        styleClass +=
                            "recipe-cell-title"
                    },
                    Label(item.category.label).apply { styleClass += "recipe-cell-sub" },
                )
        }
    }

    // ---------- popis i odabir ----------

    private fun refreshList(selectId: UUID? = null) {
        val filter =
            RecipeFilter(
                text = search.text,
                category = categoryFilter.value?.value,
                favoritesOnly = favoritesOnly.isSelected,
            )
        ignoreSelection = true
        list.items.setAll(service.list(filter))
        val index = selectId?.let { id -> list.items.indexOfFirst { it.id == id } } ?: -1
        if (index >= 0) list.selectionModel.clearAndSelect(index) else list.selectionModel.clearSelection()
        ignoreSelection = false
    }

    private fun onListSelection(selected: Recipe?) {
        if (ignoreSelection || selected == null || selected.id == current.id) return
        if (list.selectionModel.selectedItems.size > 1) return // više označenih = za zbirku/popis za kupnju
        if (!confirmDiscard()) {
            Platform.runLater { refreshList(current.id) }
            return
        }
        open(selected)
    }

    private fun open(recipe: Recipe) {
        current = recipe
        editor.load(recipe)
        updateTitle()
        refreshPreview()
        if (recipe.title.isBlank()) Platform.runLater { editor.focusTitle() }
    }

    private fun onEditorChanged() {
        updateTitle()
        previewDelay.playFromStart()
    }

    private fun refreshPreview() {
        try {
            preview.show(editor.collect(current))
        } catch (e: RecipeValidationException) {
            setStatus("Pregled čeka ispravan unos: ${e.problems.first()}")
        }
    }

    private fun updateTitle() {
        val name = current.title.ifBlank { "Novi recept" }
        stage.title = "Recepti – $name${if (editor.dirty) " •" else ""}"
    }

    // ---------- radnje ----------

    private fun isSaved() = list.items.any { it.id == current.id } || runCatching { service.get(current.id) }.isSuccess

    private fun save(): Boolean =
        try {
            val saved = service.save(editor.collect(current))
            current = saved
            editor.markClean()
            refreshList(saved.id)
            updateTitle()
            setStatus("Spremljeno: ${saved.title}")
            true
        } catch (e: RecipeValidationException) {
            showError("Recept nije spremljen", e.problems.joinToString("\n") { "• $it" })
            false
        }

    private fun newRecipe() {
        if (!confirmDiscard()) return
        ignoreSelection = true
        list.selectionModel.clearSelection()
        ignoreSelection = false
        open(Recipe(title = ""))
        setStatus("Novi recept – upiši naziv, dodaj dijelove pa spremi (⌘S)")
    }

    private fun duplicate() {
        if (!isSaved() || editor.dirty) {
            if (!ask("Recept treba prvo spremiti. Spremiti sada?")) return
            if (!save()) return
        }
        val copy = service.duplicate(current.id)
        refreshList(copy.id)
        open(copy)
        setStatus("Napravljena kopija: ${copy.title}")
    }

    private fun delete() {
        if (!isSaved()) {
            newRecipe()
            return
        }
        if (!ask("Trajno obrisati recept \"${current.title}\"? Ovo se ne može poništiti.")) return
        service.delete(current.id)
        setStatus("Obrisano: ${current.title}")
        editor.markClean()
        refreshList()
        if (list.items.isNotEmpty()) list.selectionModel.select(0) else open(Recipe(title = ""))
    }

    private fun exportCurrent(format: ExportFormat) {
        val recipe = collectOrShowError() ?: return
        val file = chooseFile("${ExportService.fileName(recipe.title)}.${format.extension}", format) ?: return
        exporter.export(recipe, format, file.toPath())
        exported(file)
    }

    private fun exportScaled() {
        val recipe = collectOrShowError() ?: return
        val from = recipe.panSize
        if (from == null) {
            showError("Nema veličine pleha", "Upiši veličinu pleha ili kalupa u recept da bi se količine mogle preračunati.")
            return
        }
        val to = askPanSize(from) ?: return
        val scaled = Scaling.scaleToPan(recipe, to)
        val name = "${ExportService.fileName(recipe.title)}-${ExportService.fileName(to.dimensions)}.pdf"
        val file = chooseFile(name, ExportFormat.PDF) ?: return
        exporter.export(scaled.copy(title = "${recipe.title} (${to.label})"), ExportFormat.PDF, file.toPath())
        exported(file, "faktor ${apuw.recepti.export.QuantityFormat.number(Scaling.factor(from, to))}")
    }

    private fun exportCollection() {
        val recipes = list.items.toList()
        if (recipes.isEmpty()) return
        val combine = askCollectionOptions(recipes.size) ?: return
        val file = chooseFile("moji-recepti.pdf", ExportFormat.PDF) ?: return
        exporter.exportCollection(recipes, ExportFormat.PDF, file.toPath(), combineShort = combine)
        exported(file, "${recipes.size} recepata")
    }

    /** Pita kako složiti zbirku; vraća odabir kvačice ili null ako je odustala. Odabir se pamti. */
    private fun askCollectionOptions(count: Int): Boolean? {
        val prefs = Preferences.userNodeForPackage(RecipeApp::class.java)
        val combine =
            CheckBox("Kratke recepte stavi zajedno na stranicu").apply {
                isSelected = prefs.getBoolean("combineShort", false)
            }
        val dialog =
            Dialog<ButtonType>().apply {
                title = "Zbirka PDF"
                headerText = "Zbirka od $count ${if (count % 10 == 1 && count % 100 != 11) "recepta" else "recepata"}"
                initOwner(stage)
                dialogPane.buttonTypes += listOf(ButtonType.OK, ButtonType.CANCEL)
                dialogPane.content =
                    VBox(
                        8.0,
                        Label("Na naslovnici je kazalo s brojevima stranica, recepti su složeni po vrsti."),
                        combine,
                        Label("Recept ide ispod prethodnog samo ako cijeli stane na ostatak stranice.").apply { styleClass += "hint" },
                    )
            }
        if (dialog.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) return null
        prefs.putBoolean("combineShort", combine.isSelected)
        return combine.isSelected
    }

    private fun exportShopping() {
        val selected =
            list.selectionModel.selectedItems
                .toList()
                .ifEmpty { listOfNotNull(collectOrShowError()) }
        if (selected.isEmpty()) return
        val file = chooseFile("popis-za-kupnju.txt", ExportFormat.TXT) ?: return
        exporter.exportShoppingList(selected, file.toPath())
        exported(file, selected.joinToString(", ") { it.title })
    }

    private fun exported(
        file: File,
        detail: String? = null,
    ) {
        setStatus("Spremljeno: ${file.absolutePath}${detail?.let { " ($it)" } ?: ""}")
        hostServices.showDocument(file.toURI().toString())
    }

    private fun collectOrShowError(): Recipe? =
        try {
            editor.collect(current)
        } catch (e: RecipeValidationException) {
            showError("Ispravi unos", e.problems.joinToString("\n") { "• $it" })
            null
        }

    // ---------- dijalozi ----------

    /** true = smije se nastaviti (spremljeno ili odbačeno), false = odustani. */
    private fun confirmDiscard(): Boolean {
        if (!editor.dirty) return true
        val saveBtn = ButtonType("Spremi", ButtonBar.ButtonData.YES)
        val discardBtn = ButtonType("Odbaci promjene", ButtonBar.ButtonData.NO)
        val alert =
            Alert(
                Alert.AlertType.CONFIRMATION,
                "Recept \"${current.title.ifBlank { "Novi recept" }}\" ima nespremljene promjene.",
                saveBtn,
                discardBtn,
                ButtonType.CANCEL,
            ).apply {
                headerText = null
                title = "Nespremljene promjene"
                initOwner(stage)
            }
        return when (alert.showAndWait().orElse(ButtonType.CANCEL)) {
            saveBtn -> save()
            discardBtn -> {
                editor.markClean()
                true
            }
            else -> false
        }
    }

    private fun ask(question: String): Boolean {
        val alert =
            Alert(Alert.AlertType.CONFIRMATION, question, ButtonType.OK, ButtonType.CANCEL).apply {
                headerText = null
                initOwner(stage)
            }
        return alert.showAndWait().orElse(ButtonType.CANCEL) == ButtonType.OK
    }

    private fun showError(
        header: String,
        details: String,
    ) {
        Alert(Alert.AlertType.WARNING, details)
            .apply {
                headerText = header
                title = "Recepti"
                initOwner(stage)
            }.showAndWait()
    }

    private fun askPanSize(from: PanSize): PanSize? {
        val shape = ComboBox(FXCollections.observableArrayList("pravokutni", "okrugli")).apply { value = "pravokutni" }
        val a = TextField().apply { promptText = "širina" }
        val b = TextField().apply { promptText = "dužina" }
        shape.valueProperty().addListener { _, _, v ->
            b.isVisible = v == "pravokutni"
            a.promptText = if (v == "okrugli") "promjer" else "širina"
        }
        val error = Label().apply { styleClass += "error" }
        val dialog =
            Dialog<PanSize>().apply {
                title = "Drugi pleh ili kalup"
                headerText = "Recept je za: ${from.label}"
                initOwner(stage)
                dialogPane.buttonTypes += listOf(ButtonType.OK, ButtonType.CANCEL)
                dialogPane.content =
                    GridPane().apply {
                        hgap = 8.0
                        vgap = 8.0
                        add(Label("Novi:"), 0, 0)
                        add(HBox(6.0, shape, a, b, Label("cm")).apply { alignment = Pos.CENTER_LEFT }, 1, 0)
                        add(error, 1, 1)
                    }
            }

        fun parse(): PanSize? =
            runCatching {
                val x = NumberInput.parse(a.text) ?: return null
                if (shape.value == "okrugli") PanSize.Round(x) else PanSize.Rectangle(x, NumberInput.parse(b.text) ?: return null)
            }.getOrNull()
        dialog.dialogPane.lookupButton(ButtonType.OK).addEventFilter(javafx.event.ActionEvent.ACTION) { e ->
            if (parse() == null) {
                error.text = "Upiši dimenzije u cm (npr. 25 i 35)"
                e.consume()
            }
        }
        dialog.setResultConverter { if (it == ButtonType.OK) parse() else null }
        return dialog.showAndWait().orElse(null)
    }

    private fun chooseFile(
        initialName: String,
        format: ExportFormat,
    ): File? {
        Files.createDirectories(config.exportDir)
        return FileChooser()
            .apply {
                title = "Spremi kao"
                initialDirectory = config.exportDir.toFile()
                initialFileName = initialName
                extensionFilters += FileChooser.ExtensionFilter(format.name, "*.${format.extension}")
            }.showSaveDialog(stage)
    }

    private fun setStatus(text: String) {
        status.text = text
    }

    /** Samo za provjeru izgleda: -Drecepti.snapshot=/put/slika.png spremi snimku prozora i zatvori aplikaciju. */
    private fun scheduleSnapshot(
        scene: Scene,
        file: File,
    ) {
        PauseTransition(Duration.seconds(3.0)).apply {
            setOnFinished {
                val img = scene.snapshot(null)
                val w = img.width.toInt()
                val h = img.height.toInt()
                val pixels = IntArray(w * h)
                img.pixelReader.getPixels(
                    0,
                    0,
                    w,
                    h,
                    javafx.scene.image.PixelFormat
                        .getIntArgbInstance(),
                    pixels,
                    0,
                    w,
                )
                val out = java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_ARGB)
                out.setRGB(0, 0, w, h, pixels, 0, w)
                ImageIO.write(out, "png", file)
                Platform.exit()
            }
            play()
        }
    }
}
