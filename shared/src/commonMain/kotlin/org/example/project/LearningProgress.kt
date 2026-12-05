package org.example.project

/** Local progress model. It maps directly to a future user-progress database row. */
data class LearningProgress(
    val categoryIndex: Int = 0,
    val lessonIndex: Int = 0,
    val lastLessonDay: String? = null,
    val completedCategoryTitle: String? = null,
)

/** A platform-local day key, kept for future progress history and backend sync. */
expect fun currentDayKey(): String
