package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ProgressCalculator
import com.example.model.AiCoachUiState
import com.example.model.AiRecommendationItem
import com.example.model.OverallJourneySnapshot
import com.example.ui.components.DualProgressRing
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatTile
import com.example.ui.theme.HeroGradientEndDark
import com.example.ui.theme.HeroGradientStartDark
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun JourneyDashboardScreen(
    snapshot: OverallJourneySnapshot,
    aiState: AiCoachUiState,
    isCloudSynced: Boolean,
    learnerName: String,
    onContinueLearning: (chapterId: String, lessonId: String, sectionIndex: Int) -> Unit,
    onOpenChapter: (String) -> Unit,
    onOpenPractice: () -> Unit,
    onRefreshAi: () -> Unit,
    onToggleAssessments: (Boolean) -> Unit,
    onUpgradeToCloudSync: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // 1. Sync Status + Greeting Strip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (learnerName.isNotBlank()) "Hi, $learnerName" else "DSAverse Companion",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = stringResource(R.string.widget_your_dsa_journey),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Surface(
                    color = if (isCloudSynced) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.tertiaryContainer,
                    shape = RoundedCornerShape(999.dp),
                    modifier = if (!isCloudSynced) Modifier.clickable(onClick = onUpgradeToCloudSync) else Modifier,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = if (isCloudSynced) Icons.Default.CloudDone else Icons.Default.PhoneAndroid,
                            contentDescription = null,
                            tint = if (isCloudSynced) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (isCloudSynced) "Synced" else "Demo · Sign In",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isCloudSynced) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                    }
                }
            }
        }

        // 2. Smart Resume Banner (Section D)
        if (snapshot.hasPriorSession) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.welcome_back_banner),
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontWeight = FontWeight.Bold,
                            )
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = "Ch ${snapshot.resumeChapter.number}: ${snapshot.resumeLesson.title} · Section ${snapshot.resumeSectionIndex + 1}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        FilledTonalButton(
                            onClick = {
                                onContinueLearning(
                                    snapshot.resumeChapter.id,
                                    snapshot.resumeLesson.id,
                                    snapshot.resumeSectionIndex,
                                )
                            },
                            modifier = Modifier.testTag("welcome_back_resume_button"),
                        ) {
                            Text(stringResource(R.string.action_resume_learning))
                        }
                    }
                }
            }
        }

        // 3. Prominent Hero Widget: "Your DSA Journey" (Sections A & F)
        item {
            YourDsaJourneyHeroCard(
                snapshot = snapshot,
                onContinue = {
                    onContinueLearning(
                        snapshot.resumeChapter.id,
                        snapshot.resumeLesson.id,
                        snapshot.resumeSectionIndex,
                    )
                },
                onOpenChapter = onOpenChapter,
            )
        }

        // 4. Dedicated "My Learning Journey" Snapshot Section (Section A)
        item {
            SectionHeader(
                title = stringResource(R.string.section_my_learning_journey),
                subtitle = "Conceptual DSA curriculum tracked separately from LeetCode practice",
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    StatTile(
                        label = "Completed Chapters",
                        value = "${snapshot.chaptersCompleted}/${snapshot.totalChapters}",
                        accent = MaterialTheme.colorScheme.secondary,
                        icon = Icons.Default.CheckCircle,
                        modifier = Modifier.weight(1f),
                    )
                    StatTile(
                        label = "In Progress",
                        value = "${snapshot.chaptersInProgress}",
                        accent = MaterialTheme.colorScheme.primary,
                        icon = Icons.Default.MenuBook,
                        modifier = Modifier.weight(1f),
                    )
                    StatTile(
                        label = "Not Started",
                        value = "${snapshot.chaptersNotStarted}",
                        accent = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    StatTile(
                        label = "Topics Done",
                        value = "${snapshot.topicsCompleted}/${snapshot.totalTopics}",
                        accent = MaterialTheme.colorScheme.primary,
                        icon = Icons.Default.Bolt,
                        modifier = Modifier.weight(1f),
                    )
                    StatTile(
                        label = "Remaining",
                        value = "${snapshot.topicsRemaining}",
                        accent = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.weight(1f),
                    )
                    StatTile(
                        label = "Study Time",
                        value = ProgressCalculator.formatDuration(snapshot.totalStudyTimeSec),
                        accent = MaterialTheme.colorScheme.secondary,
                        icon = Icons.Default.Schedule,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // 5. Dual Track Comparison Card (Conceptual vs Coding Practice)
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenPractice)
                    .testTag("dashboard_practice_card"),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.Code,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Coding Practice · Striver's A2Z Sheet",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "${snapshot.practiceSolved}/${snapshot.totalPracticeProblems} solved (${snapshot.practicePercent}%) · ${snapshot.practiceAttempted} attempted",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "Tracked independently from conceptual chapter completion",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Open Practice Sheet",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        // 6. Gemini AI-Powered Learning Recommendations (Section J)
        item {
            GeminiStudyCoachCard(
                aiState = aiState,
                onRefresh = onRefreshAi,
                onNavigateRecommendation = { rec ->
                    when {
                        rec.targetLessonId != null && rec.targetChapterId != null ->
                            onContinueLearning(rec.targetChapterId, rec.targetLessonId, 0)
                        rec.targetChapterId != null ->
                            onOpenChapter(rec.targetChapterId)
                        else -> onOpenChapter(snapshot.currentChapter.id)
                    }
                },
            )
        }

        // 7. Revision Backlog Preview (if any)
        if (snapshot.revisionBacklogTopics.isNotEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f),
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Revision Backlog (${snapshot.revisionBacklogTopics.size} topics)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        snapshot.revisionBacklogTopics.take(3).forEach { (chapter, lesson) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable { onContinueLearning(chapter.id, lesson.id, 0) }
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "Ch ${chapter.number} · ${lesson.title}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "Revise →",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.tertiary,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 8. Completion Rules Control (Section E)
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Require Chapter Assessment",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "Chapters require passing the 3-question quiz + confirmation to mark Completed.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Switch(
                        checked = snapshot.assessmentsEnabled,
                        onCheckedChange = onToggleAssessments,
                        modifier = Modifier.testTag("toggle_assessments_switch"),
                    )
                }
            }
        }
    }
}

