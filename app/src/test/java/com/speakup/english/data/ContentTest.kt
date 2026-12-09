package com.speakup.english.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Vérifie que chaque fichier de contenu se lit et reste cohérent (lancé aussi par la CI). */
class ContentTest {

    private val units: List<CourseUnit> by lazy {
        val dir = File("src/main/assets/content")
        assertTrue("Dossier de contenu introuvable : ${dir.absolutePath}", dir.isDirectory)
        dir.listFiles { f -> f.extension == "json" }!!.map { CourseParser.parseUnit(it.readText()) }
    }

    @Test
    fun `au moins une unite`() {
        assertTrue(units.isNotEmpty())
    }

    @Test
    fun `identifiants uniques`() {
        val ids = units.map { it.id } +
            units.flatMap { u -> u.lessons.map { it.id } } +
            units.flatMap { u -> u.lessons.flatMap { l -> l.exercises.map { it.id } } }
        assertEquals(emptySet<String>(), ids.groupBy { it }.filterValues { it.size > 1 }.keys)
    }

    @Test
    fun `niveaux connus et lecons non vides`() {
        units.forEach { unit ->
            assertTrue("Niveau inconnu : ${unit.level}", unit.level in LEVELS)
            assertTrue("Unité sans leçon : ${unit.id}", unit.lessons.isNotEmpty())
            unit.lessons.forEach { assertTrue("Leçon vide : ${it.id}", it.exercises.isNotEmpty()) }
        }
    }

    @Test
    fun `exercices coherents`() {
        units.flatMap { u -> u.lessons.flatMap { it.exercises } }.forEach { ex ->
            when (ex) {
                is ListenChoose -> {
                    assertTrue("${ex.id} : index de réponse hors limites", ex.answer in ex.choices.indices)
                    assertEquals("${ex.id} : choix en double", ex.choices.size, ex.choices.toSet().size)
                }
                is Reorder -> {
                    val words = Reorder.tokens(ex.answer).map { it.lowercase() }
                    assertTrue("${ex.id} : réponse vide", words.isNotEmpty())
                    ex.distractors.forEach {
                        assertFalse("${ex.id} : le distracteur « $it » est dans la réponse", it.lowercase() in words)
                    }
                }
                is Speak -> assertTrue("${ex.id} : texte vide", ex.text.isNotBlank())
            }
        }
    }

    @Test
    fun `reorder ignore ponctuation et casse`() {
        assertTrue(Reorder.isCorrect("I am fine, and you?", listOf("i", "am", "fine", "and", "you")))
        assertFalse(Reorder.isCorrect("I am fine, and you?", listOf("am", "I", "fine", "and", "you")))
    }
}
