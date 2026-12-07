package apuw.recepti

import apuw.recepti.service.NumberInput
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class NumberInputTest {
    @Test
    fun `čita brojeve kako ih ljudi upisuju`() {
        assertNull(NumberInput.parse("  "))
        assertEquals(2.5, NumberInput.parse("2,5"))
        assertEquals(2.5, NumberInput.parse("2.5"))
        assertEquals(0.5, NumberInput.parse("½"))
        assertEquals(1.5, NumberInput.parse("1½"))
        assertEquals(0.5, NumberInput.parse("1/2"))
        assertEquals(1.75, NumberInput.parse("1 3/4"))
    }

    @Test
    fun `neispravan unos baca grešku`() {
        assertFailsWith<NumberFormatException> { NumberInput.parse("malo") }
        assertFailsWith<NumberFormatException> { NumberInput.parse("1/0") }
    }
}
