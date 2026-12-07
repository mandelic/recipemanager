package apuw.recepti.model

import com.fasterxml.jackson.annotation.JsonIgnore
import com.fasterxml.jackson.annotation.JsonSubTypes
import com.fasterxml.jackson.annotation.JsonTypeInfo
import kotlin.math.PI

/** Veličina pleha ili kalupa – koristi se za preračunavanje količina na drugi pleh. */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "oblik")
@JsonSubTypes(
    JsonSubTypes.Type(value = PanSize.Rectangle::class, name = "pravokutni"),
    JsonSubTypes.Type(value = PanSize.Round::class, name = "okrugli"),
)
sealed interface PanSize {
    @get:JsonIgnore
    val areaCm2: Double

    @get:JsonIgnore
    val label: String

    /** Samo dimenzije, npr. "30 × 40 cm" ili "Ø 26 cm". */
    @get:JsonIgnore
    val dimensions: String

    data class Rectangle(
        val widthCm: Double,
        val lengthCm: Double,
    ) : PanSize {
        init {
            require(widthCm > 0 && lengthCm > 0) { "Dimenzije pleha moraju biti veće od 0" }
        }

        override val areaCm2 get() = widthCm * lengthCm
        override val dimensions get() = "${fmt(widthCm)} × ${fmt(lengthCm)} cm"
        override val label get() = "pleh $dimensions"
    }

    data class Round(
        val diameterCm: Double,
    ) : PanSize {
        init {
            require(diameterCm > 0) { "Promjer kalupa mora biti veći od 0" }
        }

        override val areaCm2 get() = PI * (diameterCm / 2) * (diameterCm / 2)
        override val dimensions get() = "Ø ${fmt(diameterCm)} cm"
        override val label get() = "okrugli kalup $dimensions"
    }

    companion object {
        private fun fmt(d: Double) = if (d % 1.0 == 0.0) d.toLong().toString() else d.toString().replace('.', ',')
    }
}
