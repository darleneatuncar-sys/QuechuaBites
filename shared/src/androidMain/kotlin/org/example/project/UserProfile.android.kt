package org.example.project

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

@Composable
actual fun rememberUserProfileStore(): UserProfileStore {
    val context = LocalContext.current.applicationContext
    return remember(context) { AndroidUserProfileStore(context) }
}

private class AndroidUserProfileStore(context: Context) : UserProfileStore {
    private val preferences = context.getSharedPreferences("quechua_bites_profile", Context.MODE_PRIVATE)

    override fun load(): UserProfile? {
        val name = preferences.getString("name", null)?.trim().orEmpty()
        val purpose = preferences.getString("purpose", null)?.trim().orEmpty()
        val level = preferences.getString("level", "Starting from zero").orEmpty()
        val minutes = preferences.getInt("minutes", 10)
        return if (name.isNotEmpty() && purpose.isNotEmpty()) UserProfile(name, purpose, level, minutes) else null
    }

    override fun save(profile: UserProfile) {
        preferences.edit()
            .putString("name", profile.name)
            .putString("purpose", profile.learningPurpose)
            .putString("level", profile.experienceLevel)
            .putInt("minutes", profile.dailyMinutes)
            .apply()
    }

    override fun loadLastEmail(): String = preferences.getString("last_email", null)?.trim().orEmpty()

    override fun saveLastEmail(email: String) {
        preferences.edit().putString("last_email", email.trim()).apply()
    }

    override fun loadProgress(): LearningProgress = LearningProgress(
        categoryIndex = preferences.getInt("category_index", 0),
        lessonIndex = preferences.getInt("lesson_index", 0),
        lastLessonDay = preferences.getString("last_lesson_day", null),
        completedCategoryTitle = preferences.getString("completed_category_title", null),
    )

    override fun saveProgress(progress: LearningProgress) {
        preferences.edit()
            .putInt("category_index", progress.categoryIndex)
            .putInt("lesson_index", progress.lessonIndex)
            .putString("last_lesson_day", progress.lastLessonDay)
            .putString("completed_category_title", progress.completedCategoryTitle)
            .apply()
    }

    override fun loadWordSearchProgress(): WordSearchProgress = WordSearchProgress(
        puzzleNumber = preferences.getInt("word_search_puzzle_number", 0),
        foundWords = preferences.getStringSet("word_search_found_words", emptySet()).orEmpty(),
    )

    override fun saveWordSearchProgress(progress: WordSearchProgress) {
        preferences.edit()
            .putInt("word_search_puzzle_number", progress.puzzleNumber)
            .putStringSet("word_search_found_words", progress.foundWords)
            .apply()
    }

    override fun clear() {
        preferences.edit().clear().apply()
    }
}
