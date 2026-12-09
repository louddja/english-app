package com.speakup.english.ui.exercise

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.speakup.english.AppConfig
import com.speakup.english.data.Speak
import com.speakup.english.speech.PronunciationScorer
import com.speakup.english.speech.PronunciationScorer.WordStatus
import com.speakup.english.speech.Speaker
import com.speakup.english.speech.rememberSpeechListener
import com.speakup.english.ui.theme.Close
import com.speakup.english.ui.theme.Good
import com.speakup.english.ui.theme.Missed

@Composable
fun SpeakExercise(exercise: Speak, speaker: Speaker, locked: Boolean, onResult: ExerciseResult) {
    val context = LocalContext.current
    val listener = rememberSpeechListener()
    var score by remember(exercise.id) { mutableStateOf<PronunciationScorer.Score?>(null) }
    var error by remember(exercise.id) { mutableStateOf<String?>(null) }
    var tries by remember(exercise.id) { mutableIntStateOf(0) }
    var permissionDenied by remember { mutableStateOf(false) }

    LaunchedEffect(exercise.id, speaker.ready) {
        speaker.speak(exercise.text)
    }

    val listen: () -> Unit = {
        error = null
        speaker.stop() // éviter que le micro capte la voix de synthèse
        listener.start(
            onResult = { alternatives ->
                val result = PronunciationScorer.best(exercise.text, alternatives)
                score = result
                tries++
                if (result.percent >= AppConfig.SPEAK_PASS_PERCENT) {
                    onResult(true, result.percent, "Prononciation : ${result.percent} %")
                }
            },
            onError = { error = it },
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        permissionDenied = !granted
        if (granted) listen()
    }

    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        ExerciseTitle("Répète à voix haute")

        val current = score
        Text(
            text = if (current == null) {
                buildAnnotatedString { append(exercise.text) }
            } else {
                buildAnnotatedString {
                    current.words.forEachIndexed { i, word ->
                        if (i > 0) append(" ")
                        val color = when (word.status) {
                            WordStatus.GOOD -> Good
                            WordStatus.CLOSE -> Close
                            WordStatus.MISSED -> Missed
                        }
                        withStyle(SpanStyle(color = color)) { append(word.word) }
                    }
                }
            },
            style = MaterialTheme.typography.headlineSmall,
        )
        Text(exercise.translation, style = MaterialTheme.typography.bodyLarge)
        ListenButtons(speaker, exercise.text)

        current?.let {
            Text("Score : ${it.percent} %", style = MaterialTheme.typography.titleMedium)
            if (it.heard.isNotBlank()) Text("Entendu : « ${it.heard} »", style = MaterialTheme.typography.bodySmall)
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        if (permissionDenied) {
            Text("Le micro est nécessaire pour cet exercice.", color = MaterialTheme.colorScheme.error)
        }
        if (!listener.available) {
            Text("Reconnaissance vocale indisponible sur cet appareil.", color = MaterialTheme.colorScheme.error)
        }

        Spacer(Modifier.weight(1f))
        if (!locked) {
            Button(
                onClick = {
                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                        PackageManager.PERMISSION_GRANTED
                    if (granted) listen() else permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                },
                enabled = listener.available && !listener.listening,
                modifier = Modifier.fillMaxWidth().height(56.dp),
            ) { Text(if (listener.listening) "J'écoute…" else "🎤 Parler") }

            if (tries >= 2 || !listener.available || permissionDenied) {
                TextButton(
                    onClick = { onResult(false, score?.percent, "On y reviendra : « ${exercise.text} »") },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Passer pour l'instant") }
            }
        }
    }
}
