package com.esli.aurahome.util

import com.esli.aurahome.data.LauncherApp
import java.text.Normalizer
import java.util.Locale

/**
 * Small, dependency-free fuzzy matcher for app names.
 * It handles exact matches, prefixes, substrings, initials ("gp" -> Google Photos)
 * and ordered subsequences ("yt" -> YouTube).
 */
object FuzzySearch {
    private val combiningMarks = Regex("\\p{M}+")
    private val nonAlphanumeric = Regex("[^a-z0-9]+")

    private fun normalize(value: String): String {
        val decomposed = Normalizer.normalize(value.lowercase(Locale.getDefault()), Normalizer.Form.NFD)
        return combiningMarks.replace(decomposed, "")
    }

    private fun alphanumericOnly(value: String): String =
        value.filter { it in 'a'..'z' || it in '0'..'9' }

    /** Returns a positive score for a match, or -1 when the query does not match. */
    fun score(query: String, label: String): Int {
        val q = alphanumericOnly(normalize(query))
        if (q.isEmpty()) return 0

        val text = normalize(label)
        val compact = alphanumericOnly(text)
        if (compact.isEmpty()) return -1

        if (compact == q) return 1000
        if (compact.startsWith(q)) return 920 - (compact.length - q.length).coerceAtMost(60)

        val index = compact.indexOf(q)
        if (index >= 0) {
            return 860 - index * 5 - (compact.length - q.length).coerceAtMost(60)
        }

        val words = text.split(nonAlphanumeric).filter { it.isNotEmpty() }
        val initials = words.joinToString("") { it.first().toString() }
        if (initials.startsWith(q)) return 820 - (words.size - q.length).coerceAtLeast(0)

        // Ordered subsequence. Consecutive letters and word starts score higher.
        var queryIndex = 0
        var lastMatch = -2
        var consecutive = 0
        var bonus = 0

        for (i in text.indices) {
            if (queryIndex >= q.length) break
            val ch = text[i]
            if (ch == q[queryIndex]) {
                if (i == lastMatch + 1) {
                    consecutive += 1
                    bonus += 28 + consecutive * 4
                } else {
                    consecutive = 0
                    bonus += 8
                }
                if (i == 0 || !text[i - 1].isLetterOrDigit()) bonus += 22
                lastMatch = i
                queryIndex += 1
            }
        }

        if (queryIndex < q.length) return -1
        return (700 - (text.length - q.length).coerceAtMost(240) + bonus).coerceAtLeast(1)
    }

    fun filter(apps: List<LauncherApp>, query: String): List<LauncherApp> {
        if (query.isBlank()) return emptyList()
        return apps
            .mapNotNull { app ->
                val score = score(query, app.label)
                if (score >= 0) app to score else null
            }
            .sortedWith(
                compareByDescending<Pair<LauncherApp, Int>> { it.second }
                    .thenBy { it.first.label.lowercase(Locale.getDefault()) }
            )
            .map { it.first }
    }
}
