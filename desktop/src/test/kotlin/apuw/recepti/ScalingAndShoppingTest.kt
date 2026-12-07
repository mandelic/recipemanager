package apuw.recepti

import apuw.recepti.model.Component
import apuw.recepti.model.Ingredient
import apuw.recepti.model.PanSize
import apuw.recepti.model.Recipe
import apuw.recepti.service.SampleRecipes
import apuw.recepti.service.Scaling
import apuw.recepti.service.ShoppingList
import kotlin.test.Test
import kotlin.test.assertEquals

class ScalingAndShoppingTest {
    @Test
    fun `faktor pleha računa se po površini`() {
        assertEquals(0.5, Scaling.factor(PanSize.Rectangle(30.0, 40.0), PanSize.Rectangle(20.0, 30.0)), 1e-9)
        assertEquals(4.0, Scaling.factor(PanSize.Round(13.0), PanSize.Round(26.0)), 1e-9)
    }

    @Test
    fun `preračunavanje na manji pleh zaokružuje razumno`() {
        val small = Scaling.scaleToPan(SampleRecipes.cupavci, PanSize.Rectangle(20.0, 30.0))
        val biskvit = small.components[0].ingredients.associate { it.name to it.quantity }
        assertEquals(2.0, biskvit["jaja"])
        assertEquals(125.0, biskvit["šećer"])
        assertEquals(1.25, biskvit["mlijeko"])
        assertEquals(0.5, biskvit["prašak za pecivo"])
        assertEquals(PanSize.Rectangle(20.0, 30.0), small.panSize)
        assertEquals("oko 48 kocki × 0,5", small.yield)
        assertEquals(SampleRecipes.cupavci.components[0].baking, small.components[0].baking)
    }

    @Test
    fun `popis za kupnju zbraja i pretvara jedinice`() {
        val extra =
            Recipe(
                title = "Test",
                components =
                    listOf(
                        Component(
                            "x",
                            listOf(Ingredient("Šećer", 1.0, "kg"), Ingredient("Mlijeko", 5.0, "dl"), Ingredient("sol", null, "prstohvat")),
                        ),
                    ),
            )
        val items = ShoppingList.build(listOf(SampleRecipes.cupavci, extra)).associateBy { it.name.lowercase() }

        // 250 g + 200 g + 1 kg = 1,45 kg
        assertEquals(1.45, items.getValue("šećer").quantity!!, 1e-9)
        assertEquals("kg", items.getValue("šećer").unit)
        // 2,5 dl + 5 dl + 5 dl = 1,25 l
        assertEquals(1.25, items.getValue("mlijeko").quantity!!, 1e-9)
        assertEquals("l", items.getValue("mlijeko").unit)
        assertEquals(null, items.getValue("sol").quantity)
        assertEquals(listOf("Čupavci", "Test"), items.getValue("šećer").usedIn)
    }
}
