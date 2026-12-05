package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.GeminiStudyCoach
import com.example.ai.configureAppCheck
import com.example.auth.attemptAutoSignIn
import com.example.auth.authStateFlow
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOutUser
import com.example.data.DsaCurriculumCatalog
import com.example.data.FirestoreProgressRepository
import com.example.data.LocalDemoProgressRepository
import com.example.model.ConceptualStatus
import com.example.model.ProgressUiState
import com.example.ui.components.ChapterCompletionCelebrationDialog
import com.example.ui.screens.AnalyticsScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChapterDetailScreen
import com.example.ui.screens.ChapterQuizScreen
import com.example.ui.screens.CurriculumScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.JourneyDashboardScreen
import com.example.ui.screens.LessonReaderScreen
import com.example.ui.screens.PracticeSheetScreen
import com.example.ui.theme.DSAverseTheme
import com.example.viewmodel.DSAverseViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth

private enum class MainTab(
    val label: String,
    val icon: ImageVector,
    val testTag: String,
) {
    JOURNEY("Journey", Icons.Default.Home, "nav_tab_journey"),
    CHAPTERS("Chapters", Icons.Default.MenuBook, "nav_tab_chapters"),
    PRACTICE("Practice", Icons.Default.Code, "nav_tab_practice"),
    HISTORY("History", Icons.Default.History, "nav_tab_history"),
    ANALYTICS("Analytics", Icons.Default.BarChart, "nav_tab_analytics"),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // App Check MUST be configured before any Firebase AI Logic / Firestore calls.
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            val systemDark = isSystemInDarkTheme()
            var darkThemeOverride by rememberSaveable { mutableStateOf<Boolean?>(null) }
            val useDarkTheme = darkThemeOverride ?: systemDark

            DSAverseTheme(darkTheme = useDarkTheme) {
                DSAverseRoot(
                    isDarkTheme = useDarkTheme,
                    onToggleTheme = { darkThemeOverride = !useDarkTheme },
                )
            }
        }
    }
}

