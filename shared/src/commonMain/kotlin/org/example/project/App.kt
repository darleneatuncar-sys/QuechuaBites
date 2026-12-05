package org.example.project

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.painterResource
import quechuabites.shared.generated.resources.Res
import quechuabites.shared.generated.resources.quechuabites_hero
import quechuabites.shared.generated.resources.quechuabites_welcome_hero
import quechuabites.shared.generated.resources.word_search_illustration
import kotlinx.coroutines.launch

private enum class LearningScreen { Home, Lesson, WordSearch, Account }

@Composable
fun App() {
    val profileStore = rememberUserProfileStore()
    val auth = rememberQuechuaBitesAuth()
    val appScope = rememberCoroutineScope()
    var profile by remember { mutableStateOf(profileStore.load()) }
    var progress by remember { mutableStateOf(profileStore.loadProgress()) }
    var learningScreen by remember { mutableStateOf(LearningScreen.Home) }
    var pendingProfile by remember { mutableStateOf<UserProfile?>(null) }
    var accountNotice by remember { mutableStateOf<String?>(null) }
    var replayCategoryIndex by remember { mutableStateOf<Int?>(null) }

    fun saveCompletedLesson(nextProgress: LearningProgress) {
        val previousProgress = progress
        profileStore.saveProgress(nextProgress)
        progress = nextProgress
        learningScreen = LearningScreen.Home
        val category = Vocabulary.categories.getOrNull(previousProgress.categoryIndex) ?: return
        appScope.launch {
            runCatching { auth?.completeLesson(previousProgress, category) }
                .getOrNull()
                ?.let { remoteProgress ->
                    profileStore.saveProgress(remoteProgress)
                    progress = remoteProgress
                }
        }
    }

    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Color(0xFF325C46),
            background = Color(0xFFFAF7EF),
            surface = Color(0xFFFFFCF6),
            surfaceVariant = Color(0xFFE9F0E8),
            outline = Color(0xFF9AA99C),
        ),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useDesktopLayout = maxWidth >= 720.dp
                val lessonProgress = replayCategoryIndex?.let { LearningProgress(categoryIndex = it) } ?: progress
                val isReplay = replayCategoryIndex != null
                val wordSearchOwnerId = auth?.currentUserId() ?: profileStore.loadLastEmail().ifBlank { profile?.name ?: "local" }
                if (learningScreen == LearningScreen.Account) {
                    AccountScreen(
                        useDesktopLayout = useDesktopLayout,
                        auth = auth,
                        activeProfile = profile,
                        newProfile = pendingProfile,
                        suggestedEmail = profileStore.loadLastEmail(),
                        onBack = { learningScreen = LearningScreen.Home },
                        onRememberEmail = { email -> profileStore.saveLastEmail(email) },
                        onAccountCreated = { createdProfile ->
                            profileStore.save(createdProfile)
                            profile = createdProfile
                            progress = LearningProgress()
                            profileStore.saveProgress(progress)
                            pendingProfile = null
                        },
                        onSignedIn = { accountProfile ->
                            appScope.launch {
                                val localProfile = accountProfile ?: profile ?: auth?.loadProfile()
                                if (localProfile != null) {
                                    profileStore.save(localProfile)
                                    profile = localProfile
                                    val localProgress = progress
                                    runCatching {
                                        auth?.syncProfile(localProfile)
                                        auth?.synchronizeLocalProgress(localProgress)
                                    }.getOrNull()?.let { remoteProgress ->
                                        profileStore.saveProgress(remoteProgress)
                                        progress = remoteProgress
                                    }
                                }
                                pendingProfile = null
                                accountNotice = if (accountProfile != null) {
                                    "Account created · You are signed in as ${localProfile?.name ?: accountProfile.name}."
                                } else {
                                    "Signed in as ${localProfile?.name ?: "your account"}."
                                }
                                learningScreen = LearningScreen.Home
                            }
                        },
                        onSignOut = {
                            appScope.launch {
                                runCatching { auth?.signOut() }
                                profileStore.clearSession()
                                profile = null
                                pendingProfile = null
                                progress = LearningProgress()
                                accountNotice = null
                                learningScreen = LearningScreen.Account
                            }
                        },
                    )
                } else if (profile == null) {
                    Onboarding(
                        useDesktopLayout = useDesktopLayout,
                        onComplete = { newProfile ->
                            pendingProfile = newProfile
                            learningScreen = LearningScreen.Account
                        },
                        onSignIn = { learningScreen = LearningScreen.Account },
                    )
                } else if (learningScreen == LearningScreen.WordSearch) {
                    WordSearchGame(
                        useDesktopLayout = useDesktopLayout,
                        profileStore = profileStore,
                        ownerId = wordSearchOwnerId,
                        onBackToHome = { learningScreen = LearningScreen.Home },
                    )
                } else if (learningScreen == LearningScreen.Home) {
                    LearningHome(
                        profile = profile!!,
                        progress = progress,
                        useDesktopLayout = useDesktopLayout,
                        accountNotice = accountNotice,
                        onStartLesson = { replayCategoryIndex = null; learningScreen = LearningScreen.Lesson },
                        onReplayCategory = { categoryIndex -> replayCategoryIndex = categoryIndex; learningScreen = LearningScreen.Lesson },
                        onOpenGame = { learningScreen = LearningScreen.WordSearch },
                        onOpenAccount = { learningScreen = LearningScreen.Account },
                        onDismissAccountNotice = { accountNotice = null },
                        onStartOver = {
                            profileStore.clear()
                            profile = null
                        },
                    )
                } else if (useDesktopLayout) {
                    DesktopLesson(
                        profile = profile!!,
                        progress = lessonProgress,
                        isReplay = isReplay,
                        onCompleteLesson = { nextProgress ->
                            if (isReplay) { replayCategoryIndex = null; learningScreen = LearningScreen.Home }
                            else saveCompletedLesson(nextProgress)
                        },
                        onOpenGame = { learningScreen = LearningScreen.WordSearch },
                        onGoHome = { learningScreen = LearningScreen.Home },
                        onStartOver = {
                            profileStore.clear()
                            profile = null
                        },
                    )
                } else {
                    Lesson(
                        profile = profile!!,
                        progress = lessonProgress,
                        isReplay = isReplay,
                        onCompleteLesson = { nextProgress ->
                            if (isReplay) { replayCategoryIndex = null; learningScreen = LearningScreen.Home }
                            else saveCompletedLesson(nextProgress)
                        },
                        onOpenGame = { learningScreen = LearningScreen.WordSearch },
                        onGoHome = { learningScreen = LearningScreen.Home },
                        onStartOver = {
                            profileStore.clear()
                            profile = null
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun Onboarding(
    useDesktopLayout: Boolean,
    onComplete: (UserProfile) -> Unit,
    onSignIn: () -> Unit,
) {
    if (useDesktopLayout) {
        DesktopOnboarding(onComplete, onSignIn)
    } else {
        MobileOnboarding(onComplete, onSignIn)
    }
}

@Composable
private fun AccountScreen(
    useDesktopLayout: Boolean,
    auth: QuechuaBitesAuth?,
    activeProfile: UserProfile?,
    newProfile: UserProfile?,
    suggestedEmail: String,
    onBack: () -> Unit,
    onRememberEmail: (String) -> Unit,
    onAccountCreated: (UserProfile) -> Unit,
    onSignedIn: (UserProfile?) -> Unit,
    onSignOut: () -> Unit,
) {
    if (activeProfile != null) {
        AccountProfileScreen(
            profile = activeProfile,
            useDesktopLayout = useDesktopLayout,
            onBack = onBack,
            onSignOut = onSignOut,
        )
        return
    }
    val scope = rememberCoroutineScope()
    var isCreatingAccount by remember(newProfile) { mutableStateOf(newProfile != null) }
    var email by remember(suggestedEmail) { mutableStateOf(suggestedEmail) }
    var password by remember { mutableStateOf("") }
    var isSubmitting by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<AuthResult?>(null) }

    val title = if (isCreatingAccount) "Create your account" else "Welcome back"
    val subtitle = if (isCreatingAccount) {
        "Save your learning path across devices."
    } else {
        "Sign in to keep your Quechua progress together."
    }
    val submit: () -> Unit = {
        scope.launch {
            isSubmitting = true
            result = if (auth == null) {
                AuthResult.Error("Supabase is not configured on this device.")
            } else if (isCreatingAccount) {
                auth.signUp(email, password)
            } else {
                auth.signIn(email, password)
            }
            isSubmitting = false
            if (result !is AuthResult.Error) onRememberEmail(email.trim())
            val createdProfile = newProfile?.withGeneratedName(email)
            if ((result == AuthResult.ConfirmationRequired || result == AuthResult.SignedIn) && createdProfile != null) {
                onAccountCreated(createdProfile)
            }
            if (result == AuthResult.SignedIn) onSignedIn(createdProfile)
        }
        Unit
    }

    val form: @Composable ColumnScope.() -> Unit = {
        Text(title, color = Color(0xFF195537), style = MaterialTheme.typography.headlineSmall)
        Text(subtitle, color = Color(0xFF446052), style = MaterialTheme.typography.bodySmall)
        OutlinedTextField(
            value = email,
            onValueChange = { email = it; result = null },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Email") },
            placeholder = { Text("you@example.com") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
        )
        OutlinedTextField(
            value = password,
            onValueChange = { password = it; result = null },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Password") },
            placeholder = { Text("Enter your password") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
            supportingText = { if (isCreatingAccount) Text("Use at least 6 characters.") },
        )
        result?.let { authResult ->
            val success = authResult !is AuthResult.Error
            Surface(
                color = if (success) Color(0xFFE4F0E7) else Color(0xFFFFEEE8),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text(
                    text = when (authResult) {
                        AuthResult.SignedIn -> "Signed in successfully."
                        AuthResult.ConfirmationRequired -> "Account created. Check your email to confirm it."
                        is AuthResult.Error -> authResult.message
                    },
                    modifier = Modifier.padding(12.dp),
                    color = if (success) Color(0xFF195537) else Color(0xFF9A3329),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        Button(
            onClick = submit,
            enabled = !isSubmitting && email.contains("@") && password.length >= 6,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
            shape = RoundedCornerShape(12.dp),
        ) { Text(if (isSubmitting) "Please wait…" else if (isCreatingAccount) "Create account  →" else "Sign in  →") }
        TextButton(
            onClick = { isCreatingAccount = !isCreatingAccount; result = null },
            modifier = Modifier.align(Alignment.CenterHorizontally),
        ) { Text(if (isCreatingAccount) "I already have an account" else "Create an account") }
    }

    Column(
        modifier = Modifier.safeContentPadding().fillMaxSize().padding(
            horizontal = if (useDesktopLayout) 70.dp else 20.dp,
            vertical = if (useDesktopLayout) 32.dp else 18.dp,
        ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.widthIn(max = 980.dp).fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Image(
                    painter = painterResource(Res.drawable.quechuabites_hero),
                    contentDescription = null,
                    modifier = Modifier.size(38.dp),
                    contentScale = ContentScale.Fit,
                )
                Text("QuechuaBites", color = Color(0xFF195537), style = MaterialTheme.typography.titleMedium)
            }
            OutlinedButton(onClick = onBack, shape = RoundedCornerShape(20.dp)) { Text("← Back to path") }
        }
        Spacer(Modifier.weight(1f))
        Card(
            modifier = Modifier.widthIn(max = 980.dp).fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFCF6)),
            border = BorderStroke(1.dp, Color(0xFFB7DBC1)),
        ) {
            if (useDesktopLayout) {
                Row(modifier = Modifier.heightIn(min = 340.dp)) {
                    Surface(
                        modifier = Modifier.weight(0.45f).fillMaxHeight(),
                        color = Color(0xFFE6F3E9),
                    ) {
                        Column(
                            modifier = Modifier.padding(32.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(color = Color(0xFFFFF3D1), shape = RoundedCornerShape(16.dp)) {
                                Text("Allillanchu!", modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp), color = Color(0xFF5E4800), style = MaterialTheme.typography.labelSmall)
                            }
                            Text("Learn Quechua, one bite at a time.", color = Color(0xFF195537), style = MaterialTheme.typography.titleLarge)
                            Text("Pick up right where you left off on your daily learning path.", color = Color(0xFF446052), style = MaterialTheme.typography.bodySmall)
                            Spacer(Modifier.weight(1f))
                            Image(
                                painter = painterResource(Res.drawable.quechuabites_welcome_hero),
                                contentDescription = "QuechuaBites llama in the Andes",
                                modifier = Modifier.fillMaxWidth().height(145.dp),
                                contentScale = ContentScale.Fit,
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(0.55f).padding(34.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        content = form,
                    )
                }
            } else {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = form,
                )
            }
        }
        Spacer(Modifier.weight(1f))
    }
}

@Composable
private fun AccountProfileScreen(
    profile: UserProfile,
    useDesktopLayout: Boolean,
    onBack: () -> Unit,
    onSignOut: () -> Unit,
) {
    Column(
        modifier = Modifier
            .safeContentPadding()
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                horizontal = if (useDesktopLayout) 70.dp else 20.dp,
                vertical = if (useDesktopLayout) 42.dp else 24.dp,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = if (useDesktopLayout) Arrangement.Center else Arrangement.Top,
    ) {
        Card(
            modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFCF6)),
            border = BorderStroke(1.dp, Color(0xFFB7DBC1)),
        ) {
            Column(
                modifier = Modifier.padding(if (useDesktopLayout) 34.dp else 24.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Image(
                    painter = painterResource(Res.drawable.quechuabites_hero),
                    contentDescription = null,
                    modifier = Modifier.size(88.dp),
                    contentScale = ContentScale.Fit,
                )
                Text("Hi, ${profile.name}", color = Color(0xFF195537), style = MaterialTheme.typography.headlineSmall)
                Text("Your QuechuaBites account is ready.", color = Color(0xFF446052), style = MaterialTheme.typography.bodyMedium)
                Surface(color = Color(0xFFE4F0E7), shape = RoundedCornerShape(12.dp)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Learning goal", color = Color(0xFF195537), style = MaterialTheme.typography.labelLarge)
                        Text(profile.learningPurpose, color = Color(0xFF173D2D))
                        Text("${profile.dailyMinutes} minutes a day · ${profile.experienceLevel}", color = Color(0xFF446052), style = MaterialTheme.typography.bodySmall)
                    }
                }
                Button(onClick = onBack, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) { Text("Back to learning path") }
                OutlinedButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) { Text("Sign out") }
            }
        }
    }
}

@Composable
private fun MobileOnboarding(onComplete: (UserProfile) -> Unit, onSignIn: () -> Unit) {
    var step by remember { mutableStateOf(0) }
    var purpose by remember { mutableStateOf("Connect with my roots") }
    var level by remember { mutableStateOf("Starting from zero") }
    var minutes by remember { mutableStateOf(10) }

    when (step) {
        0 -> WelcomeScreen(onStart = { step = 1 }, onSignIn = onSignIn)
        1 -> MobileQuestionScreen(
            step = 1,
            title = "What brings you to Quechua?",
            subtitle = "Choose what feels most like you.",
            selected = purpose,
            options = listOf(
                "Connect with my roots" to "Get closer to my family and history.",
                "Travel and discover" to "Meet people and explore more.",
                "Learn something new" to "Explore another language and culture.",
                "Use it in daily life" to "For work, study, or community.",
            ),
            onSelect = { purpose = it },
            onBack = { step = 0 },
            onContinue = { step = 2 },
        )
        2 -> MobileQuestionScreen(
            step = 2,
            title = "How much Quechua do you know today?",
            subtitle = "There is no wrong answer.",
            selected = level,
            options = listOf(
                "Starting from zero" to "I want to say my first words.",
                "I know a few words" to "I understand greetings and familiar phrases.",
                "I can hold a little conversation" to "I want to keep moving forward.",
            ),
            onSelect = { level = it },
            onBack = { step = 1 },
            onContinue = { step = 3 },
        )
        3 -> MobileTimeScreen(
            selectedMinutes = minutes,
            onSelect = { minutes = it },
            onBack = { step = 2 },
            onContinue = { onComplete(UserProfile("Learner", purpose, level, minutes)) },
        )
    }
}

@Composable
private fun MobileQuestionScreen(
    step: Int,
    title: String,
    subtitle: String,
    selected: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit,
    onBack: () -> Unit,
    onContinue: () -> Unit,
) {
    MobileOnboardingShell(step, onBack, onContinue) {
        Text(title, color = Color(0xFF173D2D), style = MaterialTheme.typography.headlineSmall)
        Text(subtitle, color = Color(0xFF446052), style = MaterialTheme.typography.bodySmall)
        options.forEachIndexed { index, option ->
            DesktopChoiceCard(
                number = index + 1,
                title = option.first,
                description = option.second,
                selected = selected == option.first,
                modifier = Modifier.fillMaxWidth(),
                onClick = { onSelect(option.first) },
            )
        }
    }
}

@Composable
private fun MobileTimeScreen(
    selectedMinutes: Int,
    onSelect: (Int) -> Unit,
    onBack: () -> Unit,
    onContinue: () -> Unit,
) {
    MobileOnboardingShell(3, onBack, onContinue, continueLabel = "Create account") {
        Text("A little each day. A strong start.", color = Color(0xFF173D2D), style = MaterialTheme.typography.headlineSmall)
        Text("How much time would you like to spend?", color = Color(0xFF446052), style = MaterialTheme.typography.bodySmall)
        listOf(5, 10, 15, 20).forEach { value ->
            val selected = selectedMinutes == value
            OutlinedButton(
                onClick = { onSelect(value) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 58.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) Color(0xFF326247) else Color(0xFFD7DDD5)),
                colors = ButtonDefaults.outlinedButtonColors(containerColor = if (selected) Color(0xFFE5F0E5) else Color(0xFFFFFCF6)),
            ) {
                Text("$value min/day", color = Color(0xFF173D2D), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun MobileOnboardingShell(
    step: Int,
    onBack: () -> Unit,
    onContinue: () -> Unit,
    continueLabel: String = "Continue",
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = Modifier.safeContentPadding().fillMaxSize().padding(horizontal = 24.dp, vertical = 20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("QuechuaBites", color = Color(0xFF1E5B40), style = MaterialTheme.typography.titleMedium)
        Text("YOUR PATH · $step OF 3", color = Color(0xFF446052), style = MaterialTheme.typography.labelSmall)
        LinearProgressIndicator(progress = { step / 3f }, modifier = Modifier.fillMaxWidth(), color = Color(0xFF326247), trackColor = Color(0xFFE3E9E1))
        Column(
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            content = content,
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("← Back") }
            Button(onClick = onContinue, modifier = Modifier.widthIn(min = 130.dp)) { Text(continueLabel) }
        }
    }
}

@Composable
private fun DesktopOnboarding(onComplete: (UserProfile) -> Unit, onSignIn: () -> Unit) {
    var step by remember { mutableStateOf(0) }
    var purpose by remember { mutableStateOf("Connect with my roots") }
    var level by remember { mutableStateOf("Starting from zero") }
    var minutes by remember { mutableStateOf(10) }

    when (step) {
        0 -> DesktopWelcomeScreen(onStart = { step = 1 }, onSignIn = onSignIn)
        1 -> DesktopQuestionScreen(
            step = 1,
            title = "What brings you to Quechua?",
            subtitle = "Choose what feels most like you.",
            selected = purpose,
            options = listOf(
                "Connect with my roots" to "Get closer to my family and history.",
                "Travel and discover" to "Meet people and explore more.",
                "Learn something new" to "Explore another language and culture.",
                "Use it in daily life" to "For work, study, or community.",
            ),
            columns = 2,
            onSelect = { purpose = it },
            onBack = { step = 0 },
            onContinue = { step = 2 },
        )
        2 -> DesktopQuestionScreen(
            step = 2,
            title = "How much Quechua do you know today?",
            subtitle = "There is no wrong answer.",
            selected = level,
            options = listOf(
                "Starting from zero" to "I want to say my first words.",
                "I know a few words" to "I understand greetings and familiar phrases.",
                "I can hold a little conversation" to "I want to keep moving forward.",
            ),
            columns = 1,
            onSelect = { level = it },
            onBack = { step = 1 },
            onContinue = { step = 3 },
        )
        3 -> DesktopTimeScreen(
            selectedMinutes = minutes,
            onSelect = { minutes = it },
            onBack = { step = 2 },
            onContinue = { onComplete(UserProfile("Learner", purpose, level, minutes)) },
        )
    }
}

@Composable
private fun DesktopQuestionScreen(
    step: Int,
    title: String,
    subtitle: String,
    selected: String,
    options: List<Pair<String, String>>,
    columns: Int,
    onSelect: (String) -> Unit,
    onBack: () -> Unit,
    onContinue: () -> Unit,
) {
    DesktopOnboardingShell(step = step, onBack = onBack, onContinue = onContinue) {
        Text(title, color = Color(0xFF173D2D), style = MaterialTheme.typography.headlineMedium)
        Text(subtitle, color = Color(0xFF446052), style = MaterialTheme.typography.bodyMedium)
        if (columns == 2) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                options.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        row.forEachIndexed { index, option ->
                            DesktopChoiceCard(
                                number = options.indexOf(option) + 1,
                                title = option.first,
                                description = option.second,
                                selected = selected == option.first,
                                modifier = Modifier.weight(1f),
                                onClick = { onSelect(option.first) },
                            )
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                options.forEachIndexed { index, option ->
                    DesktopChoiceCard(
                        number = index + 1,
                        title = option.first,
                        description = option.second,
                        selected = selected == option.first,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onSelect(option.first) },
                    )
                }
            }
        }
    }
}

@Composable
private fun DesktopTimeScreen(
    selectedMinutes: Int,
    onSelect: (Int) -> Unit,
    onBack: () -> Unit,
    onContinue: () -> Unit,
) {
    DesktopOnboardingShell(step = 3, onBack = onBack, onContinue = onContinue, continueLabel = "Create account") {
        Text("A little each day. A strong start.", color = Color(0xFF173D2D), style = MaterialTheme.typography.headlineMedium)
        Text("How much time would you like to spend?", color = Color(0xFF446052), style = MaterialTheme.typography.bodyMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf(5, 10, 15, 20).forEach { value ->
                val isSelected = selectedMinutes == value
                OutlinedButton(
                    onClick = { onSelect(value) },
                    modifier = Modifier.weight(1f).height(126.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) Color(0xFF326247) else Color(0xFFD7DDD5),
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = if (isSelected) Color(0xFFE5F0E5) else Color(0xFFFFFCF6)),
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("$value", fontSize = 30.sp, color = Color(0xFF326247))
                        Text("MIN / DAY", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

@Composable
private fun DesktopOnboardingShell(
    step: Int,
    onBack: () -> Unit,
    onContinue: () -> Unit,
    continueLabel: String = "Continue",
    content: @Composable ColumnScope.() -> Unit,
) {
    Row(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.width(350.dp).fillMaxHeight().padding(52.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Text("YOUR PATH", color = Color(0xFF446052), style = MaterialTheme.typography.labelSmall)
            Text("A path made for you.", color = Color(0xFF173D2D), style = MaterialTheme.typography.headlineSmall)
            listOf("Your motivation", "Your level", "Your daily goal").forEachIndexed { index, label ->
                Text("${if (index < step) "●" else "○"}  $label", color = if (index == step - 1) Color(0xFF1E5B40) else Color(0xFF446052))
            }
            Spacer(Modifier.weight(1f))
            Image(
                painter = painterResource(Res.drawable.quechuabites_hero),
                contentDescription = null,
                modifier = Modifier.fillMaxWidth().height(150.dp),
                contentScale = ContentScale.Fit,
            )
            Text("Every word is a new connection.", color = Color(0xFF446052), style = MaterialTheme.typography.bodySmall)
        }
        Column(
            modifier = Modifier.weight(1f).fillMaxHeight().padding(horizontal = 56.dp, vertical = 52.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("YOUR PATH · $step OF 3", color = Color(0xFF446052), style = MaterialTheme.typography.labelSmall)
            LinearProgressIndicator(progress = { step / 3f }, modifier = Modifier.fillMaxWidth(), color = Color(0xFF326247), trackColor = Color(0xFFE3E9E1))
            Spacer(Modifier.height(4.dp))
            content()
            Spacer(Modifier.weight(1f))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onBack) { Text("← Back") }
                Button(onClick = onContinue, modifier = Modifier.widthIn(min = 190.dp)) { Text(continueLabel) }
            }
        }
    }
}

@Composable
private fun DesktopChoiceCard(
    number: Int,
    title: String,
    description: String,
    selected: Boolean,
    modifier: Modifier,
    onClick: () -> Unit,
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 100.dp),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = if (selected) 2.dp else 1.dp,
            color = if (selected) Color(0xFF326247) else Color(0xFFD7DDD5),
        ),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = if (selected) Color(0xFFE5F0E5) else Color(0xFFFFFCF6)),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text("${number.toString().padStart(2, '0')}", color = Color(0xFF446052), style = MaterialTheme.typography.labelSmall)
            Text(title, color = Color(0xFF173D2D), style = MaterialTheme.typography.titleSmall)
            Text(description, color = Color(0xFF446052), style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun DesktopWelcomeScreen(onStart: () -> Unit, onSignIn: () -> Unit) {
    Column(
        modifier = Modifier
            .safeContentPadding()
            .fillMaxSize()
            .padding(horizontal = 54.dp, vertical = 22.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("QuechuaBites", color = Color(0xFF1E5B40), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.width(42.dp))
            Text("CHANKA QUECHUA", color = Color(0xFF446052), style = MaterialTheme.typography.labelSmall)
            Spacer(Modifier.weight(1f))
            Text("English", color = Color(0xFF446052), style = MaterialTheme.typography.labelSmall)
            Spacer(Modifier.width(20.dp))
            OutlinedButton(onClick = onSignIn, shape = RoundedCornerShape(10.dp)) { Text("Log in") }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                Surface(color = Color(0xFFEAE3F5), shape = RoundedCornerShape(20.dp)) {
                    Text(
                        "CHANKA QUECHUA",
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                        color = Color(0xFF446052),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
                Text(
                    "A living language.\nYour next adventure.",
                    color = Color(0xFF173D2D),
                    fontSize = 40.sp,
                    lineHeight = 47.sp,
                )
                Text(
                    "Connect with Chanka Quechua, your roots, and a new way of seeing the world.",
                    color = Color(0xFF446052),
                    style = MaterialTheme.typography.bodyLarge,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Button(onClick = onStart, shape = RoundedCornerShape(10.dp)) { Text("Start my path") }
                    OutlinedButton(onClick = onSignIn, shape = RoundedCornerShape(10.dp)) { Text("I already have an account") }
                }
            }
            Image(
                painter = painterResource(Res.drawable.quechuabites_hero),
                contentDescription = "Llama in the Andes",
                modifier = Modifier.weight(1f).heightIn(max = 390.dp),
                contentScale = ContentScale.Fit,
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color(0xFFEAE3F5),
            shape = RoundedCornerShape(14.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 28.dp, vertical = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                DesktopStep("01", "At your pace")
                DesktopStep("02", "Short lessons")
                DesktopStep("03", "Start from zero")
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("QuechuaBites · One living language.", color = Color(0xFF446052), style = MaterialTheme.typography.labelSmall)
            Text("Terms of use     Privacy     Help", color = Color(0xFF446052), style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun DesktopStep(number: String, label: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(number, color = Color(0xFF1E5B40), style = MaterialTheme.typography.titleMedium)
        Text(label, color = Color(0xFF173D2D), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun WelcomeScreen(onStart: () -> Unit, onSignIn: () -> Unit) {
    Column(
        modifier = Modifier
            .safeContentPadding()
            .fillMaxSize()
            .padding(horizontal = 28.dp, vertical = 24.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            "QuechuaBites",
            color = Color(0xFF1E5B40),
            style = MaterialTheme.typography.titleLarge,
        )
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Image(
                painter = painterResource(Res.drawable.quechuabites_welcome_hero),
                contentDescription = "Llama in the Andes",
                modifier = Modifier.fillMaxWidth().height(230.dp),
                contentScale = ContentScale.Fit,
            )
            Text(
                "Learn Chanka Quechua, one bite at a time.",
                color = Color(0xFF173D2D),
                fontSize = 38.sp,
                lineHeight = 44.sp,
            )
            Text(
                "Short lessons, pronunciation practice, and meaningful words for everyday life.",
                color = Color(0xFF446052),
                style = MaterialTheme.typography.bodyLarge,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Button(
                onClick = onStart,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Get started")
            }
            TextButton(
                onClick = onSignIn,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) { Text("I already have an account") }
            Text(
                "A few minutes a day can make a difference.",
                modifier = Modifier.fillMaxWidth(),
                color = Color(0xFF446052),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun ProfileSetup(onComplete: (UserProfile) -> Unit) {
    var name by remember { mutableStateOf("") }
    var purpose by remember { mutableStateOf<String?>(null) }
    var triedToContinue by remember { mutableStateOf(false) }
    val purposes = listOf("Speak with my family", "Connect with my culture", "Travel or live in the Andes", "Learn out of curiosity")

    Column(
        modifier = Modifier
            .safeContentPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("Let’s make this yours", style = MaterialTheme.typography.headlineLarge)
            Text("Tell us a little about yourself so your lessons feel more relevant.")
            Text("This information stays on this device and helps tailor your experience.")

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("What should we call you?") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                isError = triedToContinue && name.isBlank(),
                supportingText = {
                    if (triedToContinue && name.isBlank()) Text("Enter the name you want to use.")
                },
            )
            Text("Why do you want to learn Quechua?", style = MaterialTheme.typography.titleMedium)
            purposes.forEach { option ->
                FilterChip(
                    selected = purpose == option,
                    onClick = { purpose = option },
                    label = { Text(option) },
                )
            }
            if (triedToContinue && purpose == null) {
                Text("Choose an option to continue.", color = MaterialTheme.colorScheme.error)
            }
            Button(
                onClick = {
                    triedToContinue = true
                    if (name.isNotBlank() && purpose != null) {
                        onComplete(UserProfile(name.trim(), purpose!!))
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Start my first lesson")
            }
            Text("This takes less than a minute and stays only on this device.", style = MaterialTheme.typography.bodySmall)
        }
    }
}

private fun nextProgress(progress: LearningProgress, category: VocabularyCategory): LearningProgress {
    val today = currentDayKey()
    return if (progress.lessonIndex < category.dailyLessons.lastIndex) {
        LearningProgress(
            categoryIndex = progress.categoryIndex,
            lessonIndex = progress.lessonIndex + 1,
            lastLessonDay = today,
        )
    } else {
        LearningProgress(
            categoryIndex = progress.categoryIndex + 1,
            lessonIndex = 0,
            lastLessonDay = today,
            completedCategoryTitle = category.title,
        )
    }
}

@Composable
private fun LearningHome(
    profile: UserProfile,
    progress: LearningProgress,
    useDesktopLayout: Boolean,
    accountNotice: String?,
    onStartLesson: () -> Unit,
    onReplayCategory: (Int) -> Unit,
    onOpenGame: () -> Unit,
    onOpenAccount: () -> Unit,
    onDismissAccountNotice: () -> Unit,
    onStartOver: () -> Unit,
) {
    val categories = Vocabulary.categories
    val activeCategory = categories.getOrNull(progress.categoryIndex)
    val isRouteComplete = activeCategory == null

    val completedCount = if (isRouteComplete) categories.size else progress.categoryIndex.coerceIn(0, categories.size)
    val overallProgress = completedCount.toFloat() / categories.size.coerceAtLeast(1)

    @Composable
    fun CategoryCard(index: Int, category: VocabularyCategory) {
        val isCompleted = isRouteComplete || index < progress.categoryIndex
        val isActive = !isRouteComplete && index == progress.categoryIndex
        val isLocked = !isCompleted && !isActive
        val categoryProgress = if (isCompleted) 1f else 0f
        val titleColor = if (isLocked) Color(0xFF404942) else Color(0xFF195537)
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(
                containerColor = when {
                    isCompleted -> Color(0xFFE6F3E9)
                    isActive -> Color(0xFFFFFCF6)
                    else -> Color(0xFFF4F2EB)
                },
            ),
            border = BorderStroke(if (isActive) 2.dp else 1.dp, if (isActive) Color(0xFF195537) else Color(0xFFC7CEC5)),
        ) {
            Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (isActive) Color(0xFFFFF3D1) else Color(0xFFFFFCF6),
                        border = BorderStroke(1.dp, if (isActive) Color(0xFFFCBF3B) else Color(0xFFB7DBC1)),
                    ) {
                        Text(category.title.take(1), modifier = Modifier.padding(horizontal = 11.dp, vertical = 8.dp), color = titleColor, style = MaterialTheme.typography.titleMedium)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(category.title, color = titleColor, style = MaterialTheme.typography.titleMedium)
                        Text("${category.words.size} words", color = Color(0xFF59655D), style = MaterialTheme.typography.bodySmall)
                    }
                    when {
                        isActive -> Button(onClick = onStartLesson, contentPadding = PaddingValues(horizontal = 13.dp, vertical = 7.dp), shape = RoundedCornerShape(12.dp)) { Text("Continue  →", style = MaterialTheme.typography.labelSmall) }
                        isCompleted -> OutlinedButton(onClick = { onReplayCategory(index) }, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 7.dp), shape = RoundedCornerShape(12.dp)) { Text("Completed", style = MaterialTheme.typography.labelSmall) }
                        else -> Surface(shape = RoundedCornerShape(14.dp), color = Color(0xFFE9E7E0)) { Text("Locked", modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp), color = Color(0xFF59655D), style = MaterialTheme.typography.labelSmall) }
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LinearProgressIndicator(
                        progress = { categoryProgress },
                        modifier = Modifier.weight(1f).height(5.dp),
                        color = if (isCompleted) Color(0xFF195537) else if (isActive) Color(0xFFFCBF3B) else Color(0xFFDAD7CF),
                        trackColor = Color(0xFFE5E3DC),
                    )
                    Text(if (isCompleted) "100%" else "0%", color = Color(0xFF59655D), style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }

    @Composable
    fun WordSearchLaunchCard() {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFE0EEE2)),
            border = BorderStroke(1.dp, Color(0xFF9FCEAC)),
        ) {
            Row(
                modifier = Modifier.padding(14.dp).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Image(
                    painter = painterResource(Res.drawable.word_search_illustration),
                    contentDescription = "Word search puzzle illustration",
                    modifier = Modifier.size(if (useDesktopLayout) 58.dp else 52.dp),
                    contentScale = ContentScale.Fit,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text("Word Search", color = Color(0xFF195537), style = MaterialTheme.typography.titleMedium)
                    Text("Find words in Chanka Quechua", color = Color(0xFF404942), style = MaterialTheme.typography.bodySmall)
                }
                Button(onClick = onOpenGame, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp), shape = RoundedCornerShape(12.dp)) { Text("Play now  →", style = MaterialTheme.typography.labelSmall) }
            }
        }
    }

    Box(modifier = Modifier.safeContentPadding().fillMaxSize()) {
        Column(
            modifier = Modifier.widthIn(max = if (useDesktopLayout) 900.dp else 560.dp).fillMaxWidth().align(Alignment.TopCenter)
                .verticalScroll(rememberScrollState()).padding(horizontal = if (useDesktopLayout) 16.dp else 12.dp, vertical = if (useDesktopLayout) 20.dp else 12.dp),
            verticalArrangement = Arrangement.spacedBy(if (useDesktopLayout) 14.dp else 10.dp),
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Image(painterResource(Res.drawable.quechuabites_hero), "QuechuaBites llama", Modifier.size(if (useDesktopLayout) 38.dp else 28.dp), contentScale = ContentScale.Fit)
                    Text("QuechuaBites", color = Color(0xFF195537), style = MaterialTheme.typography.titleMedium)
                }
                OutlinedButton(onClick = onOpenAccount, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp), shape = RoundedCornerShape(18.dp)) { Text(profile.name, style = MaterialTheme.typography.labelSmall) }
            }

            if (useDesktopLayout) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("Your learning path", color = Color(0xFF195537), style = MaterialTheme.typography.headlineMedium)
                        Text("Choose your next Quechua lesson.", color = Color(0xFF59655D), style = MaterialTheme.typography.bodySmall)
                    }
                    Column(modifier = Modifier.width(230.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Overall progress", color = Color(0xFF404942), style = MaterialTheme.typography.labelSmall)
                            Text("${(overallProgress * 100).toInt()}%", color = Color(0xFF195537), style = MaterialTheme.typography.labelSmall)
                        }
                        LinearProgressIndicator(progress = { overallProgress }, modifier = Modifier.fillMaxWidth().height(6.dp), color = Color(0xFF195537), trackColor = Color(0xFFE6E4DC))
                    }
                }
            } else {
                Text("Your learning path", color = Color(0xFF195537), style = MaterialTheme.typography.titleLarge)
                Text("Choose your next Quechua lesson.", color = Color(0xFF59655D), style = MaterialTheme.typography.bodySmall)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Overall progress", color = Color(0xFF404942), style = MaterialTheme.typography.labelSmall)
                    Text("${(overallProgress * 100).toInt()}%", color = Color(0xFF195537), style = MaterialTheme.typography.labelSmall)
                }
                LinearProgressIndicator(progress = { overallProgress }, modifier = Modifier.fillMaxWidth().height(6.dp), color = Color(0xFF195537), trackColor = Color(0xFFE6E4DC))
            }

            accountNotice?.let { notice ->
                Surface(color = Color(0xFFE4F0E7), shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, Color(0xFF9FCEAC))) {
                    Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(notice, modifier = Modifier.weight(1f), color = Color(0xFF195537), style = MaterialTheme.typography.bodySmall)
                        TextButton(onClick = onDismissAccountNotice) { Text("Continue") }
                    }
                }
            }

            if (isRouteComplete) {
                Surface(color = Color(0xFFE4F0E7), shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, Color(0xFF9FCEAC))) {
                    Text("You completed the whole path! Practice any category again whenever you want.", modifier = Modifier.padding(14.dp), color = Color(0xFF195537), style = MaterialTheme.typography.bodyMedium)
                }
            }

            if (useDesktopLayout) {
                categories.chunked(2).forEach { rowCategories ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        rowCategories.forEachIndexed { column, category ->
                            val index = categories.indexOf(category)
                            Box(Modifier.weight(1f)) { CategoryCard(index, category) }
                        }
                        if (rowCategories.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            } else {
                categories.forEachIndexed { index, category -> CategoryCard(index, category) }
            }

            Text("Learn through play", color = Color(0xFF195537), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 3.dp))
            WordSearchLaunchCard()
        }
    }
}

@Composable
private fun ExerciseProgressCard(category: String, current: Int, total: Int, onGoHome: () -> Unit) {
    val progress = current.toFloat() / total.coerceAtLeast(1)
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(onClick = onGoHome, shape = RoundedCornerShape(20.dp), contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) { Text("Home") }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.weight(1f).height(10.dp),
                color = Color(0xFF195537),
                trackColor = Color(0xFFE5E2DA),
            )
            Surface(color = Color(0xFFFFF3D1), shape = RoundedCornerShape(20.dp), border = BorderStroke(1.dp, Color(0xFFFCBF3B))) {
                Text("${(current - 1) * 10} XP", modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp), color = Color(0xFF412D00), style = MaterialTheme.typography.labelLarge)
            }
        }
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFF1EEE5)),
            border = BorderStroke(1.dp, Color(0xFFC0C9C0)),
        ) {
            Row(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp).fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text(category, color = Color(0xFF195537), style = MaterialTheme.typography.titleMedium)
                    Text("Exercise $current of $total", color = Color(0xFF404942), style = MaterialTheme.typography.labelMedium)
                }
                Image(
                    painter = painterResource(Res.drawable.quechuabites_hero),
                    contentDescription = "QuechuaBites llama",
                    modifier = Modifier.size(44.dp),
                    contentScale = ContentScale.Fit,
                )
            }
        }
    }
}

