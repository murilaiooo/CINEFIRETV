package com.lumora

/**
 * Decides whether a source found by name is really a different film.
 *
 * Some add-ons ignore the id they are asked for and search by title alone, so opening "Matrix"
 * (1973) answers with the 1999 film. Both checks need clear evidence: an unknown year or running
 * time never rejects a source.
 */
internal object WrongTitlePolicy {
    private val YEAR = Regex("""(?<!\d)(?:19|20)\d{2}(?![\dpPiI])""")

    /** True when [label] states a year and none of them is within a year of [year]. */
    fun statesAnotherYear(label: String, title: String, year: String?): Boolean {
        val wanted = year?.take(4)?.toIntOrNull() ?: return false
        // "Blade Runner 2049" and "2012" carry a number that is not a release year.
        val inTitle = YEAR.findAll(title).map { it.value.toInt() }.toSet()
        val stated = YEAR.findAll(label).map { it.value.toInt() }.filter { it !in inTitle }.toList()
        return stated.isNotEmpty() && stated.none { kotlin.math.abs(it - wanted) <= 1 }
    }

    /** Wide enough for extended cuts, PAL speed-up and rough metadata. */
    fun lengthIsAnotherFilm(expectedMinutes: Int?, actualMs: Long): Boolean {
        val expected = expectedMinutes?.takeIf { it >= 3 } ?: return false
        if (actualMs < 60_000L) return false
        val actual = actualMs / 60_000.0
        return actual > expected * 1.6 + 10 || actual < expected * 0.5
    }
}
