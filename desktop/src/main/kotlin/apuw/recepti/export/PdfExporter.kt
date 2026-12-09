package apuw.recepti.export

import apuw.recepti.model.Category
import apuw.recepti.model.Component
import apuw.recepti.model.Recipe
import com.lowagie.text.Chunk
import com.lowagie.text.Document
import com.lowagie.text.Element
import com.lowagie.text.Font
import com.lowagie.text.PageSize
import com.lowagie.text.Paragraph
import com.lowagie.text.Phrase
import com.lowagie.text.Rectangle
import com.lowagie.text.pdf.BaseFont
import com.lowagie.text.pdf.ColumnText
import com.lowagie.text.pdf.PdfPCell
import com.lowagie.text.pdf.PdfPTable
import com.lowagie.text.pdf.PdfPageEventHelper
import com.lowagie.text.pdf.PdfWriter
import com.lowagie.text.pdf.draw.DottedLineSeparator
import java.awt.Color
import java.io.OutputStream

/**
 * Ispis recepata u PDF (A4) za fasciklu: širi lijevi rub za bušilicu,
 * svaki recept počinje na novoj stranici, u podnožju naziv recepta i broj stranice.
 */
object PdfExporter {
    private const val CM = 28.35f

    /** Prostor koji zauzme crta između dva recepta (razmak + crta + razmak). */
    private const val SEPARATOR_HEIGHT = 46f
    private val ACCENT = Color(0x8B, 0x4A, 0x2B)
    private val MUTED = Color(0x6B, 0x63, 0x5B)
    private val RULE = Color(0xD9, 0xCC, 0xBD)
    private val SHADE = Color(0xF7, 0xF1, 0xEA)

    private object Fonts {
        private fun load(file: String): BaseFont {
            val bytes =
                requireNotNull(PdfExporter::class.java.getResourceAsStream("/liberation/$file")) { "Nedostaje font $file" }
                    .use { it.readBytes() }
            return BaseFont.createFont(file, BaseFont.IDENTITY_H, BaseFont.EMBEDDED, true, bytes, null)
        }

        val serif = load("LiberationSerif-Regular.ttf")
        val serifBold = load("LiberationSerif-Bold.ttf")
        val serifItalic = load("LiberationSerif-Italic.ttf")
        val sans = load("LiberationSans-Regular.ttf")
        val sansBold = load("LiberationSans-Bold.ttf")

        val title = Font(serifBold, 24f, Font.NORMAL, ACCENT)
        val heading = Font(serifBold, 14f, Font.NORMAL, ACCENT)
        val subheading = Font(sansBold, 8.5f, Font.NORMAL, MUTED)
        val body = Font(serif, 11f)
        val bodyBold = Font(serifBold, 11f)
        val italic = Font(serifItalic, 11f, Font.NORMAL, MUTED)
        val factLabel = Font(sansBold, 8f, Font.NORMAL, MUTED)
        val factValue = Font(sans, 9.5f)
        val stepNumber = Font(sansBold, 10f, Font.NORMAL, ACCENT)
        val footer = Font(sans, 8f, Font.NORMAL, MUTED)
        val coverTitle = Font(serifBold, 34f, Font.NORMAL, ACCENT)
        val coverItem = Font(serif, 12f)
        val coverCategory = Font(sansBold, 9f, Font.NORMAL, MUTED)
    }

    fun export(
        recipe: Recipe,
        out: OutputStream,
    ) = exportAll(listOf(recipe), out, withCover = false)

    /**
     * Više recepata u jednom PDF-u. S [withCover] dobije naslovnicu s kazalom: recepti su složeni po vrsti
     * (unutar vrste abecedno) i uz svaki piše stranica na kojoj počinje.
     * S [combineShort] recept koji cijeli stane u ostatak stranice ide ispod prethodnog umjesto na novu stranicu;
     * recept se nikad ne prelama na pola zbog toga.
     */
    fun exportAll(
        recipes: List<Recipe>,
        out: OutputStream,
        withCover: Boolean = recipes.size > 1,
        coverTitle: String = "Moji recepti",
        combineShort: Boolean = false,
    ) {
        require(recipes.isNotEmpty()) { "Nema recepata za ispis" }
        val ordered = if (withCover) CollectionOrder.sort(recipes) else recipes
        val heights = if (combineShort) ordered.map(::measure) else null
        if (!withCover) {
            render(ordered, out, null, coverTitle, heights)
            return
        }
        // Prvi prolaz samo izmjeri na kojoj stranici počinje koji recept; drugi ispiše kazalo s tim brojevima.
        val pages = render(ordered, OutputStream.nullOutputStream(), List(ordered.size) { 0 }, coverTitle, heights)
        render(ordered, out, pages, coverTitle, heights)
    }