@Composable
private fun ExerciseChoiceTile(option: String, index: Int, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().heightIn(min = 68.dp),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) Color(0xFFE6F3E9) else Color(0xFFFFFCF6),
            contentColor = Color(0xFF1C1C17),
            disabledContainerColor = if (selected) Color(0xFFE6F3E9) else Color(0xFFFFFCF6),
            disabledContentColor = Color(0xFF1C1C17),
        ),
        border = BorderStroke(2.dp, if (selected) Color(0xFF195537) else Color(0xFFC0C9C0)),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Surface(
                color = if (selected) Color(0xFF195537) else Color(0xFFF1EEE5),
                shape = RoundedCornerShape(10.dp),
                border = if (selected) null else BorderStroke(1.dp, Color(0xFFC0C9C0)),
            ) {
                Text(('A'.code + index).toChar().toString(), modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp), color = if (selected) Color.White else Color(0xFF404942), style = MaterialTheme.typography.labelLarge)
            }
            Text(option, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            Text(if (selected) "Selected" else "", color = Color(0xFF195537), style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun Lesson(
    profile: UserProfile,
    progress: LearningProgress,
    onCompleteLesson: (LearningProgress) -> Unit,
    onOpenGame: () -> Unit,
    onGoHome: () -> Unit,
    onStartOver: () -> Unit,
    isReplay: Boolean = false,
    useDesktopLayout: Boolean = false,
) {
    var selectedAnswer by remember { mutableStateOf<String?>(null) }
    var currentWordIndex by remember { mutableStateOf(0) }
    var audioMessage by remember { mutableStateOf<String?>(null) }
    var isGeneratingAudio by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val audioPlayer = rememberLocalAudioPlayer()
    val correctSoundPlayer = rememberCorrectSoundPlayer()
    val category = Vocabulary.categories.getOrNull(progress.categoryIndex) ?: return
    val lessonWords = category.dailyLessons.getOrNull(progress.lessonIndex) ?: return
    if (currentWordIndex >= lessonWords.size) {
        LessonComplete(
            categoryTitle = category.title,
            categoryFinished = progress.lessonIndex == category.dailyLessons.lastIndex,
            isReplay = isReplay,
            onContinue = { onCompleteLesson(nextProgress(progress, category)) },
            onOpenGame = onOpenGame,
            onGoHome = onGoHome,
        )
        return
    }
    val currentWord = lessonWords[currentWordIndex]
    val phrase = currentWord.quechua
    val hasLocalAudio = bundledAudioName(phrase) != null
    val exerciseType = when {
        hasLocalAudio -> LessonExercise.ListenAndChoose
        currentWordIndex % 2 == 0 -> LessonExercise.ChooseQuechua
        else -> LessonExercise.ChooseMeaning
    }
    val correctAnswer = if (exerciseType == LessonExercise.ChooseMeaning) currentWord.english else phrase
    val optionPool = if (exerciseType == LessonExercise.ChooseMeaning) {
        category.words.map { it.english }
    } else {
        category.words.map { it.quechua }
    }
    val options = fourExerciseOptions(correctAnswer, optionPool, currentWordIndex)
    val answerIsCorrect = selectedAnswer == correctAnswer

    Column(
        modifier = Modifier
            .safeContentPadding()
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = if (useDesktopLayout) 72.dp else 20.dp, vertical = if (useDesktopLayout) 40.dp else 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier.widthIn(max = if (useDesktopLayout) 760.dp else 480.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            ExerciseProgressCard(category.title, currentWordIndex + 1, lessonWords.size, onGoHome)
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFCF6)),
                border = BorderStroke(2.dp, Color(0xFFB7DBC1)),
            ) {
                Column(
                    modifier = Modifier.padding(24.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(color = Color(0xFFE6F3E9), shape = RoundedCornerShape(16.dp), border = BorderStroke(1.dp, Color(0xFFB7DBC1))) {
                        Text("Practice", modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp), color = Color(0xFF195537), style = MaterialTheme.typography.labelLarge)
                    }
                    Text(
                        when (exerciseType) {
                            LessonExercise.ChooseQuechua -> "Select the Quechua word"
                            LessonExercise.ListenAndChoose -> "Listen and select"
                            LessonExercise.ChooseMeaning -> "Select the meaning"
                        },
                        color = Color(0xFF404942),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (exerciseType != LessonExercise.ListenAndChoose) Text(
                        if (exerciseType == LessonExercise.ChooseQuechua) currentWord.english else phrase,
                        color = Color(0xFF1C1C17),
                        style = MaterialTheme.typography.headlineMedium,
                    )
                    if (exerciseType == LessonExercise.ListenAndChoose) {
                        Text("Press Listen, then choose the Quechua word you heard.", color = Color(0xFF404942), style = MaterialTheme.typography.bodyMedium)
                        Button(
                            onClick = { scope.launch { isGeneratingAudio = true; audioMessage = audioPlayer.play(phrase).message; isGeneratingAudio = false } },
                            enabled = !isGeneratingAudio,
                            shape = RoundedCornerShape(24.dp),
                        ) { Text(if (isGeneratingAudio) "Playing…" else "Listen") }
                        audioMessage?.let { Text(it, color = Color(0xFF404942), style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }

            Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFCF6)), border = BorderStroke(2.dp, Color(0xFFC0C9C0))) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    options.forEachIndexed { index, option ->
                        ExerciseChoiceTile(
                            option = option,
                            index = index,
                            selected = selectedAnswer == option,
                            enabled = selectedAnswer == null,
                            onClick = {
                                if (option == correctAnswer) correctSoundPlayer.play()
                                selectedAnswer = option
                            },
                        )
                    }
                }
            }

            selectedAnswer?.let { answer ->
                Surface(
                    color = if (answerIsCorrect) Color(0xFFE4F0E7) else Color(0xFFFFEEE8),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(2.dp, if (answerIsCorrect) Color(0xFFB7DBC1) else Color(0xFFE2A49D)),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            if (answerIsCorrect) {
                                "Correct · $correctAnswer"
                            } else {
                                "Incorrect · $correctAnswer"
                            },
                            color = if (answerIsCorrect) Color(0xFF195537) else Color(0xFF9A3329),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Button(onClick = {
                            if (answerIsCorrect) currentWordIndex++
                            selectedAnswer = null
                        }) { Text(if (answerIsCorrect) "Next word" else "Try again") }
                    }
                }
            }
        }
    }
}

