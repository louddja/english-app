package com.speakup.english.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class ProgressSnapshot(
    val completedLessons: Set<String>,
    val totalXp: Int,
    val todayXp: Int,
    val streakDays: Int,
) {
    companion object {
        val EMPTY = ProgressSnapshot(emptySet(), 0, 0, 0)
    }
}

/**
 * Progression stockée en SQLite sur le téléphone (une seule personne : pas de table utilisateur).
 * À appeler hors du thread principal.
 */
class ProgressStore(context: Context) : SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE attempt (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                lesson_id TEXT NOT NULL,
                exercise_id TEXT NOT NULL,
                correct INTEGER NOT NULL,
                score INTEGER,
                created_at INTEGER NOT NULL
            )""",
        )
        db.execSQL(
            """CREATE TABLE lesson_done (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                lesson_id TEXT NOT NULL,
                xp INTEGER NOT NULL,
                completed_at INTEGER NOT NULL
            )""",
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Les migrations futures iront ici : ne jamais supprimer les tables (perte de progression).
    }

    fun recordAttempt(lessonId: String, exerciseId: String, correct: Boolean, score: Int?) {
        val values = ContentValues().apply {
            put("lesson_id", lessonId)
            put("exercise_id", exerciseId)
            put("correct", if (correct) 1 else 0)
            if (score != null) put("score", score) else putNull("score")
            put("created_at", System.currentTimeMillis())
        }
        writableDatabase.insert("attempt", null, values)
    }

    fun recordLessonDone(lessonId: String, xp: Int) {
        val values = ContentValues().apply {
            put("lesson_id", lessonId)
            put("xp", xp)
            put("completed_at", System.currentTimeMillis())
        }
        writableDatabase.insert("lesson_done", null, values)
    }

    fun snapshot(zone: ZoneId = ZoneId.systemDefault()): ProgressSnapshot {
        val today = LocalDate.now(zone)
        val completed = mutableSetOf<String>()
        val activeDays = mutableSetOf<LocalDate>()
        var totalXp = 0
        var todayXp = 0
        readableDatabase.rawQuery("SELECT lesson_id, xp, completed_at FROM lesson_done", null).use { c ->
            while (c.moveToNext()) {
                completed += c.getString(0)
                val xp = c.getInt(1)
                val day = Instant.ofEpochMilli(c.getLong(2)).atZone(zone).toLocalDate()
                activeDays += day
                totalXp += xp
                if (day == today) todayXp += xp
            }
        }
        return ProgressSnapshot(completed, totalXp, todayXp, computeStreak(activeDays, today))
    }

    companion object {
        private const val DB_NAME = "progress.db"
        private const val DB_VERSION = 1

        /**
         * Nombre de jours consécutifs avec au moins une leçon terminée.
         * La série reste active si la dernière leçon date d'hier (on a encore la journée pour la prolonger).
         */
        fun computeStreak(activeDays: Set<LocalDate>, today: LocalDate): Int {
            var day = if (today in activeDays) today else today.minusDays(1)
            var streak = 0
            while (day in activeDays) {
                streak++
                day = day.minusDays(1)
            }
            return streak
        }
    }
}
