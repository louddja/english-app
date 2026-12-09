package com.speakup.english.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.speakup.english.data.CourseUnit
import com.speakup.english.data.Lesson
import com.speakup.english.data.ProgressSnapshot

@Composable
fun HomeScreen(
    units: List<CourseUnit>,
    progress: ProgressSnapshot,
    missingVoice: Boolean,
    onOpenLesson: (Lesson) -> Unit,
) {
    // Une leçon s'ouvre quand la précédente (dans l'ordre du parcours) est terminée.
    val unlocked = remember(units, progress.completedLessons) {
        val ordered = units.flatMap { it.lessons }
        ordered.filterIndexed { i, _ -> i == 0 || ordered[i - 1].id in progress.completedLessons }
            .map { it.id }
            .toSet()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Text("SpeakUp", style = MaterialTheme.typography.headlineMedium)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatChip("🔥 ${progress.streakDays} j")
                StatChip("⭐ ${progress.totalXp} XP")
                StatChip("Aujourd'hui : ${progress.todayXp} XP")
            }
            if (missingVoice) {
                Spacer(Modifier.height(12.dp))
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Text(
                        "Voix anglaise absente. Va dans Réglages › Gestion globale › Synthèse vocale " +
                            "et télécharge la voix anglaise, puis relance l'app.",
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
        }

        units.forEach { unit ->
            item(key = unit.id) {
                Spacer(Modifier.height(12.dp))
                Text("${unit.level} · ${unit.title}", style = MaterialTheme.typography.titleLarge)
                if (unit.subtitle.isNotBlank()) {
                    Text(unit.subtitle, style = MaterialTheme.typography.bodyMedium)
                }
            }
            items(unit.lessons, key = { it.id }) { lesson ->
                LessonRow(
                    lesson = lesson,
                    done = lesson.id in progress.completedLessons,
                    unlocked = lesson.id in unlocked,
                    onClick = { onOpenLesson(lesson) },
                )
            }
        }
    }
}

@Composable
private fun StatChip(text: String) {
    Surface(shape = MaterialTheme.shapes.small, color = MaterialTheme.colorScheme.secondaryContainer) {
        Text(text, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
    }
}

@Composable
private fun LessonRow(lesson: Lesson, done: Boolean, unlocked: Boolean, onClick: () -> Unit) {
    Card(onClick = onClick, enabled = unlocked, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                when {
                    done -> "✓"
                    unlocked -> "▶"
                    else -> "🔒"
                },
                style = MaterialTheme.typography.titleLarge,
            )
            Spacer(Modifier.width(16.dp))
            Column {
                Text(lesson.title, style = MaterialTheme.typography.titleMedium)
                Text("${lesson.exercises.size} exercices", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
