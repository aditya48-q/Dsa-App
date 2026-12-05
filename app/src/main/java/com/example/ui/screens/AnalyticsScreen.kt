package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ProgressCalculator
import com.example.model.ChapterSummary
import com.example.model.OverallJourneySnapshot
import com.example.ui.components.DualProgressRing
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatTile

@Composable
fun AnalyticsScreen(
    snapshot: OverallJourneySnapshot,
    onOpenChapter: (String) -> Unit,
    onOpenLesson: (chapterId: String, lessonId: String) -> Unit,
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("analytics_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            SectionHeader(
                title = "Learning Progress Analytics",
                subtitle = "Conceptual DSA mastery tracked separately from LeetCode coding practice",
            )
        }

        // 1. Overall Dual-Track Overview Card
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    DualProgressRing(
                        conceptualPercent = snapshot.overallLearningPercent,
                        practicePercent = snapshot.practicePercent,
                        size = 126.dp,
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        LegendMetricRow(
                            color = MaterialTheme.colorScheme.primary,
                            label = "Conceptual DSA",
                            value = "${snapshot.overallLearningPercent}% (${snapshot.topicsCompleted}/${snapshot.totalTopics} topics)",
                        )
                        LegendMetricRow(
                            color = MaterialTheme.colorScheme.secondary,
                            label = "LeetCode Practice",
                            value = "${snapshot.practicePercent}% (${snapshot.practiceSolved}/${snapshot.totalPracticeProblems} solved)",
                        )
                        LegendMetricRow(
                            color = MaterialTheme.colorScheme.tertiary,
                            label = "Revision Backlog",
                            value = "${snapshot.revisionBacklogTopics.size} topics · ${snapshot.practiceNeedsRevision} problems",
                        )
                    }
                }
            }
        }

        // 2. Study Time & Consistency KPIs
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    StatTile(
                        label = "Weekly Study Time",
                        value = ProgressCalculator.formatDuration(snapshot.weeklyStudyTimeSec),
                        accent = MaterialTheme.colorScheme.primary,
                        icon = Icons.Default.Schedule,
                        modifier = Modifier.weight(1f),
                    )
                    StatTile(
                        label = "Monthly Study Time",
                        value = ProgressCalculator.formatDuration(snapshot.monthlyStudyTimeSec),
                        accent = MaterialTheme.colorScheme.secondary,
                        icon = Icons.Default.CalendarMonth,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    StatTile(
                        label = "30-Day Consistency",
                        value = "${snapshot.consistencyPercent}%",
                        accent = MaterialTheme.colorScheme.secondary,
                        icon = Icons.Default.TrendingUp,
                        modifier = Modifier.weight(1f),
                    )
                    StatTile(
                        label = "Revision Backlog",
                        value = "${snapshot.revisionBacklogTopics.size} topics",
                        accent = MaterialTheme.colorScheme.tertiary,
                        icon = Icons.Default.WarningAmber,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // 3. Completed vs Pending Chapters Segmented Bar
        item {
            ChapterDistributionCard(snapshot = snapshot)
        }

        // 4. Topic-wise Breakdown
        item {
            TopicBreakdownCard(snapshot = snapshot)
        }

        // 5. Chapter-Wise Progress Chart (Conceptual vs LeetCode per Chapter)
        item {
            SectionHeader(
                title = "Chapter-Wise Progress (All 18)",
                subtitle = "Blue = Conceptual Lessons · Emerald = LeetCode Practice",
            )
        }

        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                shape = MaterialTheme.shapes.large,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    snapshot.chapterSummaries.forEach { summary ->
                        ChapterDualBarRow(
                            summary = summary,
                            onClick = { onOpenChapter(summary.chapter.id) },
                        )
                    }
                }
            }
        }

        // 6. Revision Backlog Action List
        item {
            SectionHeader(
                title = "Revision Backlog",
                subtitle = if (snapshot.revisionBacklogTopics.isEmpty()) {
                    "No topics currently flagged for revision"
                } else {
                    "${snapshot.revisionBacklogTopics.size} topic(s) need focused review"
                },
            )
        }

        if (snapshot.revisionBacklogTopics.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                        )
                        Text(
                            text = "All clear! Mark any tricky lesson as 'Needs Revision' while studying to track it here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        } else {
            items(
                snapshot.revisionBacklogTopics,
                key = { (_, lesson) -> "rev_${lesson.id}" },
            ) { (chapter, lesson) ->
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = lesson.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "Ch ${chapter.number} – ${chapter.title}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        FilledTonalButton(
                            onClick = { onOpenLesson(chapter.id, lesson.id) },
                            modifier = Modifier.testTag("analytics_revise_${lesson.id}"),
                        ) {
                            Text("Revise")
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }
}