    private fun newDocument(size: Rectangle) = Document(size, 2.5f * CM, 1.8f * CM, 1.8f * CM, 2f * CM)

    /** Visina recepta u točkama, izmjerena na jednoj vrlo dugoj stranici. */
    private fun measure(r: Recipe): Float {
        val pageHeight = 30_000f
        val doc = newDocument(Rectangle(PageSize.A4.width, pageHeight))
        val writer = PdfWriter.getInstance(doc, OutputStream.nullOutputStream())
        doc.open()
        recipe(doc, writer, r, keepHeadingsWithText = false)
        val used = pageHeight - doc.topMargin() - writer.getVerticalPosition(true)
        doc.close()
        return used
    }

    /**
     * Ispiše recepte; [coverPages] (stranice za kazalo) null znači bez naslovnice; [heights] (visine recepata)
     * znači da kratki recepti dijele stranicu. Vraća početnu stranicu svakog recepta.
     */
    private fun render(
        recipes: List<Recipe>,
        out: OutputStream,
        coverPages: List<Int>?,
        coverTitle: String,
        heights: List<Float>?,
    ): List<Int> {
        val withCover = coverPages != null
        val doc = newDocument(PageSize.A4)
        val writer = PdfWriter.getInstance(doc, out)
        val footer = Footer()
        writer.pageEvent = footer
        doc.addTitle(if (recipes.size == 1) recipes.first().title else coverTitle)
        doc.addCreator("Recepti")
        doc.open()

        if (coverPages != null) {
            footer.titles = emptyList()
            cover(doc, recipes, coverPages, coverTitle)
        }

        fun room() = writer.getVerticalPosition(true) - doc.bottom()
        val starts =
            recipes.mapIndexed { i, r ->
                val height = heights?.get(i)
                if (height != null && i > 0 && height + SEPARATOR_HEIGHT <= room()) {
                    doc.add(recipeSeparator())
                    footer.titles += r.title
                } else {
                    if (i > 0 || withCover) doc.newPage()
                    footer.titles = listOf(r.title)
                }
                // Recept za koji znamo da stane do kraja stranice ne smije se prelomiti ni zbog naslova pri dnu.
                recipe(doc, writer, r, keepHeadingsWithText = height == null || height > room())
            }
        doc.close()
        return starts
    }

    /** Naslovnica s kazalom; [recipes] su već složeni po vrsti, [pages] su njihove početne stranice. */
    private fun cover(
        doc: Document,
        recipes: List<Recipe>,
        pages: List<Int>,
        title: String,
    ) {
        doc.add(Paragraph(title, Fonts.coverTitle).apply { spacingBefore = 5 * CM })
        doc.add(rule(spacingAfter = 18f))
        var category: Category? = null
        recipes.forEachIndexed { i, r ->
            if (r.category != category) {
                category = r.category
                doc.add(
                    Paragraph(r.category.label.uppercase(), Fonts.coverCategory).apply {
                        spacingBefore = 10f
                        keepTogether = true
                    },
                )
            }
            doc.add(
                Paragraph().apply {
                    indentationLeft = 10f
                    add(Chunk(r.title, Fonts.coverItem))
                    add(
                        Chunk(
                            DottedLineSeparator().apply {
                                lineColor = MUTED
                                gap = 3.5f
                                lineWidth = 0.9f
                                offset = 2.5f
                            },
                        ),
                    )
                    add(Chunk(" ${pages[i]}", Fonts.coverItem))
                },
            )
        }
    }