private enum class LessonExercise { ChooseQuechua, ListenAndChoose, ChooseMeaning }

private fun fourExerciseOptions(correctAnswer: String, pool: List<String>, seed: Int): List<String> {
    val choices = (listOf(correctAnswer) + pool.filter { it != correctAnswer }.distinct().take(3))
    return choices.sortedBy { (it + seed).hashCode() }
}

@Composable
private fun DesktopLesson(
    profile: UserProfile,
    progress: LearningProgress,
    onCompleteLesson: (LearningProgress) -> Unit,
    onOpenGame: () -> Unit,
    onGoHome: () -> Unit,
    onStartOver: () -> Unit,
    isReplay: Boolean,
) {
    Lesson(
        profile = profile,
        progress = progress,
        onCompleteLesson = onCompleteLesson,
        onOpenGame = onOpenGame,
        onGoHome = onGoHome,
        onStartOver = onStartOver,
        isReplay = isReplay,
        useDesktopLayout = true,
    )
    return

    var selectedAnswer by remember { mutableStateOf<String?>(null) }
    var typedAnswer by remember { mutableStateOf("") }
    var currentWordIndex by remember { mutableStateOf(0) }
    var audioMessage by remember { mutableStateOf<String?>(null) }
    var isGeneratingAudio by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val audioPlayer = rememberLocalAudioPlayer()
    val category = Vocabulary.categories.getOrNull(progress.categoryIndex) ?: return
    val lessonWords = category.dailyLessons.getOrNull(progress.lessonIndex) ?: return
    if (currentWordIndex >= lessonWords.size) {
        LessonComplete(
            categoryTitle = category.title,
            categoryFinished = progress.lessonIndex == category.dailyLessons.lastIndex,
            isReplay = isReplay,
            onContinue = { onCompleteLesson(nextProgress(progress, category)) },
            onOpenGame = onOpenGame,
            onGoHome = onGoHome,
        )
        return
    }
    val currentWord = lessonWords[currentWordIndex]
    val phrase = currentWord.quechua
    val primaryPhrase = phrase.substringBefore(" /").trim()
    val acceptedSpellings = phrase.split("/").map { it.trim() }
    // Desktop follows the exact same offline-first exercise rule as Android.
    val exerciseType = if (currentWordIndex % 4 == 0 && bundledAudioName(phrase) != null) 0 else (currentWordIndex % 3) + 1
    val isListeningExercise = exerciseType == 0
    val correctAnswer = if (isListeningExercise) phrase else currentWord.english
    val options = if (isListeningExercise) {
        (listOf(phrase) + lessonWords.map { it.quechua }).distinct().take(3)
    } else {
        (listOf(correctAnswer) + lessonWords.map { it.english }).distinct().take(3)
    }
    val answerIsCorrect = when (exerciseType) {
        1 -> acceptedSpellings.any { selectedAnswer.equals(it, ignoreCase = true) }
        2 -> selectedAnswer.equals(primaryPhrase.drop(primaryPhrase.length / 2), ignoreCase = true)
        else -> selectedAnswer == correctAnswer
    }

    Row(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .width(232.dp)
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("QuechuaBites", color = Color(0xFF1E5B40), style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(28.dp))
            TextButton(onClick = onGoHome) { Text("Home") }
            Text("Lessons", color = Color(0xFF446052), style = MaterialTheme.typography.bodyLarge)
            TextButton(onClick = onOpenGame) { Text("Word search") }
            Text("My profile", color = Color(0xFF446052), style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = onStartOver) { Text("Start over") }
            Text("Learning Chanka Quechua", color = Color(0xFF446052), style = MaterialTheme.typography.bodySmall)
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 56.dp, vertical = 48.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            Text("Welcome back, ${profile.name}", color = Color(0xFF173D2D), style = MaterialTheme.typography.headlineLarge)
            Text(
                "Complete today’s Chanka Quechua lesson.",
                color = Color(0xFF446052),
                style = MaterialTheme.typography.bodyLarge,
            )
            ExerciseProgressCard(category.title, currentWordIndex + 1, lessonWords.size, onGoHome)

            if (isListeningExercise) Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFE9F0E8)),
            ) {
                Column(
                    modifier = Modifier.padding(30.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Text("Listen, then choose the word you heard.")
                    Button(
                        onClick = {
                            scope.launch {
                                isGeneratingAudio = true
                                audioMessage = audioPlayer.play(phrase).message
                                isGeneratingAudio = false
                            }
                        },
                        enabled = !isGeneratingAudio,
                        modifier = Modifier.widthIn(min = 180.dp),
                    ) { Text(if (isGeneratingAudio) "Generating…" else "Listen") }
                    audioMessage?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                }
            }

            Card(
                modifier = Modifier.widthIn(max = 820.dp).fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFCF6)),
                border = BorderStroke(2.dp, Color(0xFFB7DBC1)),
            ) {
                Column(modifier = Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        when (exerciseType) {
                            0 -> "Which word did you hear?"
                            1 -> "Write the Quechua word for: ${currentWord.english}"
                            2 -> "Complete: ${primaryPhrase.take(primaryPhrase.length / 2)}____"
                            else -> "Match: $phrase"
                        },
                        color = Color(0xFF173D2D),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (exerciseType == 1 || exerciseType == 2) {
                        OutlinedTextField(
                            value = typedAnswer,
                            onValueChange = { typedAnswer = it },
                            label = { Text(if (exerciseType == 1) "Type the word" else "Type only the missing ending") },
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Button(onClick = { selectedAnswer = typedAnswer }, enabled = typedAnswer.isNotBlank()) { Text("Check answer") }
                    } else options.forEachIndexed { index, option ->
                        ExerciseChoiceTile(
                            option = option,
                            index = index,
                            selected = selectedAnswer == option,
                            enabled = selectedAnswer == null,
                            onClick = { selectedAnswer = option },
                        )
                    }
                }
            }

            selectedAnswer?.let { answer ->
                Surface(
                    color = if (answer == correctAnswer) Color(0xFFE4F0E7) else Color(0xFFFFEEE8),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(2.dp, if (answerIsCorrect) Color(0xFFB7DBC1) else Color(0xFFE2A49D)),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            if (answerIsCorrect) "Correct! “$phrase” means “${currentWord.english}”."
                            else "Not quite. The correct answer is “${if (exerciseType == 1 || exerciseType == 2) primaryPhrase else correctAnswer}”.",
                        )
                        Button(onClick = {
                            if (answerIsCorrect) currentWordIndex++
                            selectedAnswer = null
                            typedAnswer = ""
                        }) { Text(if (answerIsCorrect) "Next word" else "Try again") }
                    }
                }
            }
        }
    }
}

