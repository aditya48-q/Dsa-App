package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ProgressCalculator
import com.example.model.DailyActivityPoint
import com.example.model.LearningSessionDoc
import com.example.model.OverallJourneySnapshot
import com.example.model.SessionCompletionStatus
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatTile
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HistoryScreen(
    snapshot: OverallJourneySnapshot,
    sessions: List<LearningSessionDoc>,
    onResumeLesson: (chapterId: String, lessonId: String) -> Unit,
    onStartLearning: () -> Unit,
) {
    val sortedSessions = remember(sessions) {
        sessions.sortedByDescending { it.startedAtMs }
    }
    val completedSessionsCount = remember(sortedSessions) {
        sortedSessions.count { it.statusEnum() == SessionCompletionStatus.COMPLETED }
    }
    val totalSessionProblems = remember(sortedSessions) {
        sortedSessions.sumOf { it.problemsSolvedDelta }.toInt()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("history_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            SectionHeader(
                title = "Learning History",
                subtitle = "Automatic session logs, daily streak, and weekly momentum",
            )
        }

        // Streak & Study KPIs
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    StatTile(
                        label = "Learning Streak",
                        value = "${snapshot.currentStreakDays}d",
                        accent = MaterialTheme.colorScheme.tertiary,
                        icon = Icons.Default.LocalFireDepartment,
                        modifier = Modifier.weight(1f),
                    )
                    StatTile(
                        label = "Longest Streak",
                        value = "${snapshot.longestStreakDays}d",
                        accent = MaterialTheme.colorScheme.secondary,
                        icon = Icons.Default.EmojiEvents,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    StatTile(
                        label = "This Week",
                        value = ProgressCalculator.formatDuration(snapshot.weeklyStudyTimeSec),
                        accent = MaterialTheme.colorScheme.primary,
                        icon = Icons.Default.Schedule,
                        modifier = Modifier.weight(1f),
                    )
                    StatTile(
                        label = "Sessions Logged",
                        value = "${sortedSessions.size} (${completedSessionsCount} done)",
                        accent = MaterialTheme.colorScheme.primary,
                        icon = Icons.Default.History,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // 7-Day Weekly Activity Bar Chart
        item {
            WeeklyActivityCard(
                weeklyActivity = snapshot.weeklyActivity,
                totalProblemsInSessions = totalSessionProblems,
            )
        }

        // Previous Sessions Header
        item {
            SectionHeader(
                title = "Previous Learning Sessions",
                subtitle = "Topics completed: ${snapshot.topicsCompleted} · LeetCode solved: ${snapshot.practiceSolved}",
            )
        }

        if (sortedSessions.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.large,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp),
                        )
                        Text(
                            text = "No learning sessions recorded yet",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "Open any lesson and DSAverse will automatically track your study duration, active section, and completion milestones.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Button(
                            onClick = onStartLearning,
                            modifier = Modifier.testTag("history_start_first_session_button"),
                        ) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Start First Lesson")
                        }
                    }
                }
            }
        } else {
            items(sortedSessions, key = { it.id.ifBlank { "${it.startedAtMs}_${it.lessonId}" } }) { session ->
                SessionHistoryCard(
                    session = session,
                    onResume = { onResumeLesson(session.chapterId, session.lessonId) },
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun WeeklyActivityCard(
    weeklyActivity: List<DailyActivityPoint>,
    totalProblemsInSessions: Int,
) {
    val barColor = MaterialTheme.colorScheme.primary
    val activeBarHighlight = MaterialTheme.colorScheme.secondary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val maxMinutes = remember(weeklyActivity) {
        (weeklyActivity.maxOfOrNull { it.studyMinutes } ?: 0).coerceAtLeast(15)
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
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
                Column {
                    Text(
                        text = "Weekly Activity (Last 7 Days)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Text(
                        text = "Minutes studied per day · $totalProblemsInSessions session problems logged",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(132.dp)
                    .padding(top = 6.dp),
            ) {
                val count = weeklyActivity.size.coerceAtLeast(1)
                val slotWidth = size.width / count
                val barWidth = (slotWidth * 0.48f).coerceAtMost(36.dp.toPx())
                val chartHeight = size.height

                weeklyActivity.forEachIndexed { index, point ->
                    val left = index * slotWidth + (slotWidth - barWidth) / 2f
                    // Track pillar
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(left, 0f),
                        size = Size(barWidth, chartHeight),
                        cornerRadius = CornerRadius(10f, 10f),
                    )
                    // Filled bar
                    val ratio = (point.studyMinutes.toFloat() / maxMinutes.toFloat()).coerceIn(0f, 1f)
                    val filledHeight = if (point.sessionsCount > 0 && ratio < 0.08f) {
                        chartHeight * 0.08f
                    } else {
                        chartHeight * ratio
                    }
                    if (filledHeight > 0f) {
                        drawRoundRect(
                            color = if (index == weeklyActivity.lastIndex) activeBarHighlight else barColor,
                            topLeft = Offset(left, chartHeight - filledHeight),
                            size = Size(barWidth, filledHeight),
                            cornerRadius = CornerRadius(10f, 10f),
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround,
            ) {
                weeklyActivity.forEach { point ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = point.shortLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "${point.studyMinutes}m",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (point.studyMinutes > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionHistoryCard(
    session: LearningSessionDoc,
    onResume: () -> Unit,
) {
    val dateFormatter = remember { SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault()) }
    val dateLabel = remember(session.startedAtMs) {
        if (session.startedAtMs > 0L) dateFormatter.format(Date(session.startedAtMs)) else session.dayKey
    }
    val status = session.statusEnum()
    val (badgeBg, badgeFg) = when (status) {
        SessionCompletionStatus.COMPLETED -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        SessionCompletionStatus.NEEDS_REVISION -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        SessionCompletionStatus.IN_PROGRESS -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_session_card_${session.id}"),
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Surface(
                    color = badgeBg,
                    shape = RoundedCornerShape(999.dp),
                ) {
                    Text(
                        text = status.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = session.lessonTitle.ifBlank { session.lessonId },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = session.chapterTitle.ifBlank { session.chapterId },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = ProgressCalculator.formatDuration(session.durationSec),
                            style = MaterialTheme.typography.labelMedium,
                        )
                    }
                    if (session.problemsSolvedDelta > 0L) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Code,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "+${session.problemsSolvedDelta} solved",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                    }
                }

                FilledTonalButton(
                    onClick = onResume,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("history_resume_${session.id}"),
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Resume", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
