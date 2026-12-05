package org.example.project

import androidx.compose.runtime.Composable

data class UserProfile(
    val name: String,
    val learningPurpose: String,
    val experienceLevel: String = "Starting from zero",
    val dailyMinutes: Int = 10,
)

data class WordSearchProgress(
    val puzzleNumber: Int = 0,
    val foundWords: Set<String> = emptySet(),
)

fun UserProfile.withGeneratedName(email: String): UserProfile {
    val localPart = email.substringBefore('@').trim()
        .replace('.', ' ')
        .replace('_', ' ')
        .replace('-', ' ')
        .trim()
    val displayName = localPart.split(' ').filter { it.isNotBlank() }.joinToString(" ") { part ->
        part.replaceFirstChar { it.uppercase() }
    }
    return copy(name = displayName.ifBlank { "Learner" })
}

interface UserProfileStore {
    fun load(): UserProfile?
    fun save(profile: UserProfile)
    fun loadLastEmail(): String
    fun saveLastEmail(email: String)
    fun loadProgress(): LearningProgress
    fun saveProgress(progress: LearningProgress)
    fun loadWordSearchProgress(ownerId: String): WordSearchProgress
    fun saveWordSearchProgress(ownerId: String, progress: WordSearchProgress)
    fun clearSession()
    fun clear()
}

@Composable
expect fun rememberUserProfileStore(): UserProfileStore