@Composable
private fun LessonComplete(
    categoryTitle: String,
    categoryFinished: Boolean,
    isReplay: Boolean,
    onContinue: () -> Unit,
    onOpenGame: () -> Unit,
    onGoHome: () -> Unit,
) {
    Column(
        modifier = Modifier.safeContentPadding().fillMaxSize().padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(if (isReplay) "Practice complete!" else if (categoryFinished) "Category complete!" else "Great work!", color = Color(0xFF173D2D), style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(12.dp))
        Text(
            if (isReplay) "You practiced $categoryTitle again. Keep your learning streak going!"
            else if (categoryFinished) "You completed $categoryTitle. Your next category is now unlocked."
            else "Great work. Continue with the next $categoryTitle lesson whenever you are ready.",
            style = MaterialTheme.typography.bodyLarge,
        )
        Spacer(Modifier.height(24.dp))
        Button(onClick = onContinue) { Text("Continue") }
        Spacer(Modifier.height(10.dp))
        OutlinedButton(onClick = onOpenGame) { Text("Play Word search") }
        TextButton(onClick = onGoHome) { Text("Back to learning path") }
    }
}

private fun wordSearchLetters(word: VocabularyWord): String = word.quechua.uppercase().filter { it in 'A'..'Z' }

private const val WordSearchSize = 10

