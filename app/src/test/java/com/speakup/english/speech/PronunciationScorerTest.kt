package com.speakup.english.speech

import com.speakup.english.speech.PronunciationScorer.WordStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class PronunciationScorerTest {

    @Test
    fun `identique a la ponctuation et la casse pres`() {
        val score = PronunciationScorer.score("Hello, my name is Anna.", "hello my name is anna")
        assertEquals(100, score.percent)
        assertEquals(List(5) { WordStatus.GOOD }, score.words.map { it.status })
    }

    @Test
    fun `contractions equivalentes`() {
        assertEquals(100, PronunciationScorer.score("I'm fine.", "I am fine").percent)
        assertEquals(100, PronunciationScorer.score("I am fine.", "I'm fine").percent)
    }

    @Test
    fun `chiffres et nombres en lettres equivalents`() {
        assertEquals(100, PronunciationScorer.score("Number three.", "number 3").percent)
    }

    @Test
    fun `mot oublie compte comme rate`() {
        val score = PronunciationScorer.score("Nice to meet you.", "nice meet you")
        assertEquals(75, score.percent)
        assertEquals(WordStatus.MISSED, score.words[1].status)
    }

    @Test
    fun `mot proche compte a moitie`() {
        val score = PronunciationScorer.score("Thank you.", "tank you")
        assertEquals(WordStatus.CLOSE, score.words[0].status)
        assertEquals(75, score.percent)
    }

    @Test
    fun `rien entendu donne zero`() {
        assertEquals(0, PronunciationScorer.score("Hello!", "").percent)
    }

    @Test
    fun `garde la meilleure alternative`() {
        val best = PronunciationScorer.best("Thank you.", listOf("sank you", "thank you", "tank"))
        assertEquals(100, best.percent)
    }

    @Test
    fun `mots en trop ne penalisent pas les mots attendus`() {
        assertEquals(100, PronunciationScorer.score("Hello!", "oh hello there").percent)
    }
}
