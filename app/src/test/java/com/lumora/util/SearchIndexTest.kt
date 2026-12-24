// Copyright (c) 2026 Lumora (LumoraPlayer). Original authorship retained.
package com.lumora.util

import com.lumora.model.Channel
import com.lumora.model.ContentShelf
import com.lumora.model.MediaType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/** Issue #33: indexed instant search keeps every match, ranks exact titles first. */
class SearchIndexTest {
    private fun ch(name: String, type: MediaType, id: String = name, provider: String? = "p") =
        Channel(id = id, name = name, url = "", mediaType = type, sourceProviderId = provider)

    @Test fun foldsCaseAndAccentsOnceForEveryScript() {
        assertEquals("pokemon", searchKey("Pokémon"))
        assertEquals("acao e aventura", searchKey("AÇÃO e Aventura"))
        assertEquals("sao paulo", searchKey("São Paulo"))
        // Arabic: diacritics (harakat) are combining marks and fold away.
        assertEquals(searchKey("مسلسل"), searchKey("مُسَلْسَل"))
        assertEquals("abc 123", searchKey("ABC 123"))
    }

    @Test fun exactSeriesTitleRanksAboveSpinOffsAndLookAlikes() {
        val series = listOf(
            ch("El Camino: A Breaking Bad Movie", MediaType.MOVIE),
            ch("Breaking Bad: Original Minisodes", MediaType.SERIES),
            ch("Breaking Badly", MediaType.SERIES),
            ch("Breaking Bad (2008)", MediaType.SERIES),
            ch("Better Call Saul", MediaType.SERIES),
        )
        val result = searchCatalog(emptyList(), series.filter { it.mediaType == MediaType.MOVIE },
            series.filter { it.mediaType == MediaType.SERIES }, emptyList(), emptyList(), null,
            "breaking bad", SearchKeyCache())
        assertEquals("Breaking Bad (2008)", result.first().name)
        assertEquals(4, result.size)
        assertEquals("El Camino: A Breaking Bad Movie", result.last().name)
    }

    @Test fun filtersAndCountsStayConsistentAndNothingIsDropped() {
        val live = List(300) { ch("Paramount Channel $it", MediaType.LIVE, id = "l$it") }
        val films = List(500) { ch("Paramount Film $it", MediaType.MOVIE, id = "f$it") }
        val series = List(200) { ch("Paramount Series $it", MediaType.SERIES, id = "s$it") }
        val pluginFilms = listOf(ContentShelf("Addon", List(50) { ch("Paramount Addon $it", MediaType.MOVIE, id = "a$it") }))
        val cache = SearchKeyCache()
        fun count(filter: MediaType?) =
            searchCatalog(live, films, series, pluginFilms, emptyList(), filter, "PARAMOUNT", cache).size
        assertEquals(300, count(MediaType.LIVE))
        assertEquals(550, count(MediaType.MOVIE))
        assertEquals(200, count(MediaType.SERIES))
        assertEquals(count(MediaType.LIVE) + count(MediaType.MOVIE) + count(MediaType.SERIES), count(null))
    }

    @Test fun sameIdFromTwoProvidersStaysTwoResultsButExactDuplicatesCollapse() {
        val a = ch("Dune", MediaType.MOVIE, id = "1", provider = "a")
        val b = ch("Dune", MediaType.MOVIE, id = "1", provider = "b")
        val result = searchCatalog(emptyList(), listOf(a, b, a), emptyList(), emptyList(), emptyList(),
            MediaType.MOVIE, "dune", SearchKeyCache())
        assertEquals(listOf(a, b), result)
    }

    @Test fun matchesTheOldSubstringSemanticsPlusAccentFolding() {
        val films = listOf("Matrix", "The Matrix Reloaded", "Animatrix", "Mãtrix Brasil", "Other")
            .mapIndexed { i, n -> ch(n, MediaType.MOVIE, id = "$i") }
        val names = searchCatalog(emptyList(), films, emptyList(), emptyList(), emptyList(), null, "matrix", SearchKeyCache())
            .map { it.name }
        assertEquals(listOf("Matrix", "Mãtrix Brasil", "The Matrix Reloaded", "Animatrix"), names)
    }

    @Test fun keysAreBuiltOncePerCatalogSnapshot() {
        val cache = SearchKeyCache()
        val films = List(1000) { ch("Film $it", MediaType.MOVIE, id = "$it") }
        val first = cache.keysFor(films)
        assertSame(first, cache.keysFor(films))
        val refreshed = films.toList()
        assertTrue(first !== cache.keysFor(refreshed))
    }

