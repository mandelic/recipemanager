package apuw.recepti

import apuw.recepti.export.QuantityFormat
import apuw.recepti.model.Baking
import apuw.recepti.model.Component
import apuw.recepti.model.Recipe
import apuw.recepti.service.NumberInput
import apuw.recepti.storage.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class TimeRangeTest {
    @Test
    fun `čita jedno vrijeme ili raspon`() {
        assertNull(NumberInput.parseMinutes(" "))
        assertEquals(25 to null, NumberInput.parseMinutes("25"))
        assertEquals(25 to null, NumberInput.parseMinutes("25 min"))
        assertEquals(10 to 12, NumberInput.parseMinutes("10-12"))
        assertEquals(10 to 12, NumberInput.parseMinutes("10 – 12"))
        assertEquals(10 to 12, NumberInput.parseMinutes("10 do 12 min"))
        assertEquals(10 to null, NumberInput.parseMinutes("10-10"))
        assertFailsWith<NumberFormatException> { NumberInput.parseMinutes("12-10") }
        assertFailsWith<NumberFormatException> { NumberInput.parseMinutes("desetak") }
    }

    @Test
    fun `raspon se lijepo ispisuje`() {
        assertEquals("10–12 min", QuantityFormat.minutes(10, 12))
        assertEquals("25 min", QuantityFormat.minutes(25, null))
        assertEquals("50 min – 1 h 10 min", QuantityFormat.minutes(50, 70))
        assertEquals("1–2 h", QuantityFormat.minutes(60, 120))
        assertEquals("180 °C, 10–12 min", QuantityFormat.baking(Baking(180, 10, minutesMax = 12)))
    }

    @Test
    fun `ukupno pečenje zbraja raspone`() {
        val r =
            Recipe(
                title = "Keksi",
                prepMinutes = 30,
                prepMinutesMax = 40,
                components =
                    listOf(
                        Component("Keksi", baking = Baking(180, 10, minutesMax = 12)),
                        Component("Glazura", baking = Baking(100, 5)),
                    ),
            )
        assertEquals(15, r.totalBakeMinutes)
        assertEquals(17, r.totalBakeMinutesMax)
        val facts = QuantityFormat.facts(r).toMap()
        assertEquals("30–40 min", facts["Priprema"])
        assertEquals("15–17 min", facts["Pečenje"])
    }

    @Test
    fun `raspon se sprema i čita iz JSON-a`() {
        val r =
            Recipe(
                title = "Keksi",
                prepMinutes = 30,
                prepMinutesMax = 40,
                components = listOf(Component("K", baking = Baking(minutes = 10, minutesMax = 12))),
            )
        val back = Json.mapper.readValue(Json.mapper.writeValueAsString(r), Recipe::class.java)
        assertEquals(r, back)
    }
}
