package com.speakup.english

import java.util.Locale

object AppConfig {
    /** Accent de référence (voix et reconnaissance vocale). Locale.UK pour l'anglais britannique. */
    val ACCENT: Locale = Locale.US

    /** Score de prononciation minimal (en %) pour valider un exercice oral. */
    const val SPEAK_PASS_PERCENT = 70

    const val XP_PER_EXERCISE = 10
    const val XP_PERFECT_BONUS = 5
}