    /** Ispiše jedan recept i vrati stranicu na kojoj počinje. */
    private fun recipe(
        doc: Document,
        writer: PdfWriter,
        r: Recipe,
        keepHeadingsWithText: Boolean = true,
    ): Int {
        val k = keepHeadingsWithText
        doc.add(Paragraph(r.title, Fonts.title).apply { spacingAfter = 2f })
        val startPage = writer.pageNumber
        val tagline =
            listOfNotNull(
                if (r.favorite) "omiljeni" else null,
                r.rating?.let { "ocjena $it/5" },
            ).joinToString("  ·  ")
        if (tagline.isNotEmpty()) doc.add(Paragraph(tagline, Fonts.footer))
        doc.add(rule(spacingAfter = 8f))

        doc.add(factsTable(QuantityFormat.facts(r)))

        if (r.description.isNotBlank()) {
            doc.add(
                Paragraph(r.description, Fonts.italic).apply {
                    spacingBefore = 10f
                    setLeading(0f, 1.3f)
                },
            )
        }

        r.components.forEach { component(doc, writer, it, k) }

        if (r.assemblySteps.isNotEmpty()) {
            heading(doc, writer, "Slaganje i završna obrada", k)
            doc.add(stepsTable(r.assemblySteps).apply { widthPercentage = 100f })
        }
        if (r.tips.isNotBlank()) noteBox(doc, writer, "Savjeti", r.tips, k)
        if (r.storage.isNotBlank()) noteBox(doc, writer, "Čuvanje", r.storage, k)
        return startPage
    }

    private fun component(
        doc: Document,
        writer: PdfWriter,
        c: Component,
        keepHeadingsWithText: Boolean,
    ) {
        heading(doc, writer, c.name, keepHeadingsWithText)

        val left = c.ingredients.takeIf { it.isNotEmpty() }?.let { ingredientsTable(c) }
        val right = mutableListOf<Element>()
        if (c.steps.isNotEmpty()) right.add(stepsTable(c.steps))
        c.baking?.let {
            right.add(
                Paragraph().apply {
                    spacingBefore = 6f
                    add(Chunk("Pečenje: ", Fonts.bodyBold))
                    add(Chunk(QuantityFormat.baking(it), Fonts.body))
                },
            )
        }
        if (c.note.isNotBlank()) {
            right.add(Paragraph(c.note, Fonts.italic).apply { spacingBefore = 6f })
        }

        val table =
            if (left != null) {
                PdfPTable(floatArrayOf(38f, 62f)).apply {
                    addCell(
                        plainCell().apply {
                            paddingRight = 14f
                            addElement(subheading("SASTOJCI"))
                            addElement(left)
                        },
                    )
                    addCell(
                        plainCell().apply {
                            if (c.steps.isNotEmpty()) addElement(subheading("POSTUPAK"))
                            right.forEach(::addElement)
                        },
                    )
                }
            } else {
                PdfPTable(1).apply {
                    addCell(
                        plainCell().apply {
                            right.forEach(::addElement)
                        },
                    )
                }
            }
        table.widthPercentage = 100f
        table.isSplitLate = false
        doc.add(table)
    }

    private fun ingredientsTable(c: Component) =
        PdfPTable(floatArrayOf(36f, 64f)).apply {
            widthPercentage = 100f
            c.ingredients.forEach { ing ->
                addCell(
                    plainCell().apply {
                        phrase = Phrase(QuantityFormat.amount(ing).replace(' ', '\u00A0'), Fonts.bodyBold)
                        horizontalAlignment = Element.ALIGN_RIGHT
                        paddingRight = 6f
                        paddingBottom = 3f
                    },
                )
                addCell(
                    plainCell().apply {
                        phrase =
                            Phrase().apply {
                                add(Chunk(QuantityFormat.ingredientName(ing), Fonts.body))
                                if (ing.note.isNotBlank()) add(Chunk(", ${ing.note}", Fonts.italic))
                            }
                        paddingBottom = 3f
                    },
                )
            }
        }

