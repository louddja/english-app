package com.speakup.english.speech

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.speakup.english.AppConfig

/** Reconnaissance vocale d'Android (SpeechRecognizer). À utiliser depuis le thread principal. */
class SpeechListener(private val context: Context) {

    val available: Boolean = SpeechRecognizer.isRecognitionAvailable(context)

    var listening by mutableStateOf(false)
        private set

    private var recognizer: SpeechRecognizer? = null

    fun start(onResult: (List<String>) -> Unit, onError: (String) -> Unit) {
        if (!available) {
            onError("Reconnaissance vocale indisponible sur cet appareil.")
            return
        }
        destroy()
        val rec = SpeechRecognizer.createSpeechRecognizer(context)
        recognizer = rec
        rec.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                listening = true
            }

            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {} // on reste « occupé » jusqu'au résultat

            override fun onError(error: Int) {
                listening = false
                onError(messageFor(error))
            }

            override fun onResults(results: Bundle?) {
                listening = false
                onResult(results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty())
            }

            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, AppConfig.ACCENT.toLanguageTag())
            .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
            .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
        listening = true
        rec.startListening(intent)
    }

    fun destroy() {
        recognizer?.destroy()
        recognizer = null
        listening = false
    }

    private fun messageFor(error: Int): String = when (error) {
        SpeechRecognizer.ERROR_NO_MATCH -> "Je n'ai pas compris. Réessaie en articulant."
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Je n'ai rien entendu. Appuie puis parle."
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Autorise le micro dans les réglages de l'app."
        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
            "Pas de reconnaissance hors ligne : installe le pack anglais ou active internet."
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "Le micro est occupé, réessaie dans un instant."
        ERROR_LANGUAGE_NOT_SUPPORTED, ERROR_LANGUAGE_UNAVAILABLE ->
            "Langue anglaise indisponible : télécharge le pack de reconnaissance vocale anglais."
        else -> "Erreur de reconnaissance vocale ($error). Réessaie."
    }

    private companion object {
        // Constantes ajoutées en API 31 ; valeurs reprises ici pour rester compatible minSdk 26.
        const val ERROR_LANGUAGE_NOT_SUPPORTED = 12
        const val ERROR_LANGUAGE_UNAVAILABLE = 13
    }
}

@Composable
fun rememberSpeechListener(): SpeechListener {
    val context = LocalContext.current
    val listener = remember { SpeechListener(context) }
    DisposableEffect(listener) {
        onDispose { listener.destroy() }
    }
    return listener
}
