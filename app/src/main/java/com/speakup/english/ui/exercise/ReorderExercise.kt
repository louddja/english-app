package com.speakup.english.ui.exercise

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.speakup.english.data.Reorder
import com.speakup.english.speech.Speaker

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReorderExercise(exercise: Reorder, speaker: Speaker, locked: Boolean, onResult: ExerciseResult) {
    val bank = remember(exercise.id) { (Reorder.tokens(exercise.answer) + exercise.distractors).shuffled() }
    val picked = remember(exercise.id) { mutableStateListOf<Int>() } // indices dans bank

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ExerciseTitle("Traduis en anglais")
        Text(exercise.prompt, style = MaterialTheme.typography.headlineSmall)

        FlowRow(
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            picked.forEach { index ->
                WordChip(bank[index], enabled = !locked, onClick = { picked.remove(index) })
            }
        }
        HorizontalDivider()

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            bank.forEachIndexed { index, word ->
                WordChip(
                    word,
                    enabled = !locked,
                    visible = index !in picked,
                    onClick = { picked.add(index) },
                )
            }
        }

        Spacer(Modifier.weight(1f))
        if (!locked) {
            Button(
                onClick = {
                    val ok = Reorder.isCorrect(exercise.answer, picked.map { bank[it] })
                    speaker.speak(exercise.answer)
                    onResult(ok, null, if (ok) exercise.answer else "Réponse : ${exercise.answer}")
                },
                enabled = picked.isNotEmpty(),
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Vérifier") }
        }
    }
}
