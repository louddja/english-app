package com.speakup.english.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.speakup.english.AppConfig
import com.speakup.english.data.Lesson
import com.speakup.english.data.ListenChoose
import com.speakup.english.data.Reorder
import com.speakup.english.data.Speak
import com.speakup.english.speech.Speaker
import com.speakup.english.ui.exercise.ListenChooseExercise
import com.speakup.english.ui.exercise.ReorderExercise
import com.speakup.english.ui.exercise.SpeakExercise

private data class Feedback(val correct: Boolean, val message: String?)

/**
 * Déroule les exercices d'une leçon. Un exercice raté revient une fois en fin de leçon.
 */
@Composable
fun LessonScreen(
    lesson: Lesson,
    speaker: Speaker,
    onAttempt: (exerciseId: String, correct: Boolean, score: Int?) -> Unit,
    onQuit: () -> Unit,
    onFinished: (LessonResult) -> Unit,
) {
    val queue = remember(lesson.id) { mutableStateListOf(*lesson.exercises.toTypedArray()) }
    val failed = remember(lesson.id) { mutableSetOf<String>() }
    var position by remember(lesson.id) { mutableIntStateOf(0) }
    var feedback by remember(lesson.id) { mutableStateOf<Feedback?>(null) }

    val exercise = queue[position]

    val report: (Boolean, Int?, String?) -> Unit = { correct, score, message ->
        onAttempt(exercise.id, correct, score)
        if (!correct && failed.add(exercise.id)) queue.add(exercise)
        val text = listOfNotNull(message, exercise.tip).joinToString("\n\n").ifBlank { null }
        feedback = Feedback(correct, text)
    }

    val next: () -> Unit = {
        feedback = null
        if (position + 1 < queue.size) {
            position++
        } else {
            val total = lesson.exercises.size
            val firstTry = total - failed.size
            val bonus = if (failed.isEmpty()) AppConfig.XP_PERFECT_BONUS else 0
            onFinished(LessonResult(firstTry, total, firstTry * AppConfig.XP_PER_EXERCISE + bonus))
        }
    }

    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onQuit) { Text("✕", style = MaterialTheme.typography.titleLarge) }
            LinearProgressIndicator(
                progress = { position.toFloat() / queue.size },
                modifier = Modifier.weight(1f).padding(end = 16.dp),
            )
        }

        Column(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp)) {
            key(position) {
                val locked = feedback != null
                when (exercise) {
                    is ListenChoose -> ListenChooseExercise(exercise, speaker, locked, report)
                    is Reorder -> ReorderExercise(exercise, speaker, locked, report)
                    is Speak -> SpeakExercise(exercise, speaker, locked, report)
                }
            }
        }

        feedback?.let { FeedbackBar(it, onContinue = next) }
    }
}

@Composable
private fun FeedbackBar(feedback: Feedback, onContinue: () -> Unit) {
    val container = if (feedback.correct) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.errorContainer
    }
    Surface(color = container, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                if (feedback.correct) "Bravo !" else "Pas tout à fait…",
                style = MaterialTheme.typography.titleLarge,
            )
            feedback.message?.let { Text(it) }
            Spacer(Modifier.height(4.dp))
            Button(onClick = onContinue, modifier = Modifier.fillMaxWidth()) { Text("Continuer") }
        }
    }
}

@Composable
fun ResultScreen(result: LessonResult, onContinue: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text("🎉", style = MaterialTheme.typography.displayLarge)
        Text("Leçon terminée !", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(16.dp))
        Text("+${result.xp} XP", style = MaterialTheme.typography.headlineSmall)
        Text("Réussi du premier coup : ${result.firstTryCorrect} / ${result.total}")
        Spacer(Modifier.height(32.dp))
        Button(onClick = onContinue, modifier = Modifier.fillMaxWidth()) { Text("Continuer") }
    }
}
