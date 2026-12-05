package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.DsaCurriculumCatalog
import com.example.model.ChapterSummary
import com.example.model.ConceptualStatus
import com.example.model.PracticeStatus
import com.example.model.ProblemDifficulty

/**
 * Dual concentric arc gauge displaying Conceptual DSA Learning (outer ring)
 * separately from Coding Practice LeetCode progress (inner ring).
 */
@Composable
fun DualProgressRing(
    conceptualPercent: Int,
    practicePercent: Int,
    modifier: Modifier = Modifier,
    size: Dp = 132.dp,
    conceptualColor: Color = MaterialTheme.colorScheme.primary,
    practiceColor: Color = MaterialTheme.colorScheme.secondary,
    trackColor: Color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
    centerTextColor: Color = MaterialTheme.colorScheme.onSurface,
    centerSubTextColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
) {
    val animConceptual by animateFloatAsState(
        targetValue = (conceptualPercent / 100f).coerceIn(0f, 1f),
        animationSpec = spring(stiffness = 220f),
        label = "conceptualArc",
    )
    val animPractice by animateFloatAsState(
        targetValue = (practicePercent / 100f).coerceIn(0f, 1f),
        animationSpec = spring(stiffness = 220f),
        label = "practiceArc",
    )

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size)) {
            val outerStroke = this.size.minDimension * 0.095f
            val innerStroke = this.size.minDimension * 0.068f
            val outerInset = outerStroke / 2f
            val outerDiameter = this.size.minDimension - outerStroke

            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(outerInset, outerInset),
                size = Size(outerDiameter, outerDiameter),
                style = Stroke(width = outerStroke, cap = StrokeCap.Round),
            )
            drawArc(
                color = conceptualColor,
                startAngle = -90f,
                sweepAngle = 360f * animConceptual,
                useCenter = false,
                topLeft = Offset(outerInset, outerInset),
                size = Size(outerDiameter, outerDiameter),
                style = Stroke(width = outerStroke, cap = StrokeCap.Round),
            )

            val gap = outerStroke + innerStroke * 0.7f
            val innerInset = outerInset + gap
            val innerDiameter = this.size.minDimension - innerInset * 2f
            if (innerDiameter > 0f) {
                drawArc(
                    color = trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(innerInset, innerInset),
                    size = Size(innerDiameter, innerDiameter),
                    style = Stroke(width = innerStroke, cap = StrokeCap.Round),
                )
                drawArc(
                    color = practiceColor,
                    startAngle = -90f,
                    sweepAngle = 360f * animPractice,
                    useCenter = false,
                    topLeft = Offset(innerInset, innerInset),
                    size = Size(innerDiameter, innerDiameter),
                    style = Stroke(width = innerStroke, cap = StrokeCap.Round),
                )
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$conceptualPercent%",
                style = MaterialTheme.typography.headlineMedium,
                color = centerTextColor,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = "DSA LEARNED",
                style = MaterialTheme.typography.labelSmall,
                color = centerSubTextColor,
            )
        }
    }
}

@Composable
fun ConceptualStatusBadge(
    status: ConceptualStatus,
    modifier: Modifier = Modifier,
) {
    val (bg, fg) = when (status) {
        ConceptualStatus.COMPLETED -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        ConceptualStatus.IN_PROGRESS -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        ConceptualStatus.NEEDS_REVISION -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        ConceptualStatus.NOT_STARTED -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(999.dp),
    ) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            maxLines = 1,
        )
    }
}

@Composable
fun PracticeStatusBadge(
    status: PracticeStatus,
    modifier: Modifier = Modifier,
) {
    val (bg, fg) = when (status) {
        PracticeStatus.SOLVED -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        PracticeStatus.ATTEMPTED -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        PracticeStatus.NEEDS_REVISION -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        PracticeStatus.NOT_ATTEMPTED -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(999.dp),
    ) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            maxLines = 1,
        )
    }
}

@Composable
fun DifficultyBadge(difficulty: ProblemDifficulty, modifier: Modifier = Modifier) {
    val (bg, fg) = when (difficulty) {
        ProblemDifficulty.EASY -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        ProblemDifficulty.MEDIUM -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        ProblemDifficulty.HARD -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    }
    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(6.dp),
    ) {
        Text(
            text = difficulty.label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
        )
    }
}

@Composable
fun StatTile(
    label: String,
    value: String,
    accent: Color = MaterialTheme.colorScheme.primary,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
            )
            if (!subtitle.isNullOrBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (trailing != null) {
            Spacer(Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
fun ChapterCompletionCelebrationDialog(
    summary: ChapterSummary,
    overallPercent: Int,
    completedChaptersCount: Int,
    assessmentsEnabled: Boolean,
    onConfirmCompletion: () -> Unit,
    onTakeRevisionQuiz: () -> Unit,
    onPracticeChapter: () -> Unit,
    onGoToNextChapter: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val nextChapter = DsaCurriculumCatalog.getNextChapter(summary.chapter.id)
    val needsQuizFirst = assessmentsEnabled && !summary.assessmentPassed && !summary.completionConfirmed

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.EmojiEvents,
                contentDescription = "Chapter Milestone",
                tint = MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(36.dp),
            )
        },
        title = {
            Text(
                text = if (summary.status == ConceptualStatus.COMPLETED) {
                    "Chapter ${summary.chapter.number} Completed!"
                } else {
                    "All Lessons Finished!"
                },
                style = MaterialTheme.typography.headlineSmall,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Chapter ${summary.chapter.number} – ${summary.chapter.title}",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "Overall DSA Learning: $overallPercent% · Completed Chapters: $completedChaptersCount/18",
                    style = MaterialTheme.typography.bodyMedium,
                )
                if (needsQuizFirst) {
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Text(
                            text = "Pass the 3-question revision quiz to satisfy completion rules and officially mark this chapter Completed.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                } else if (!summary.completionConfirmed) {
                    Text(
                        text = "Confirm completion to lock in your milestone and advance to the next chapter.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                if (nextChapter != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        shape = MaterialTheme.shapes.small,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Next: Ch ${nextChapter.number} – ${nextChapter.title}",
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onTakeRevisionQuiz,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("celebration_quiz_button"),
                    ) {
                        Icon(Icons.Default.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Quiz", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onPracticeChapter,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("celebration_practice_button"),
                    ) {
                        Icon(Icons.Default.Code, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Practice", maxLines = 1)
                    }
                }
            }
        },
        confirmButton = {
            when {
                !summary.completionConfirmed && !needsQuizFirst -> {
                    Button(
                        onClick = onConfirmCompletion,
                        modifier = Modifier.testTag("confirm_chapter_completion_dialog_button"),
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Confirm Completed")
                    }
                }
                nextChapter != null -> {
                    Button(
                        onClick = { onGoToNextChapter(nextChapter.id) },
                        modifier = Modifier.testTag("go_next_chapter_button"),
                    ) {
                        Text("Start Chapter ${nextChapter.number}")
                    }
                }
                else -> {
                    Button(onClick = onDismiss) {
                        Text("Awesome!")
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close")
            }
        },
    )
}
