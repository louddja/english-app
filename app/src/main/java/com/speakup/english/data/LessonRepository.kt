package com.speakup.english.data

import android.content.Context

/** Charge les unités : un fichier .json par unité dans app/src/main/assets/content. */
class LessonRepository(private val context: Context) {

    fun loadUnits(): List<CourseUnit> {
        val files = context.assets.list(CONTENT_DIR).orEmpty().filter { it.endsWith(".json") }
        val units = files.map { name ->
            context.assets.open("$CONTENT_DIR/$name").bufferedReader().use { CourseParser.parseUnit(it.readText()) }
        }
        return CourseParser.sort(units)
    }

    private companion object {
        const val CONTENT_DIR = "content"
    }
}
