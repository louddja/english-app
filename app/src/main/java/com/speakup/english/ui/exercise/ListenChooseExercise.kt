package com.speakup.english.ui.exercise

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.speakup.english.data.ListenChoose
import com.speakup.english.speech.Speaker

@Composable
fun ListenChooseExercise(exercise: ListenChoose, speaker: Speaker, locked: Boolean, onResult: ExerciseResult) {
    var selected by remember(exercise.id) { mutableStateOf<Int?>(null) }

    LaunchedEffect(exercise.id, speaker.ready) {
        speaker.speak(exercise.audio)
    }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        ExerciseTitle("Écoute et choisis la bonne traduction")
        ListenButtons(speaker, exercise.audio)
        if (locked) {
            Text("« ${exercise.audio} »", style = MaterialTheme.typography.titleMedium)
        }
        Spacer(Modifier.height(8.dp))

        exercise.choices.forEachIndexed { index, choice ->
            val isSelected = selected == index
            OutlinedCard(
                onClick = { selected = index },
                enabled = !locked,
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(
                    if (isSelected) 2.dp else 1.dp,
                    if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                ),
            ) {
                Text(choice, modifier = Modifier.padding(16.dp), style = MaterialTheme.typography.bodyLarge)
            }
        }

        Spacer(Modifier.weight(1f))
        if (!locked) {
            Button(
                onClick = {
                    val ok = selected == exercise.answer
                    onResult(ok, null, if (ok) null else "Réponse : ${exercise.choices[exercise.answer]}")
                },
                enabled = selected != null,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Vérifier") }
        }
    }
}
