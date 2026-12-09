package com.speakup.english.speech

import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Compare mot à mot la phrase attendue à ce que la reconnaissance vocale a entendu
 * (distance de Levenshtein sur les mots).
 *
 * Limite connue : le moteur de reconnaissance « corrige » vers des mots plausibles.
 * Le score mesure donc surtout si on te comprend, pas la finesse de l'accent.
 */
object PronunciationScorer {

    enum class WordStatus { GOOD, CLOSE, MISSED }

    data class WordResult(val word: String, val status: WordStatus)

    data class Score(val percent: Int, val words: List<WordResult>, val heard: String)

    private val CONTRACTIONS = mapOf(
        "i'm" to "i am", "you're" to "you are", "he's" to "he is", "she's" to "she is",
        "it's" to "it is", "we're" to "we are", "they're" to "they are", "what's" to "what is",
        "where's" to "where is", "that's" to "that is", "there's" to "there is",
        "don't" to "do not", "doesn't" to "does not", "didn't" to "did not",
        "isn't" to "is not", "aren't" to "are not", "can't" to "cannot", "won't" to "will not",
        "i've" to "i have", "i'll" to "i will", "i'd" to "i would", "let's" to "let us",
    )

    private val NUMBERS = listOf(
        "zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten",
        "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen", "seventeen",
        "eighteen", "nineteen", "twenty",
    ).withIndex().associate { (i, word) -> i.toString() to word }

    /** Garde la meilleure des transcriptions proposées par le moteur. */
    fun best(expected: String, alternatives: List<String>): Score =
        alternatives.map { score(expected, it) }.maxByOrNull { it.percent } ?: score(expected, "")

    fun score(expected: String, heard: String): Score {
        val display = expected.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        val expectedWords = mutableListOf<String>()
        val owner = mutableListOf<Int>() // index du mot affiché pour chaque mot normalisé
        display.forEachIndexed { i, word ->
            normalize(word).forEach {
                expectedWords += it
                owner += i
            }
        }
        val heardWords = normalize(heard)
        val statuses = align(expectedWords, heardWords)

        val results = display.mapIndexed { i, word ->
            val parts = statuses.filterIndexed { k, _ -> owner[k] == i }
            WordResult(word, parts.maxByOrNull { it.ordinal } ?: WordStatus.GOOD)
        }
        val percent = if (expectedWords.isEmpty()) 0 else {
            val points = statuses.sumOf {
                when (it) {
                    WordStatus.GOOD -> 1.0
                    WordStatus.CLOSE -> 0.5
                    WordStatus.MISSED -> 0.0
                }
            }
            (points / expectedWords.size * 100).roundToInt()
        }
        return Score(percent, results, heard)
    }

    /** Minuscules, sans ponctuation, contractions développées, chiffres écrits en lettres. */
    fun normalize(text: String): List<String> =
        text.lowercase()
            .replace('’', '\'')
            .replace('-', ' ')
            .split(Regex("\\s+"))
            .map { token -> token.trim { !it.isLetterOrDigit() } }
            .filter { it.isNotEmpty() }
            .flatMap { word ->
                CONTRACTIONS[word]?.split(" ") ?: NUMBERS[word]?.let { listOf(it) } ?: listOf(word)
            }

    /** Statut de chaque mot attendu après alignement avec les mots entendus. */
    private fun align(expected: List<String>, heard: List<String>): List<WordStatus> {
        val n = expected.size
        val m = heard.size
        val dp = Array(n + 1) { IntArray(m + 1) }
        for (i in 0..n) dp[i][0] = i
        for (j in 0..m) dp[0][j] = j
        for (i in 1..n) {
            for (j in 1..m) {
                val sub = if (expected[i - 1] == heard[j - 1]) 0 else 1
                dp[i][j] = minOf(dp[i - 1][j - 1] + sub, dp[i - 1][j] + 1, dp[i][j - 1] + 1)
            }
        }

        val statuses = MutableList(n) { WordStatus.MISSED }
        var i = n
        var j = m
        while (i > 0) {
            val sub = if (j > 0 && expected[i - 1] == heard[j - 1]) 0 else 1
            when {
                j > 0 && dp[i][j] == dp[i - 1][j - 1] + sub -> {
                    statuses[i - 1] = when {
                        sub == 0 -> WordStatus.GOOD
                        similarity(expected[i - 1], heard[j - 1]) >= 0.5 -> WordStatus.CLOSE
                        else -> WordStatus.MISSED
                    }
                    i--
                    j--
                }
                dp[i][j] == dp[i - 1][j] + 1 -> {
                    statuses[i - 1] = WordStatus.MISSED
                    i--
                }
                else -> j--
            }
        }
        return statuses
    }

    /** 1.0 = identiques ; basé sur la distance de Levenshtein entre lettres. */
    fun similarity(a: String, b: String): Double {
        val longest = max(a.length, b.length)
        if (longest == 0) return 1.0
        val prev = IntArray(b.length + 1) { it }
        val curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = minOf(prev[j - 1] + cost, prev[j] + 1, curr[j - 1] + 1)
            }
            curr.copyInto(prev)
        }
        return 1.0 - prev[b.length].toDouble() / longest
    }
}
