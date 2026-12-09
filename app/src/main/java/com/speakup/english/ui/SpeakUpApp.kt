package com.speakup.english.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.speakup.english.data.Lesson
import com.speakup.english.data.LessonRepository
import com.speakup.english.data.ProgressSnapshot
import com.speakup.english.data.ProgressStore
import com.speakup.english.speech.rememberSpeaker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private sealed interface Screen {
    data object Home : Screen
    data class InLesson(val lesson: Lesson) : Screen
    data class Done(val result: LessonResult) : Screen
}

data class LessonResult(val firstTryCorrect: Int, val total: Int, val xp: Int)

@Composable
fun SpeakUpApp() {
    val context = LocalContext.current
    val units = remember { LessonRepository(context).loadUnits() }
    val store = remember { ProgressStore(context.applicationContext) }
    val speaker = rememberSpeaker()
    val scope = rememberCoroutineScope()

    var screen by remember { mutableStateOf<Screen>(Screen.Home) }
    var progress by remember { mutableStateOf(ProgressSnapshot.EMPTY) }

    LaunchedEffect(screen) {
        if (screen == Screen.Home) {
            progress = withContext(Dispatchers.IO) { store.snapshot() }
        }
    }

    BackHandler(enabled = screen != Screen.Home) { screen = Screen.Home }

    Box(Modifier.fillMaxSize().safeDrawingPadding()) {
        when (val current = screen) {
            Screen.Home -> HomeScreen(
                units = units,
                progress = progress,
                missingVoice = speaker.missingVoice,
                onOpenLesson = { screen = Screen.InLesson(it) },
            )

            is Screen.InLesson -> LessonScreen(
                lesson = current.lesson,
                speaker = speaker,
                onAttempt = { exerciseId, correct, score ->
                    scope.launch(Dispatchers.IO) {
                        store.recordAttempt(current.lesson.id, exerciseId, correct, score)
                    }
                },
                onQuit = {
                    speaker.stop()
                    screen = Screen.Home
                },
                onFinished = { result ->
                    scope.launch {
                        withContext(Dispatchers.IO) { store.recordLessonDone(current.lesson.id, result.xp) }
                        screen = Screen.Done(result)
                    }
                },
            )

            is Screen.Done -> ResultScreen(result = current.result, onContinue = { screen = Screen.Home })
        }
    }
}
