package org.example.project

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

actual fun currentDayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