@Composable
private fun YourDsaJourneyHeroCard(
    snapshot: OverallJourneySnapshot,
    onContinue: () -> Unit,
    onOpenChapter: (String) -> Unit,
) {
    val lastSessionText = snapshot.lastSessionSummary?.let { s ->
        val fmt = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
        "${s.lessonTitle} (${ProgressCalculator.formatDuration(s.durationSec)} · ${fmt.format(Date(s.startedAtMs))})"
    } ?: "No sessions logged yet — open your first lesson!"

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.large)
            .background(
                Brush.linearGradient(
                    colors = listOf(HeroGradientStartDark, HeroGradientEndDark)
                )
            )
            .padding(18.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                DualProgressRing(
                    conceptualPercent = snapshot.overallLearningPercent,
                    practicePercent = snapshot.practicePercent,
                    size = 124.dp,
                    conceptualColor = Color(0xFF7B9BFF),
                    practiceColor = Color(0xFF38D9A9),
                    trackColor = Color.White.copy(alpha = 0.14f),
                    centerTextColor = Color.White,
                    centerSubTextColor = Color(0xFFB7C5E8),
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(
                        text = snapshot.currentPhase.title.uppercase(Locale.US),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFF91A7FF),
                    )
                    Text(
                        text = "DSA Learning Progress: ${snapshot.overallLearningPercent}%",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Completed Chapters: ${snapshot.chaptersCompleted}/${snapshot.totalChapters}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFD5DEF5),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.LocalFireDepartment,
                            contentDescription = null,
                            tint = Color(0xFFFBBF24),
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "${snapshot.currentStreakDays}-day streak · ${snapshot.practicePercent}% LeetCode",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF38D9A9),
                        )
                    }
                }
            }

            // Current / Next Chapter & Topic Snapshot
            Surface(
                color = Color.White.copy(alpha = 0.08f),
                shape = MaterialTheme.shapes.medium,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    HeroInfoLine(
                        label = "Currently Learning",
                        value = "Chapter ${snapshot.currentChapter.number} – ${snapshot.currentChapter.title}",
                    )
                    HeroInfoLine(
                        label = "Current Topic",
                        value = snapshot.currentTopic.title,
                    )
                    HeroInfoLine(
                        label = "Next Recommended",
                        value = snapshot.nextRecommendedLesson.title,
                    )
                    if (snapshot.nextChapter != null) {
                        HeroInfoLine(
                            label = "Next Chapter",
                            value = "Chapter ${snapshot.nextChapter.number} – ${snapshot.nextChapter.title}",
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.History,
                            contentDescription = null,
                            tint = Color(0xFF91A7FF),
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Last: $lastSessionText",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFB7C5E8),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onContinue,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF38D9A9),
                        contentColor = Color(0xFF032B1E),
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("continue_learning_button"),
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_continue_learning),
                        fontWeight = FontWeight.Bold,
                    )
                }
                OutlinedButton(
                    onClick = { onOpenChapter(snapshot.currentChapter.id) },
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("hero_view_chapter_button"),
                ) {
                    Text("Ch ${snapshot.currentChapter.number}")
                }
            }
        }
    }
}

@Composable
private fun HeroInfoLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFFA7B7DC),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = Color.White,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun GeminiStudyCoachCard(
    aiState: AiCoachUiState,
    onRefresh: () -> Unit,
    onNavigateRecommendation: (AiRecommendationItem) -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.32f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = stringResource(R.string.ai_coach_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Strictly grounded in your saved progress",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                FilledTonalButton(
                    onClick = onRefresh,
                    enabled = aiState !is AiCoachUiState.Loading,
                    modifier = Modifier.testTag("ai_analyze_button"),
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (aiState is AiCoachUiState.Success) "Refresh" else "Analyze")
                }
            }

            when (aiState) {
                is AiCoachUiState.Idle -> {
                    Text(
                        text = "Tap Analyze to let Gemini inspect your completed chapters, unfinished topics, revision backlog, and LeetCode practice gaps for tailored next steps.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                is AiCoachUiState.Loading -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = "Analyzing your saved DSA progress...",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
                is AiCoachUiState.Error -> {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Text(
                            text = aiState.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                        )
                    }
                }
                is AiCoachUiState.Success -> {
                    Text(
                        text = aiState.headline,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        aiState.recommendations.forEach { rec ->
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                shape = MaterialTheme.shapes.medium,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onNavigateRecommendation(rec) },
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = rec.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            text = rec.category.replace("_", " "),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                    Text(
                                        text = rec.message,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Text(
                                        text = "${rec.actionLabel} →",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary,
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