private fun wordSearchWords(puzzleNumber: Int): List<VocabularyWord> {
    val candidates = Vocabulary.words.filter { wordSearchLetters(it).length in 3..8 && wordSearchLetters(it).length == it.quechua.length }
    val start = (puzzleNumber * 4) % candidates.size
    return (candidates.drop(start) + candidates.take(start)).take(4)
}

private data class WordSearchPuzzle(
    val grid: List<Char>,
    val placements: Map<String, List<Int>>,
)

private data class WordSearchDirection(val row: Int, val column: Int)

/** Builds a new 10×10 puzzle with one horizontal, one vertical, and two diagonal words. */
private fun wordSearchPuzzle(words: List<VocabularyWord>, puzzleNumber: Int): WordSearchPuzzle {
    val random = kotlin.random.Random(puzzleNumber * 7_919 + words.joinToString().hashCode())
    val emptyGrid = MutableList<Char?>(WordSearchSize * WordSearchSize) { null }
    val directionGroups = listOf(
        listOf(WordSearchDirection(0, 1), WordSearchDirection(0, -1)),
        listOf(WordSearchDirection(1, 0), WordSearchDirection(-1, 0)),
        listOf(WordSearchDirection(1, 1), WordSearchDirection(-1, -1)),
        listOf(WordSearchDirection(1, -1), WordSearchDirection(-1, 1)),
    )
    val placements = mutableMapOf<String, List<Int>>()
    val groupOrder = MutableList(words.size) { random.nextInt(directionGroups.size) }
    if (groupOrder.size > 1 && groupOrder.distinct().size == 1) {
        groupOrder[groupOrder.lastIndex] = (groupOrder.first() + 1 + random.nextInt(directionGroups.size - 1)) % directionGroups.size
    }

    words.forEachIndexed { wordIndex, word ->
        val letters = wordSearchLetters(word)
        // Every word gets a random direction; the small guard above prevents a one-direction board.
        val directions = directionGroups[groupOrder[wordIndex]]
        val candidates: List<List<Int>> = buildList {
            directions.forEach { direction ->
                for (row in 0 until WordSearchSize) for (column in 0 until WordSearchSize) {
                    val endRow = row + direction.row * (letters.length - 1)
                    val endColumn = column + direction.column * (letters.length - 1)
                    if (endRow in 0 until WordSearchSize && endColumn in 0 until WordSearchSize) {
                        add((letters.indices).map { letterIndex ->
                            (row + direction.row * letterIndex) * WordSearchSize + column + direction.column * letterIndex
                        })
                    }
                }
            }
        }.shuffled(random)
        val placement = candidates.firstOrNull { indexes ->
            indexes.indices.all { letterIndex ->
                val cell = indexes[letterIndex]
                val letter = letters[letterIndex]
                emptyGrid[cell] == null || emptyGrid[cell] == letter
            }
        } ?: error("Could not place ${word.quechua} in the word search")
        placement.indices.forEach { letterIndex ->
            emptyGrid[placement[letterIndex]] = letters[letterIndex]
        }
        placements[word.quechua] = placement
    }

    val filler = "QWERTYUIOPASDFGHJKLZXCVBNM"
    return WordSearchPuzzle(
        grid = emptyGrid.map { it ?: filler[random.nextInt(filler.length)] },
        placements = placements,
    )
}