    private fun stepsTable(steps: List<String>) =
        PdfPTable(floatArrayOf(6f, 94f)).apply {
            widthPercentage = 100f
            steps.forEachIndexed { i, s ->
                addCell(
                    plainCell().apply {
                        phrase = Phrase("${i + 1}.", Fonts.stepNumber)
                        paddingTop = 1f
                    },
                )
                addCell(
                    plainCell().apply {
                        addElement(Paragraph(s, Fonts.body).apply { setLeading(0f, 1.25f) })
                        paddingBottom = 4f
                    },
                )
            }
        }

    private fun factsTable(facts: List<Pair<String, String>>): PdfPTable {
        val cells = if (facts.size % 2 == 0) facts else facts + ("" to "")
        return PdfPTable(floatArrayOf(14f, 36f, 14f, 36f)).apply {
            widthPercentage = 100f
            cells.forEach { (label, value) ->
                addCell(shadedCell(Phrase(label.uppercase(), Fonts.factLabel)))
                addCell(shadedCell(Phrase(value, Fonts.factValue)))
            }
        }
    }

    private fun noteBox(
        doc: Document,
        writer: PdfWriter,
        title: String,
        text: String,
        keepHeadingsWithText: Boolean,
    ) {
        heading(doc, writer, title, keepHeadingsWithText)
        doc.add(
            PdfPTable(1).apply {
                widthPercentage = 100f
                addCell(
                    shadedCell(null).apply {
                        addElement(Paragraph(text, Fonts.body).apply { setLeading(0f, 1.3f) })
                        setPadding(8f)
                        paddingTop = 4f
                    },
                )
            },
        )
    }

    /** Naslov dijela; ako je pri dnu stranice, prebaci na novu da ne ostane sam. */
    private fun heading(
        doc: Document,
        writer: PdfWriter,
        text: String,
        keepWithText: Boolean = true,
    ) {
        if (keepWithText && writer.getVerticalPosition(true) - doc.bottom() < 4 * CM) doc.newPage()
        doc.add(Paragraph(text, Fonts.heading).apply { spacingBefore = 14f })
        doc.add(rule(spacingAfter = 6f))
    }

    /** Crta između dva recepta na istoj stranici. */
    private fun recipeSeparator() =
        PdfPTable(1).apply {
            widthPercentage = 100f
            setSpacingBefore(16f)
            setSpacingAfter(18f)
            addCell(
                PdfPCell().apply {
                    border = Rectangle.BOTTOM
                    borderColorBottom = ACCENT
                    borderWidthBottom = 1.2f
                    fixedHeight = 3f
                },
            )
        }

    private fun subheading(text: String) = Paragraph(text, Fonts.subheading).apply { spacingAfter = 4f }

    private fun rule(spacingAfter: Float) =
        PdfPTable(1).apply {
            widthPercentage = 100f
            setSpacingAfter(spacingAfter)
            addCell(
                PdfPCell().apply {
                    border = Rectangle.BOTTOM
                    borderColorBottom = RULE
                    borderWidthBottom = 0.8f
                    fixedHeight = 3f
                },
            )
        }

    private fun plainCell() =
        PdfPCell().apply {
            border = Rectangle.NO_BORDER
            setPadding(0f)
        }

    private fun shadedCell(phrase: Phrase?) =
        PdfPCell(phrase).apply {
            border = Rectangle.NO_BORDER
            backgroundColor = SHADE
            setPadding(5f)
            verticalAlignment = Element.ALIGN_MIDDLE
        }

    private class Footer : PdfPageEventHelper() {
        /** Recepti na ovoj stranici; nakon stranice ostaje samo zadnji (on se možda nastavlja). */
        var titles: List<String> = listOf("Recepti")

        override fun onEndPage(
            writer: PdfWriter,
            document: Document,
        ) {
            val cb = writer.directContent
            val y = document.bottom() - 0.9f * CM
            if (titles.isNotEmpty()) {
                ColumnText.showTextAligned(
                    cb,
                    Element.ALIGN_LEFT,
                    Phrase(titles.joinToString("  ·  "), Fonts.footer),
                    document.left(),
                    y,
                    0f,
                )
            }
            ColumnText.showTextAligned(cb, Element.ALIGN_RIGHT, Phrase("str. ${writer.pageNumber}", Fonts.footer), document.right(), y, 0f)
            titles = titles.takeLast(1)
        }
    }
}
