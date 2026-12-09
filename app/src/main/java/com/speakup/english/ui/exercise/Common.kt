package com.speakup.english.ui.exercise

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.speakup.english.speech.Speaker

/** Résultat d'un exercice : réussi ?, score éventuel (prononciation), message à afficher. */
typealias ExerciseResult = (correct: Boolean, score: Int?, message: String?) -> Unit

@Composable
fun ExerciseTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 12.dp))
}

@Composable
fun ListenButtons(speaker: Speaker, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = { speaker.speak(text) }, enabled = speaker.ready) { Text("🔊 Écouter") }
        OutlinedButton(onClick = { speaker.speak(text, slow = true) }, enabled = speaker.ready) { Text("🐢 Lentement") }
    }
}

@Composable
fun WordChip(text: String, enabled: Boolean, onClick: () -> Unit, visible: Boolean = true) {
    Surface(
        onClick = onClick,
        enabled = enabled && visible,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = if (visible) 1f else 0.3f)),
        color = if (visible) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Text(
            text,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            color = if (visible) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.surfaceVariant,
        )
    }
}
