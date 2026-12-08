package app.aligulacandroid.domain

import java.text.NumberFormat
import java.util.Locale

/** Small formatting helpers shared by the screens; pure Kotlin so they're unit-tested. */
object Display {
    /** ISO 3166 alpha-2 code to its flag emoji; null for missing or non-alphabetic codes. */
    fun flag(countryCode: String?): String? {
        val code = countryCode?.trim()?.uppercase(Locale.ROOT) ?: return null
        if (code.length != 2 || !code.all { it in 'A'..'Z' }) return null
        return code.map { String(Character.toChars(REGIONAL_INDICATOR_A + (it - 'A'))) }.joinToString("")
    }

    /** "+6", "−4" (true minus sign), "±0". */
    fun signed(value: Int): String = when {
        value > 0 -> "+$value"
        value < 0 -> "−${-value}"
        else -> "±0"
    }

    fun raceName(race: String): String = when (race) {
        "P" -> "Protoss"
        "T" -> "Terran"
        "Z" -> "Zerg"
        "R" -> "Random"
        "S" -> "Race switcher"
        else -> race
    }

    /** 0.6243 → "62.4%". */
    fun percent(probability: Double): String = String.format(Locale.US, "%.1f%%", probability * 100)

    fun usd(amount: Long): String = "$" + NumberFormat.getIntegerInstance(Locale.US).format(amount)

    private const val REGIONAL_INDICATOR_A = 0x1F1E6
}