    /** Not a pass/fail gate: prints per-keystroke cost on a 120k-title catalog for the issue log. */
    @Test fun perKeystrokeCostOnALargeCatalog() {
        val words = listOf("amor", "casa", "noite", "star", "dark", "lost", "paramount", "globo", "matrix", "senna")
        val live = List(20_000) { ch("Canal ${words[it % 10]} $it HD", MediaType.LIVE, id = "l$it") }
        val films = List(60_000) { ch("Filme ${words[(it * 7) % 10]} Ação $it (20${it % 25 + 10})", MediaType.MOVIE, id = "f$it") }
        val series = List(40_000) { ch("Série ${words[(it * 3) % 10]} $it", MediaType.SERIES, id = "s$it") }
        val cache = SearchKeyCache()
        val queries = listOf("p", "pa", "par", "para", "param", "paramo", "paramou", "paramoun", "paramount", "a", "ac", "aca")
        // The previous pipeline, faithfully: lower-case every title per keystroke, dedupe by
        // catalog identity, then sort with the regex-based rank and a lower-cased name.
        fun oldPipeline(q: String): Int {
            val lower = q.lowercase()
            val boundary = Regex("\b" + Regex.escape(lower))
            val ranked = ArrayList<Pair<Channel, String>>()
            val seen = HashSet<Any>()
            for (c in sequenceOf(live, films, series).flatten()) {
                val name = c.name.lowercase()
                if (name.contains(lower) && seen.add(c.id + c.sourceProviderId)) ranked.add(c to name)
            }
            fun rank(n: String) = when { n == lower -> 0; n.startsWith(lower) -> 1; boundary.containsMatchIn(n) -> 2; else -> 3 }
            ranked.sortWith(compareBy({ rank(it.second) }, { it.second }))
            return ranked.size
        }
        fun time(block: (String) -> Unit): List<Double> {
            repeat(2) { queries.forEach(block) } // JIT warm-up
            return queries.map { q -> val t = System.nanoTime(); block(q); (System.nanoTime() - t) / 1e6 }.sorted()
        }
        val newTimes = time { searchCatalog(live, films, series, emptyList(), emptyList(), null, it, cache) }
        val oldTimes = time { oldPipeline(it) }
        println("ISSUE33 keystroke ms new p50=%.1f p95=%.1f | old pipeline p50=%.1f p95=%.1f".format(
            newTimes[newTimes.size / 2], newTimes[(newTimes.size * 95) / 100], oldTimes[oldTimes.size / 2], oldTimes[(oldTimes.size * 95) / 100]))
    }

    @Test fun punctuationAndSpacesDoNotHideATitle() {
        org.junit.Assert.assertTrue(looselyContains(searchKey("Homem-Aranha: Sem Volta"), "homemaranha"))
        org.junit.Assert.assertTrue(looselyContains(searchKey("CazéTV"), "cazetv"))
        org.junit.Assert.assertTrue(looselyContains(searchKey("Caze TV HD"), "cazetv"))
        org.junit.Assert.assertFalse(looselyContains("batman", "bam"))
        org.junit.Assert.assertFalse(looselyContains("a b", "ab"))
    }

    @Test fun anUndatedCardTakesTheYearInsteadOfAppearingTwice() {
        fun show(id: String, year: String?) = com.lumora.model.Channel(id = id, name = "Seinfeld", url = "",
            mediaType = com.lumora.model.MediaType.SERIES, year = year)
        val merged = mergeTmdbSearchTitles(listOf(show("addon", null)), listOf(show("a", "1989"), show("b", "2020")), null)
        org.junit.Assert.assertEquals(listOf("addon" to "1989", "b" to "2020"), merged.map { it.id to it.year })
    }

    @Test fun theBetterKnownTitleStaysAheadOfAnAlphabeticalNeighbour() {
        val found = listOf("Pulp Fiction: Tempo de Violência", "Pulp Fiction Art", "Fiction Pulp Fiction", "Pulp Fiction")
        assertEquals(listOf("Pulp Fiction", "Pulp Fiction: Tempo de Violência", "Pulp Fiction Art", "Fiction Pulp Fiction"),
            rankSearchResults(found.map { ch(it, MediaType.MOVIE) }, "pulp fiction").map { it.name })
    }

    @Test fun undatedTwinCardsAreDroppedButProviderCopiesStay() {
        fun entry(id: String, year: String?, url: String = "") = com.lumora.model.Channel(id = id, name = "Breaking Bad",
            url = url, mediaType = com.lumora.model.MediaType.SERIES, year = year)
        val kept = dropUndatedTwins(listOf(entry("stremio-catalog:a", "2008"), entry("stremio-catalog:b", null),
            entry("77", null, "https://example.invalid/x")))
        org.junit.Assert.assertEquals(listOf("stremio-catalog:a", "77"), kept.map { it.id })
    }
}
