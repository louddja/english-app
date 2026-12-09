package com.speakup.english.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** Niveaux du CECRL, dans l'ordre du parcours. */
val LEVELS = listOf("A0", "A1", "A2", "B1", "B2", "C1")

/** Une unité thématique (un fichier JSON dans assets/content). */
@Serializable
data class CourseUnit(
    val id: String,
    val level: String,
    val title: String,
    val subtitle: String = "",
    val lessons: List<Lesson>,
)

@Serializable
data class Lesson(
    val id: String,
    val title: String,
    val exercises: List<Exercise>,
)

/** Le champ JSON "type" choisit la sous-classe. */
@Serializable
sealed interface Exercise {
    val id: String

    /** Astuce affichée après la réponse (pièges typiques des francophones). */
    val tip: String?
}

/** Écouter une phrase anglaise et choisir la bonne traduction. */
@Serializable
@SerialName("listen_choose")
data class ListenChoose(
    override val id: String,
    val audio: String,
    val choices: List<String>,
    val answer: Int,
    override val tip: String? = null,
) : Exercise

/** Traduire du français vers l'anglais en remettant les mots dans l'ordre. */
@Serializable
@SerialName("reorder")
data class Reorder(
    override val id: String,
    val prompt: String,
    val answer: String,
    val distractors: List<String> = emptyList(),
    override val tip: String? = null,
) : Exercise {
    companion object {
        private val PUNCTUATION = ".,!?;:\"".toSet()

        /** Mots à reconstituer, sans la ponctuation. */
        fun tokens(sentence: String): List<String> =
            sentence.trim().split(Regex("\\s+"))
                .map { word -> word.trim { it in PUNCTUATION } }
                .filter { it.isNotEmpty() }

        fun isCorrect(expected: String, attempt: List<String>): Boolean =
            tokens(expected).map { it.lowercase() } == attempt.map { it.lowercase() }
    }
}

/** Répéter une phrase à voix haute ; la reconnaissance vocale sert à noter. */
@Serializable
@SerialName("speak")
data class Speak(
    override val id: String,
    val text: String,
    val translation: String,
    override val tip: String? = null,
) : Exercise

object CourseParser {
    private val json = Json { ignoreUnknownKeys = true }

    fun parseUnit(text: String): CourseUnit = json.decodeFromString(CourseUnit.serializer(), text)

    /** Trie les unités par niveau CECRL puis par identifiant. */
    fun sort(units: List<CourseUnit>): List<CourseUnit> =
        units.sortedWith(compareBy({ LEVELS.indexOf(it.level) }, { it.id }))
}