@Composable
private fun LegendMetricRow(
    color: Color,
    label: String,
    value: String,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color),
        )
        Spacer(Modifier.width(8.dp))
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun ChapterDistributionCard(snapshot: OverallJourneySnapshot) {
    val total = snapshot.totalChapters.coerceAtLeast(1).toFloat()
    val completedColor = MaterialTheme.colorScheme.secondary
    val inProgressColor = MaterialTheme.colorScheme.primary
    val revisionColor = MaterialTheme.colorScheme.tertiary
    val notStartedColor = MaterialTheme.colorScheme.surfaceVariant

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
            Text(
                text = "Completed vs Pending Chapters",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(16.dp)
                    .clip(RoundedCornerShape(999.dp)),
            ) {
                val segments = listOf(
                    snapshot.chaptersCompleted / total to completedColor,
                    snapshot.chaptersInProgress / total to inProgressColor,
                    snapshot.chaptersNeedsRevision / total to revisionColor,
                    snapshot.chaptersNotStarted / total to notStartedColor,
                )
                var x = 0f
                segments.forEach { (fraction, color) ->
                    val segWidth = size.width * fraction
                    if (segWidth > 0f) {
                        drawRect(
                            color = color,
                            topLeft = Offset(x, 0f),
                            size = Size(segWidth, size.height),
                        )
                        x += segWidth
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                StatusDotCount("Completed", snapshot.chaptersCompleted, completedColor)
                StatusDotCount("In Progress", snapshot.chaptersInProgress, inProgressColor)
                StatusDotCount("Revision", snapshot.chaptersNeedsRevision, revisionColor)
                StatusDotCount("Pending", snapshot.chaptersNotStarted, notStartedColor)
            }
        }
    }
}

@Composable
private fun TopicBreakdownCard(snapshot: OverallJourneySnapshot) {
    val inProgressTopics = (snapshot.topicsStudied - snapshot.topicsCompleted - snapshot.topicsNeedsRevision).coerceAtLeast(0)
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.large,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Topic-Wise Completion (${snapshot.totalTopics} Lessons)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                StatusDotCount("Completed", snapshot.topicsCompleted, MaterialTheme.colorScheme.secondary)
                StatusDotCount("In Progress", inProgressTopics, MaterialTheme.colorScheme.primary)
                StatusDotCount("Revise", snapshot.topicsNeedsRevision, MaterialTheme.colorScheme.tertiary)
                StatusDotCount("Remaining", snapshot.topicsRemaining, MaterialTheme.colorScheme.outline)
            }
        }
    }
}

@Composable
private fun StatusDotCount(label: String, count: Int, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ChapterDualBarRow(
    summary: ChapterSummary,
    onClick: () -> Unit,
) {
    val conceptualColor = MaterialTheme.colorScheme.primary
    val practiceColor = MaterialTheme.colorScheme.secondary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val conceptualPct = (summary.conceptualProgressFraction * 100f).toInt()
    val practicePct = (summary.practiceProgressFraction * 100f).toInt()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp)
            .testTag("analytics_chapter_row_${summary.chapter.id}"),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Ch ${summary.chapter.number}. ${summary.chapter.title}",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = "DSA $conceptualPct% · LC $practicePct%",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp),
        ) {
            val barH = 5.dp.toPx()
            val gap = 4.dp.toPx()
            val r = CornerRadius(barH / 2f, barH / 2f)

            // Conceptual bar (top)
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(0f, 0f),
                size = Size(size.width, barH),
                cornerRadius = r,
            )
            if (summary.conceptualProgressFraction > 0f) {
                drawRoundRect(
                    color = conceptualColor,
                    topLeft = Offset(0f, 0f),
                    size = Size(size.width * summary.conceptualProgressFraction.coerceIn(0f, 1f), barH),
                    cornerRadius = r,
                )
            }

            // LeetCode bar (bottom)
            drawRoundRect(
                color = trackColor,
                topLeft = Offset(0f, barH + gap),
                size = Size(size.width, barH),
                cornerRadius = r,
            )
            if (summary.practiceProgressFraction > 0f) {
                drawRoundRect(
                    color = practiceColor,
                    topLeft = Offset(0f, barH + gap),
                    size = Size(size.width * summary.practiceProgressFraction.coerceIn(0f, 1f), barH),
                    cornerRadius = r,
                )
            }
        }
    }
}
