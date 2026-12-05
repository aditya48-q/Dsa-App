package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.ChapterSummary
import com.example.model.ConceptualStatus
import com.example.model.LearningPhase
import com.example.model.OverallJourneySnapshot
import com.example.ui.components.ConceptualStatusBadge
import com.example.ui.components.SectionHeader

@Composable
fun CurriculumScreen(
    snapshot: OverallJourneySnapshot,
    onOpenChapter: (String) -> Unit,
    onResumeChapter: (chapterId: String) -> Unit,
) {
    var selectedStatus by remember { mutableStateOf<ConceptualStatus?>(null) }

    val filtered = remember(snapshot.chapterSummaries, selectedStatus) {
        if (selectedStatus == null) snapshot.chapterSummaries
        else snapshot.chapterSummaries.filter { it.status == selectedStatus }
    }

    val groupedByPhase = remember(filtered) {
        LearningPhase.entries.mapNotNull { phase ->
            val items = filtered.filter { it.chapter.phase == phase }
            if (items.isEmpty()) null else phase to items
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SectionHeader(
                title = "18-Chapter DSA Curriculum",
                subtitle = "${snapshot.chaptersCompleted}/18 completed · All chapters open to explore",
            )
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilterChip(
                    selected = selectedStatus == null,
                    onClick = { selectedStatus = null },
                    label = { Text("All (18)") },
                    modifier = Modifier.testTag("chapter_filter_all"),
                )
                FilterChip(
                    selected = selectedStatus == ConceptualStatus.IN_PROGRESS,
                    onClick = { selectedStatus = ConceptualStatus.IN_PROGRESS },
                    label = { Text("In Progress (${snapshot.chaptersInProgress})") },
                )
                FilterChip(
                    selected = selectedStatus == ConceptualStatus.NEEDS_REVISION,
                    onClick = { selectedStatus = ConceptualStatus.NEEDS_REVISION },
                    label = { Text("Needs Revision (${snapshot.chaptersNeedsRevision})") },
                )
                FilterChip(
                    selected = selectedStatus == ConceptualStatus.COMPLETED,
                    onClick = { selectedStatus = ConceptualStatus.COMPLETED },
                    label = { Text("Completed (${snapshot.chaptersCompleted})") },
                )
                FilterChip(
                    selected = selectedStatus == ConceptualStatus.NOT_STARTED,
                    onClick = { selectedStatus = ConceptualStatus.NOT_STARTED },
                    label = { Text("Not Started (${snapshot.chaptersNotStarted})") },
                )
            }
        }

        groupedByPhase.forEach { (phase, chapters) ->
            item(key = "phase_${phase.number}") {
                Column(modifier = Modifier.padding(top = 6.dp)) {
                    Text(
                        text = phase.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = phase.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            items(chapters, key = { it.chapter.id }) { summary ->
                ChapterProgressCard(
                    summary = summary,
                    isCurrentActive = summary.chapter.id == snapshot.currentChapter.id,
                    onOpen = { onOpenChapter(summary.chapter.id) },
                    onResume = { onResumeChapter(summary.chapter.id) },
                )
            }
        }
    }
}

@Composable
private fun ChapterProgressCard(
    summary: ChapterSummary,
    isCurrentActive: Boolean,
    onOpen: () -> Unit,
    onResume: () -> Unit,
) {
    val borderColor = when {
        isCurrentActive -> MaterialTheme.colorScheme.primary
        summary.status == ConceptualStatus.COMPLETED -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)
        summary.status == ConceptualStatus.NEEDS_REVISION -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(if (isCurrentActive) 1.5.dp else 1.dp, borderColor),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .testTag("chapter_card_${summary.chapter.id}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "CHAPTER ${summary.chapter.number}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold,
                        )
                        if (isCurrentActive) {
                            Spacer(Modifier.width(6.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(4.dp),
                            ) {
                                Text(
                                    text = "CURRENT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = summary.chapter.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = summary.chapter.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                ConceptualStatusBadge(status = summary.status)
            }

            // Conceptual Progress Bar
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Conceptual: ${summary.lessonsCompletedCount}/${summary.totalLessonsCount} lessons completed",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = "${(summary.conceptualProgressFraction * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold,
                    )
                }
                LinearProgressIndicator(
                    progress = { summary.conceptualProgressFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = if (summary.status == ConceptualStatus.COMPLETED) {
                        MaterialTheme.colorScheme.secondary
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeCap = StrokeCap.Round,
                )
            }

            // Separate Indicators Strip (Section E) + Resume Button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MiniIndicator(
                        icon = Icons.Default.MenuBook,
                        text = "${summary.lessonsStudiedCount} studied",
                    )
                    MiniIndicator(
                        icon = if (summary.assessmentPassed) Icons.Default.CheckCircle else Icons.Default.Quiz,
                        text = if (summary.assessmentPassed) "Quiz ${summary.assessmentBestScore}%" else "Quiz",
                    )
                    MiniIndicator(
                        icon = Icons.Default.Code,
                        text = "${summary.practiceSolvedCount}/${summary.practiceTotalCount} LC",
                    )
                }

                FilledTonalButton(
                    onClick = onResume,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("resume_chapter_${summary.chapter.id}"),
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (summary.status == ConceptualStatus.NOT_STARTED) "Start" else "Resume",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniIndicator(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    text: String,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(13.dp),
        )
        Spacer(Modifier.width(3.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
