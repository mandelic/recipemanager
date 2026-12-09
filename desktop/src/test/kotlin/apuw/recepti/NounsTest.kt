package apuw.recepti

import apuw.recepti.export.QuantityFormat
import apuw.recepti.export.TextExporter
import apuw.recepti.model.Component
import apuw.recepti.model.Ingredient
import apuw.recepti.model.Nouns
import apuw.recepti.model.PanSize
import apuw.recepti.model.Recipe
import apuw.recepti.service.Scaling
import apuw.recepti.service.ShoppingList
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class NounsTest {
    @Test
    fun `naziv se slaže s količinom`() {
        assertEquals("jaje", Nouns.inflect("jaja", 1.0))
        assertEquals("jaja", Nouns.inflect("jaje", 3.0))
        assertEquals("jaja", Nouns.inflect("jaje", 8.0))
        assertEquals("limun", Nouns.inflect("limun", 21.0))
        assertEquals("limuna", Nouns.inflect("limun", 2.0))
        assertEquals("limuna", Nouns.inflect("limun", 0.5))
        assertEquals("žumanjaka", Nouns.inflect("žumanjci", 5.0))
        assertEquals("žumanjka", Nouns.inflect("žumanjak", 12.0 - 10.0))
        assertEquals("naranči", Nouns.inflect("naranča", 11.0))
        assertEquals("Jaja", Nouns.inflect("Jaje", 4.0))
        assertEquals("jaja", Nouns.inflect("jaje", 4.0, "kom"))
    }

    @Test
    fun `ostalo ostaje kako je upisano`() {
        assertEquals("korica limuna", Nouns.inflect("korica limuna", 2.0))
        assertEquals("jabuka", Nouns.inflect("jabuka", 500.0, "g"))
        assertEquals("glatko brašno", Nouns.inflect("glatko brašno", 300.0, "g"))
        assertEquals("jaje", Nouns.inflect("jaje", null))
    }

    @Test
    fun `ispis i drugi pleh koriste pravi oblik`() {
        val r =
            Recipe(
                title = "Test",
                panSize = PanSize.Rectangle(20.0, 30.0),
                components = listOf(Component("Tijesto", listOf(Ingredient("jaje", 1.0), Ingredient("limun", 1.0, note = "veći")))),
            )
        assertEquals("1", QuantityFormat.amount(r.components[0].ingredients[0]))
        assertEquals("jaje", QuantityFormat.ingredientText(r.components[0].ingredients[0]))
        val big = Scaling.scaleToPan(r, PanSize.Rectangle(30.0, 40.0))
        val txt = TextExporter.format(big)
        assertTrue("2  jaja" in txt || Regex("""2\s+jaja""").containsMatchIn(txt), txt)
        assertTrue(Regex("""2\s+limuna, veći""").containsMatchIn(txt), txt)
    }

    @Test
    fun `popis za kupnju zbraja jaje i jaja`() {
        val a = Recipe(title = "A", components = listOf(Component("x", listOf(Ingredient("jaje", 1.0, "kom")))))
        val b = Recipe(title = "B", components = listOf(Component("x", listOf(Ingredient("jaja", 4.0)))))
        val items = ShoppingList.build(listOf(a, b))
        assertEquals(1, items.size, items.toString())
        assertEquals("jaja", items[0].name)
        assertEquals(5.0, items[0].quantity)
    }
}
