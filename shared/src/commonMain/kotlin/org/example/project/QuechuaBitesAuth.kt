package org.example.project

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.jan.supabase.createSupabaseClient
import io.github.jan.supabase.auth.Auth
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.user.UserInfo
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.Postgrest
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject

@Serializable
private data class RemoteProfile(
    val id: String,
    @SerialName("display_name") val displayName: String,
    @SerialName("learning_purpose") val learningPurpose: String,
    @SerialName("experience_level") val experienceLevel: String,
    @SerialName("daily_minutes") val dailyMinutes: Int,
)

@Serializable
private data class RemoteProgress(
    @SerialName("current_category_index") val categoryIndex: Int,
    @SerialName("current_lesson_index") val lessonIndex: Int,
    @SerialName("completed_category_count") val completedCategoryCount: Int,
)

sealed interface AuthResult {
    data object SignedIn : AuthResult
    data object ConfirmationRequired : AuthResult
    data class Error(val message: String) : AuthResult
}

class QuechuaBitesAuth private constructor(private val credentials: SupabaseCredentials) {
    private val client = createSupabaseClient(
        supabaseUrl = credentials.url,
        supabaseKey = credentials.publishableKey,
    ) {
        install(Auth)
        install(Postgrest)
    }

    suspend fun signUp(email: String, password: String): AuthResult = try {
        val created: UserInfo? = client.auth.signUpWith(Email) {
            this.email = email.trim()
            this.password = password
        }
        if (created?.emailConfirmedAt != null || client.auth.currentSessionOrNull() != null) {
            AuthResult.SignedIn
        } else {
            AuthResult.ConfirmationRequired
        }
    } catch (error: Exception) {
        AuthResult.Error(error.toFriendlyAuthMessage("We could not create your account."))
    }

    suspend fun signIn(email: String, password: String): AuthResult = try {
        client.auth.signInWith(Email) {
            this.email = email.trim()
            this.password = password
        }
        AuthResult.SignedIn
    } catch (error: Exception) {
        AuthResult.Error(error.toFriendlyAuthMessage("We could not sign you in."))
    }

    suspend fun signOut() = client.auth.signOut()

    fun currentUserId(): String? = client.auth.currentUserOrNull()?.id

    suspend fun syncProfile(profile: UserProfile) {
        val userId = client.auth.currentUserOrNull()?.id ?: return
        client.postgrest.from("profiles").upsert(
            RemoteProfile(
                id = userId,
                displayName = profile.name,
                learningPurpose = profile.learningPurpose,
                experienceLevel = profile.experienceLevel,
                dailyMinutes = profile.dailyMinutes,
            ),
        )
    }

    suspend fun loadProfile(): UserProfile? = client.postgrest
        .from("profiles")
        .select()
        .decodeSingleOrNull<RemoteProfile>()
        ?.let { remote ->
            UserProfile(
                name = remote.displayName,
                learningPurpose = remote.learningPurpose,
                experienceLevel = remote.experienceLevel,
                dailyMinutes = remote.dailyMinutes,
            )
        }

    suspend fun loadProgress(): LearningProgress? = client.postgrest
        .from("user_progress")
        .select()
        .decodeSingleOrNull<RemoteProgress>()
        ?.let { remote ->
            LearningProgress(
                categoryIndex = remote.categoryIndex,
                lessonIndex = remote.lessonIndex,
            )
        }

    suspend fun completeLesson(
        previousProgress: LearningProgress,
        category: VocabularyCategory,
    ): LearningProgress {
        val remote = client.postgrest.rpc(
            "complete_lesson",
            buildJsonObject {
                put("p_category_key", JsonPrimitive(category.remoteKey()))
                put("p_lesson_index", JsonPrimitive(previousProgress.lessonIndex))
                put("p_exercise_count", JsonPrimitive(category.dailyLessons[previousProgress.lessonIndex].size))
                put("p_correct_answers", JsonPrimitive(category.dailyLessons[previousProgress.lessonIndex].size))
            },
        ).decodeSingle<RemoteProgress>()
        return LearningProgress(
            categoryIndex = remote.categoryIndex,
            lessonIndex = remote.lessonIndex,
            completedCategoryTitle = if (remote.completedCategoryCount > previousProgress.categoryIndex) category.title else null,
        )
    }

    suspend fun synchronizeLocalProgress(localProgress: LearningProgress): LearningProgress {
        var remoteProgress = loadProgress() ?: return localProgress
        while (remoteProgress.isBefore(localProgress)) {
            val category = Vocabulary.categories.getOrNull(remoteProgress.categoryIndex) ?: break
            remoteProgress = completeLesson(remoteProgress, category)
        }
        return remoteProgress
    }

    companion object {
        fun create(credentials: SupabaseCredentials): QuechuaBitesAuth? =
            if (credentials.isConfigured) QuechuaBitesAuth(credentials) else null
    }
}

private fun Exception.toFriendlyAuthMessage(fallback: String): String {
    val details = message.orEmpty().lowercase()
    return when {
        "email_not_confirmed" in details -> "Please confirm your email before signing in."
        "invalid login credentials" in details -> "Email or password is incorrect."
        "user already registered" in details -> "An account already exists with this email."
        "network" in details || "timeout" in details -> "Could not connect. Check your internet and try again."
        else -> fallback
    }
}

private fun VocabularyCategory.remoteKey(): String = title.lowercase()

private fun LearningProgress.isBefore(other: LearningProgress): Boolean =
    categoryIndex < other.categoryIndex ||
        (categoryIndex == other.categoryIndex && lessonIndex < other.lessonIndex)

@Composable
fun rememberQuechuaBitesAuth(): QuechuaBitesAuth? {
    val credentials = rememberSupabaseCredentials()
    return remember(credentials) { QuechuaBitesAuth.create(credentials) }
}