@Composable
private fun WordSearchGame(
    useDesktopLayout: Boolean,
    profileStore: UserProfileStore,
    ownerId: String,
    onBackToHome: () -> Unit,
) {
    val savedWordSearchProgress = remember(ownerId) { profileStore.loadWordSearchProgress(ownerId) }
    var puzzleNumber by remember { mutableStateOf(savedWordSearchProgress.puzzleNumber) }
    val puzzleWords = remember(puzzleNumber) { wordSearchWords(puzzleNumber) }
    val puzzle = remember(puzzleNumber) { wordSearchPuzzle(puzzleWords, puzzleNumber) }
    val grid = puzzle.grid
    var selectedCells by remember(puzzleNumber) { mutableStateOf(emptyList<Int>()) }
    var foundWords by remember(puzzleNumber) {
        mutableStateOf(if (puzzleNumber == savedWordSearchProgress.puzzleNumber) savedWordSearchProgress.foundWords else emptySet())
    }
    var feedback by remember(puzzleNumber) { mutableStateOf("Select connected letters from left to right to trace a word.") }
    val correctSoundPlayer = rememberCorrectSoundPlayer()
    val targets = buildMap<String, VocabularyWord> {
        puzzleWords.forEach { word ->
            val letters = wordSearchLetters(word)
            put(letters, word)
            put(letters.reversed(), word)
        }
    }
    val foundCells = foundWords.flatMap { word -> puzzle.placements[word].orEmpty() }.toSet()
    val puzzleComplete = foundWords.size == puzzleWords.size

    fun selectCell(index: Int) {
        if (foundWords.size == puzzleWords.size || index in selectedCells) return
        val lastCell = selectedCells.lastOrNull()
        val canContinue = when {
            lastCell == null -> true
            else -> {
                val rowDelta = index / WordSearchSize - lastCell / WordSearchSize
                val columnDelta = index % WordSearchSize - lastCell % WordSearchSize
                val isAdjacent = rowDelta in -1..1 && columnDelta in -1..1 && (rowDelta != 0 || columnDelta != 0)
                if (selectedCells.size == 1) isAdjacent
                else {
                    val previous = selectedCells[selectedCells.lastIndex - 1]
                    val previousRowDelta = lastCell / WordSearchSize - previous / WordSearchSize
                    val previousColumnDelta = lastCell % WordSearchSize - previous % WordSearchSize
                    isAdjacent && rowDelta == previousRowDelta && columnDelta == previousColumnDelta
                }
            }
        }
        val nextCells = if (canContinue) selectedCells + index else listOf(index)
        val selectedText = nextCells.joinToString("") { grid[it].toString() }
        val found = targets[selectedText]
        when {
            found != null && found.quechua !in foundWords -> {
                val updatedFoundWords = foundWords + found.quechua
                foundWords = updatedFoundWords
                profileStore.saveWordSearchProgress(ownerId, WordSearchProgress(puzzleNumber, updatedFoundWords))
                selectedCells = emptyList()
                feedback = "Found! ${found.quechua} means ${found.english}."
                if (foundWords.size + 1 == puzzleWords.size) correctSoundPlayer.play()
            }
            targets.keys.none { it.startsWith(selectedText) } -> {
                selectedCells = emptyList()
                feedback = "That is not one of the words. Try another direction."
            }
            else -> selectedCells = nextCells
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.safeContentPadding().fillMaxSize().verticalScroll(rememberScrollState())
                .padding(horizontal = if (useDesktopLayout) 72.dp else 10.dp, vertical = if (useDesktopLayout) 48.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(if (useDesktopLayout) 22.dp else 12.dp),
        ) {
        Row(
            modifier = Modifier.fillMaxWidth().widthIn(max = if (useDesktopLayout) 1100.dp else 640.dp).align(Alignment.CenterHorizontally),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("QuechuaBites", color = Color(0xFF1E5B40), style = MaterialTheme.typography.titleLarge)
            TextButton(onClick = onBackToHome) { Text("Back to path") }
        }

        Column(
            modifier = Modifier.widthIn(max = if (useDesktopLayout) 1100.dp else 640.dp).fillMaxWidth().align(Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("Word search", color = Color(0xFF173D2D), style = MaterialTheme.typography.headlineLarge)
            Text("Find the four Chanka Quechua words hidden in the grid.", color = Color(0xFF446052), style = MaterialTheme.typography.bodyLarge)
        }

        val wordList: @Composable ColumnScope.() -> Unit = {
            Text("Words to find", style = MaterialTheme.typography.titleMedium, color = Color(0xFF173D2D))
            Spacer(Modifier.height(6.dp))
            puzzleWords.forEach { word ->
                val found = word.quechua in foundWords
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (found) Color(0xFFD9F0E0) else Color(0xFFFFFCF6),
                    border = BorderStroke(1.dp, if (found) Color(0xFF4D8963) else Color(0xFFD5D1C5)),
                ) {
                    Text(
                        text = if (found) "Found! ${word.quechua} — ${word.english}" else word.english,
                        modifier = Modifier.padding(horizontal = if (useDesktopLayout) 14.dp else 10.dp, vertical = if (useDesktopLayout) 12.dp else 8.dp),
                        color = if (found) Color(0xFF1E5B40) else Color(0xFF173D2D),
                    )
                }
            }
        }

        val board: @Composable ColumnScope.() -> Unit = {
            Text("Trace a word", style = MaterialTheme.typography.titleMedium, color = Color(0xFF173D2D))
            Text(if (useDesktopLayout) "Words can go across, down, diagonally, or backwards. Found words remain highlighted." else "Words can go across, down, diagonally, or backwards.", color = Color(0xFF446052), style = MaterialTheme.typography.bodySmall)
            if (!useDesktopLayout) Text("${foundWords.size} of ${puzzleWords.size} words found", color = Color(0xFF195537), style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(if (useDesktopLayout) 6.dp else 3.dp))
            grid.chunked(WordSearchSize).forEachIndexed { row, letters ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(if (useDesktopLayout) 5.dp else 3.dp)) {
                    letters.forEachIndexed { column, letter ->
                        val index = row * WordSearchSize + column
                        val isSelected = index in selectedCells
                        val isFound = index in foundCells
                        Button(
                            onClick = { selectCell(index) },
                            modifier = Modifier.weight(1f).height(if (useDesktopLayout) 62.dp else 36.dp),
                            contentPadding = PaddingValues(0.dp),
                            shape = RoundedCornerShape(if (useDesktopLayout) 10.dp else 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = when {
                                    isFound -> Color(0xFFBCE3C8)
                                    isSelected -> Color(0xFF7CB58C)
                                    else -> Color(0xFF325C46)
                                },
                                contentColor = if (isFound) Color(0xFF173D2D) else Color.White,
                            ),
                            border = if (isSelected || isFound) BorderStroke(2.dp, Color(0xFF1E5B40)) else null,
                        ) { Text(letter.toString(), style = MaterialTheme.typography.titleMedium) }
                    }
                }
            }
        }

        if (useDesktopLayout) {
            Row(
                modifier = Modifier.widthIn(max = 1100.dp).fillMaxWidth().align(Alignment.CenterHorizontally),
                horizontalArrangement = Arrangement.spacedBy(28.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Card(
                    modifier = Modifier.width(300.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFE9F0E8)),
                ) { Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(9.dp), content = wordList) }
                Card(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFCF6)),
                    border = BorderStroke(1.dp, Color(0xFFC5DCCB)),
                ) { Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(5.dp), content = board) }
            }
        } else {
            Card(
                modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth().align(Alignment.CenterHorizontally),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFE9F0E8)),
            ) { Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp), content = wordList) }
            Card(
                modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth().align(Alignment.CenterHorizontally),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFCF6)),
                border = BorderStroke(1.dp, Color(0xFFC5DCCB)),
            ) { Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp), content = board) }
        }

        if (!puzzleComplete) {
            Card(
                modifier = Modifier.widthIn(max = if (useDesktopLayout) 1100.dp else 640.dp).fillMaxWidth().align(Alignment.CenterHorizontally),
                colors = CardDefaults.cardColors(containerColor = if (feedback.startsWith("Found!")) Color(0xFFD9F0E0) else Color(0xFFF0F3ED)),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text(feedback, modifier = Modifier.padding(horizontal = if (useDesktopLayout) 18.dp else 12.dp, vertical = if (useDesktopLayout) 14.dp else 10.dp), color = Color(0xFF173D2D), style = MaterialTheme.typography.bodyMedium)
            }
        }
        if (!puzzleComplete && selectedCells.isNotEmpty()) {
            TextButton(
                modifier = Modifier.align(Alignment.CenterHorizontally),
                onClick = { selectedCells = emptyList(); feedback = "Selection cleared. Choose a new starting letter." },
            ) { Text("Clear selection") }
        }
        }
        if (puzzleComplete) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = Color(0x88112B20),
            ) {
                Box(
                    modifier = Modifier.safeContentPadding().fillMaxSize().padding(horizontal = if (useDesktopLayout) 48.dp else 20.dp, vertical = 24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Card(
                modifier = Modifier.widthIn(max = if (useDesktopLayout) 500.dp else 360.dp).fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFFDDF0E3)),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, Color(0xFF8FC8A1)),
            ) {
                Column(
                    modifier = Modifier.padding(if (useDesktopLayout) 30.dp else 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Image(
                        painter = painterResource(Res.drawable.quechuabites_hero),
                        contentDescription = "QuechuaBites llama celebrating",
                        modifier = Modifier.width(if (useDesktopLayout) 190.dp else 145.dp).height(if (useDesktopLayout) 120.dp else 92.dp),
                        contentScale = ContentScale.Fit,
                    )
                    Text("Great job!", color = Color(0xFF173D2D), style = MaterialTheme.typography.headlineSmall)
                    Text("You found all 4 Quechua words.", color = Color(0xFF446052), style = MaterialTheme.typography.bodyLarge)
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0xFFFFF3C9),
                        border = BorderStroke(1.dp, Color(0xFFE3B443)),
                    ) {
                        Text("+40 XP", modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp), color = Color(0xFF6B5000), style = MaterialTheme.typography.titleMedium)
                    }
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Column(
                            modifier = Modifier.fillMaxWidth(if (useDesktopLayout) 0.78f else 0.90f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            puzzleWords.forEach { word ->
                                Text("${word.quechua} · ${word.english}", color = Color(0xFF1E5B40), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Button(
                            onClick = {
                                val nextPuzzleNumber = puzzleNumber + 1
                                profileStore.saveWordSearchProgress(ownerId, WordSearchProgress(puzzleNumber = nextPuzzleNumber))
                                puzzleNumber = nextPuzzleNumber
                            },
                            modifier = Modifier.fillMaxWidth(if (useDesktopLayout) 0.78f else 0.90f),
                        ) { Text("Play again") }
                    }
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        OutlinedButton(
                            onClick = onBackToHome,
                            modifier = Modifier.fillMaxWidth(if (useDesktopLayout) 0.78f else 0.90f),
                        ) { Text("Back to learning path") }
                    }
                }
            }
                }
            }
        }
    }
}
