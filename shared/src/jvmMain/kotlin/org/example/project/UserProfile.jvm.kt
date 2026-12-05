package org.example.project

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import java.util.prefs.Preferences

@Composable
actual fun rememberUserProfileStore(): UserProfileStore = remember { JvmUserProfileStore() }

private class JvmUserProfileStore : UserProfileStore {
    private val preferences = Preferences.userRoot().node("org/example/project/quechua-bites")

    override fun load(): UserProfile? {
        val name = preferences.get("name", "").trim()
        val purpose = preferences.get("purpose", "").trim()
        val level = preferences.get("level", "Starting from zero")
        val minutes = preferences.getInt("minutes", 10)
        return if (name.isNotEmpty() && purpose.isNotEmpty()) UserProfile(name, purpose, level, minutes) else null
    }

    override fun save(profile: UserProfile) {
        preferences.put("name", profile.name)
        preferences.put("purpose", profile.learningPurpose)
        preferences.put("level", profile.experienceLevel)
        preferences.putInt("minutes", profile.dailyMinutes)
    }

    override fun loadLastEmail(): String = preferences.get("last_email", "").trim()

    override fun saveLastEmail(email: String) {
        preferences.put("last_email", email.trim())
    }

    override fun loadProgress(): LearningProgress = LearningProgress(
        categoryIndex = preferences.getInt("category_index", 0),
        lessonIndex = preferences.getInt("lesson_index", 0),
        lastLessonDay = preferences.get("last_lesson_day", "").ifBlank { null },
        completedCategoryTitle = preferences.get("completed_category_title", "").ifBlank { null },
    )

    override fun saveProgress(progress: LearningProgress) {
        preferences.putInt("category_index", progress.categoryIndex)
        preferences.putInt("lesson_index", progress.lessonIndex)
        preferences.put("last_lesson_day", progress.lastLessonDay ?: "")
        preferences.put("completed_category_title", progress.completedCategoryTitle ?: "")
    }

    override fun loadWordSearchProgress(ownerId: String): WordSearchProgress = WordSearchProgress(
        puzzleNumber = preferences.getInt(wordSearchKey(ownerId, "puzzle_number"), 0),
        foundWords = preferences.get(wordSearchKey(ownerId, "found_words"), "")
            .split('\n')
            .filter { it.isNotBlank() }
            .toSet(),
    )

    override fun saveWordSearchProgress(ownerId: String, progress: WordSearchProgress) {
        preferences.putInt(wordSearchKey(ownerId, "puzzle_number"), progress.puzzleNumber)
        preferences.put(wordSearchKey(ownerId, "found_words"), progress.foundWords.joinToString("\n"))
    }

    override fun clearSession() {
        listOf("name", "purpose", "level", "minutes", "last_email", "category_index", "lesson_index", "last_lesson_day", "completed_category_title")
            .forEach(preferences::remove)
    }

    override fun clear() {
        preferences.clear()
    }

    private fun wordSearchKey(ownerId: String, field: String) = "word_search_${ownerId}_$field"
}