@Composable
private fun DSAverseRoot(
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val currentUser by remember { Firebase.auth.authStateFlow() }
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    var autoSignInChecked by remember { mutableStateOf(Firebase.auth.currentUser != null) }
    var demoModeActive by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { autoSignInChecked = true },
                onUnauthenticated = { autoSignInChecked = true },
                scope = scope,
            )
        } else {
            autoSignInChecked = true
        }
    }

    if (!autoSignInChecked && currentUser == null) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    CircularProgressIndicator()
                    Text(
                        text = "Restoring your DSA journey...",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        return
    }

    if (currentUser == null && !demoModeActive) {
        AuthScreen(
            onGoogleAuthSuccess = { demoModeActive = false },
            onContinueDemoMode = { demoModeActive = true },
        )
        return
    }

    val sessionKey = currentUser?.uid?.let { "user_$it" } ?: "demo_local"

    key(sessionKey) {
        val appContext = context.applicationContext
        val displayName = currentUser?.displayName?.takeIf { it.isNotBlank() }
            ?: currentUser?.email?.substringBefore("@")
            ?: "Demo Learner"

        val viewModel: DSAverseViewModel = viewModel(
            key = sessionKey,
            factory = viewModelFactory {
                initializer {
                    val repo = if (currentUser != null) {
                        FirestoreProgressRepository(appContext, currentUser!!.uid)
                    } else {
                        LocalDemoProgressRepository(appContext)
                    }
                    DSAverseViewModel(
                        repository = repo,
                        studyCoach = GeminiStudyCoach(),
                        learnerDisplayName = displayName,
                    )
                }
            },
        )

        DSAverseWorkspace(
            viewModel = viewModel,
            currentUser = currentUser,
            isDarkTheme = isDarkTheme,
            onToggleTheme = onToggleTheme,
            onSignInFromDemo = { onError ->
                onGoogleSignInClicked(
                    context = context,
                    credentialManager = credentialManager,
                    onAuthSuccess = { demoModeActive = false },
                    onAuthError = onError,
                    scope = scope,
                )
            },
            onSignOut = {
                viewModel.closeActiveLesson()
                if (currentUser != null) {
                    signOutUser(
                        credentialManager = credentialManager,
                        scope = scope,
                        onSignOutComplete = { demoModeActive = false },
                    )
                } else {
                    demoModeActive = false
                }
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DSAverseWorkspace(
    viewModel: DSAverseViewModel,
    currentUser: FirebaseUser?,
    isDarkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onSignInFromDemo: (onError: (String) -> Unit) -> Unit,
    onSignOut: () -> Unit,
) {
    val progressState by viewModel.progressState.collectAsStateWithLifecycle()
    val activeSession by viewModel.activeSession.collectAsStateWithLifecycle()
    val aiState by viewModel.aiState.collectAsStateWithLifecycle()
    val celebratingChapterId by viewModel.celebratingChapterId.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(MainTab.JOURNEY) }
    var selectedChapterId by rememberSaveable { mutableStateOf<String?>(null) }
    var viewingLessonChapterId by rememberSaveable { mutableStateOf<String?>(null) }
    var viewingLessonId by rememberSaveable { mutableStateOf<String?>(null) }
    var activeQuizChapterId by rememberSaveable { mutableStateOf<String?>(null) }
    var practiceChapterFilter by rememberSaveable { mutableStateOf<String?>(null) }
    var accountMenuOpen by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusBanner) {
        val message = statusBanner
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearBanner()
        }
    }

    fun openLessonReader(chapterId: String, lessonId: String, sectionIndex: Int? = null) {
        viewingLessonChapterId = chapterId
        viewingLessonId = lessonId
        viewModel.openLesson(chapterId, lessonId, sectionIndex)
    }

    fun closeLessonReader() {
        viewModel.closeActiveLesson()
        viewingLessonChapterId = null
        viewingLessonId = null
    }

    val readyState = progressState as? ProgressUiState.Ready

    // 1. Fullscreen Quiz overlay
    if (activeQuizChapterId != null) {
        val quizChapter = DsaCurriculumCatalog.getChapter(activeQuizChapterId!!)
        if (quizChapter != null) {
            ChapterQuizScreen(
                chapter = quizChapter,
                onSubmitScore = { correct, total ->
                    viewModel.submitQuizResult(quizChapter.id, correct, total)
                },
                onBack = { activeQuizChapterId = null },
            )
            return
        }
    }

    // 2. Fullscreen Lesson Reader overlay (with automatic session tracking)
    if (viewingLessonChapterId != null && viewingLessonId != null && readyState != null) {
        val chapter = DsaCurriculumCatalog.getChapter(viewingLessonChapterId!!)
        val lesson = DsaCurriculumCatalog.getLesson(viewingLessonId!!)
        if (chapter != null && lesson != null) {
            val topicStatus = readyState.bundle.topics[lesson.id]?.statusEnum() ?: ConceptualStatus.NOT_STARTED
            LessonReaderScreen(
                chapter = chapter,
                lesson = lesson,
                topicStatus = topicStatus,
                activeSession = activeSession,
                onSelectSection = { idx -> viewModel.selectLessonSection(idx) },
                onSetStatus = { status -> viewModel.setTopicStatus(chapter.id, lesson.id, status) },
                onResetProgress = { viewModel.resetTopicProgress(chapter.id, lesson.id) },
                onOpenNextLesson = { nextChId, nextLessonId ->
                    openLessonReader(nextChId, nextLessonId, 0)
                },
                onClose = { closeLessonReader() },
            )
            return
        }
    }

    // 3. Fullscreen Chapter Detail overlay
    if (selectedChapterId != null && readyState != null) {
        val summary = readyState.snapshot.chapterSummaries.firstOrNull { it.chapter.id == selectedChapterId }
        if (summary != null) {
            ChapterDetailScreen(
                summary = summary,
                topicsMap = readyState.bundle.topics,
                practiceMap = readyState.bundle.practice,
                assessmentsEnabled = readyState.snapshot.assessmentsEnabled,
                onBack = { selectedChapterId = null },
                onOpenLesson = { lessonId ->
                    openLessonReader(summary.chapter.id, lessonId)
                },
                onUpdateTopicStatus = { lessonId, status ->
                    viewModel.setTopicStatus(summary.chapter.id, lessonId, status)
                },
                onResetTopic = { lessonId ->
                    viewModel.resetTopicProgress(summary.chapter.id, lessonId)
                },
                onConfirmChapterCompletion = {
                    viewModel.confirmChapterCompletion(summary.chapter.id)
                },
                onOverrideChapterStatus = { status, manual ->
                    viewModel.overrideChapterStatus(summary.chapter.id, status, manual)
                },
                onOpenQuiz = {
                    activeQuizChapterId = summary.chapter.id
                },
                onUpdatePracticeStatus = { problemId, status ->
                    viewModel.setPracticeStatus(problemId, summary.chapter.id, status, null)
                },
            )
            // Keep celebration dialog available on top of chapter detail too
            if (celebratingChapterId != null) {
                val celebSummary = readyState.snapshot.chapterSummaries.firstOrNull { it.chapter.id == celebratingChapterId }
                if (celebSummary != null) {
                    ChapterCompletionCelebrationDialog(
                        summary = celebSummary,
                        overallPercent = readyState.snapshot.overallLearningPercent,
                        completedChaptersCount = readyState.snapshot.chaptersCompleted,
                        assessmentsEnabled = readyState.snapshot.assessmentsEnabled,
                        onConfirmCompletion = { viewModel.confirmChapterCompletion(celebSummary.chapter.id) },
                        onTakeRevisionQuiz = {
                            viewModel.dismissCelebration()
                            activeQuizChapterId = celebSummary.chapter.id
                        },
                        onPracticeChapter = {
                            viewModel.dismissCelebration()
                            selectedChapterId = null
                            practiceChapterFilter = celebSummary.chapter.id
                            currentTab = MainTab.PRACTICE
                        },
                        onGoToNextChapter = { nextId ->
                            viewModel.dismissCelebration()
                            selectedChapterId = nextId
                        },
                        onDismiss = { viewModel.dismissCelebration() },
                    )
                }
            }
            return
        }
    }

    // 4. Primary Adaptive 5-Tab Workspace
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (useRail) {
                NavigationRail(
                    modifier = Modifier.fillMaxHeight(),
                ) {
                    Spacer(Modifier.height(12.dp))
                    MainTab.entries.forEach { tab ->
                        NavigationRailItem(
                            selected = currentTab == tab,
                            onClick = { currentTab = tab },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                            modifier = Modifier.testTag(tab.testTag),
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    TopAppBar(
                        title = {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.app_name),
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                )
                                Surface(
                                    color = if (viewModel.isCloudSynced) {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    },
                                    shape = MaterialTheme.shapes.small,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (viewModel.isCloudSynced) Icons.Default.CloudDone else Icons.Default.PhoneAndroid,
                                            contentDescription = null,
                                            modifier = Modifier.size(13.dp),
                                            tint = if (viewModel.isCloudSynced) {
                                                MaterialTheme.colorScheme.onSecondaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                        )
                                        Text(
                                            text = if (viewModel.isCloudSynced) "Synced" else "Demo",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (viewModel.isCloudSynced) {
                                                MaterialTheme.colorScheme.onSecondaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                        )
                                    }
                                }
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = onToggleTheme,
                                modifier = Modifier.testTag("toggle_theme_button"),
                            ) {
                                Icon(
                                    imageVector = if (isDarkTheme) Icons.Default.LightMode else Icons.Default.DarkMode,
                                    contentDescription = if (isDarkTheme) "Switch to light mode" else "Switch to dark mode",
                                )
                            }
                            Box {
                                IconButton(
                                    onClick = { accountMenuOpen = true },
                                    modifier = Modifier.testTag("account_menu_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AccountCircle,
                                        contentDescription = "Account menu",
                                    )
                                }
                                DropdownMenu(
                                    expanded = accountMenuOpen,
                                    onDismissRequest = { accountMenuOpen = false },
                                ) {
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(
                                                    text = viewModel.learnerDisplayName,
                                                    fontWeight = FontWeight.SemiBold,
                                                )
                                                Text(
                                                    text = currentUser?.email ?: "Local Demo Storage",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        },
                                        onClick = { accountMenuOpen = false },
                                    )
                                    if (currentUser == null) {
                                        DropdownMenuItem(
                                            text = { Text("Sign in with Google") },
                                            leadingIcon = { Icon(Icons.Default.Login, contentDescription = null) },
                                            onClick = {
                                                accountMenuOpen = false
                                                onSignInFromDemo { _ -> }
                                            },
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text(if (currentUser != null) "Sign Out" else "Exit Demo Mode") },
                                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null) },
                                        onClick = {
                                            accountMenuOpen = false
                                            onSignOut()
                                        },
                                    )
                                }
                            }
                        },
                    )
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            windowInsets = WindowInsets.navigationBars,
                        ) {
                            MainTab.entries.forEach { tab ->
                                NavigationBarItem(
                                    selected = currentTab == tab,
                                    onClick = { currentTab = tab },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label, maxLines = 1) },
                                    modifier = Modifier.testTag(tab.testTag),
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 880.dp),
                    ) {
                        when (val state = progressState) {
                            is ProgressUiState.Loading -> {
                                Box(
                                    modifier = Modifier.fillMaxSize(),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator()
                                }
                            }

                            is ProgressUiState.Error -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Surface(
                                        color = MaterialTheme.colorScheme.errorContainer,
                                        shape = MaterialTheme.shapes.large,
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(20.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Text(
                                                text = "Unable to load progress",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.onErrorContainer,
                                            )
                                            Text(
                                                text = state.message,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onErrorContainer,
                                            )
                                        }
                                    }
                                }
                            }

                            is ProgressUiState.Ready -> {
                                when (currentTab) {
                                    MainTab.JOURNEY -> {
                                        JourneyDashboardScreen(
                                            snapshot = state.snapshot,
                                            aiState = aiState,
                                            isCloudSynced = viewModel.isCloudSynced,
                                            learnerName = viewModel.learnerDisplayName,
                                            onContinueLearning = { chapterId, lessonId, sectionIdx ->
                                                openLessonReader(chapterId, lessonId, sectionIdx)
                                            },
                                            onOpenChapter = { chId ->
                                                selectedChapterId = chId
                                            },
                                            onOpenPractice = {
                                                currentTab = MainTab.PRACTICE
                                            },
                                            onRefreshAi = {
                                                viewModel.refreshAiRecommendations()
                                            },
                                            onToggleAssessments = { enabled ->
                                                viewModel.toggleAssessmentsEnabled(enabled)
                                            },
                                            onUpgradeToCloudSync = {
                                                onSignInFromDemo { _ -> }
                                            },
                                        )
                                    }

                                    MainTab.CHAPTERS -> {
                                        CurriculumScreen(
                                            snapshot = state.snapshot,
                                            onOpenChapter = { chId ->
                                                selectedChapterId = chId
                                            },
                                            onResumeChapter = { chId ->
                                                val chapter = DsaCurriculumCatalog.getChapter(chId)
                                                val targetLesson = chapter?.lessons?.firstOrNull { lesson ->
                                                    state.bundle.topics[lesson.id]?.statusEnum() != ConceptualStatus.COMPLETED
                                                } ?: chapter?.lessons?.firstOrNull()
                                                if (chapter != null && targetLesson != null) {
                                                    openLessonReader(chapter.id, targetLesson.id)
                                                }
                                            },
                                        )
                                    }

                                    MainTab.PRACTICE -> {
                                        PracticeSheetScreen(
                                            snapshot = state.snapshot,
                                            practiceMap = state.bundle.practice,
                                            initialChapterFilter = practiceChapterFilter,
                                            onConsumeInitialChapterFilter = { practiceChapterFilter = null },
                                            onUpdatePracticeStatus = { problemId, chapterId, status, notes ->
                                                viewModel.setPracticeStatus(problemId, chapterId, status, notes)
                                            },
                                        )
                                    }

                                    MainTab.HISTORY -> {
                                        HistoryScreen(
                                            snapshot = state.snapshot,
                                            sessions = state.bundle.sessions,
                                            onResumeLesson = { chId, lessonId ->
                                                openLessonReader(chId, lessonId)
                                            },
                                            onStartLearning = {
                                                openLessonReader(
                                                    state.snapshot.resumeChapter.id,
                                                    state.snapshot.resumeLesson.id,
                                                    state.snapshot.resumeSectionIndex,
                                                )
                                            },
                                        )
                                    }

                                    MainTab.ANALYTICS -> {
                                        AnalyticsScreen(
                                            snapshot = state.snapshot,
                                            onOpenChapter = { chId ->
                                                selectedChapterId = chId
                                            },
                                            onOpenLesson = { chId, lessonId ->
                                                openLessonReader(chId, lessonId)
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Chapter completion celebration modal (from any main screen)
    if (celebratingChapterId != null && readyState != null) {
        val celebSummary = readyState.snapshot.chapterSummaries.firstOrNull { it.chapter.id == celebratingChapterId }
        if (celebSummary != null) {
            ChapterCompletionCelebrationDialog(
                summary = celebSummary,
                overallPercent = readyState.snapshot.overallLearningPercent,
                completedChaptersCount = readyState.snapshot.chaptersCompleted,
                assessmentsEnabled = readyState.snapshot.assessmentsEnabled,
                onConfirmCompletion = { viewModel.confirmChapterCompletion(celebSummary.chapter.id) },
                onTakeRevisionQuiz = {
                    viewModel.dismissCelebration()
                    activeQuizChapterId = celebSummary.chapter.id
                },
                onPracticeChapter = {
                    viewModel.dismissCelebration()
                    practiceChapterFilter = celebSummary.chapter.id
                    currentTab = MainTab.PRACTICE
                },
                onGoToNextChapter = { nextId ->
                    viewModel.dismissCelebration()
                    selectedChapterId = nextId
                },
                onDismiss = { viewModel.dismissCelebration() },
            )
        }
    }
}
