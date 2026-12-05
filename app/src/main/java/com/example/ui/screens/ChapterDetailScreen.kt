package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.PracticeProblemCatalog
import com.example.data.ProgressCalculator
import com.example.model.ChapterSummary
import com.example.model.ConceptualStatus
import com.example.model.LessonDef
import com.example.model.PracticeProgressDoc
import com.example.model.PracticeStatus
import com.example.model.TopicProgressDoc
import com.example.ui.components.ConceptualStatusBadge
import com.example.ui.components.DifficultyBadge
import com.example.ui.components.PracticeStatusBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatTile

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChapterDetailScreen(
    summary: ChapterSummary,
    topicsMap: Map<String, TopicProgressDoc>,
    practiceMap: Map<String, PracticeProgressDoc>,
    assessmentsEnabled: Boolean,
    onBack: () -> Unit,
    onOpenLesson: (lessonId: String) -> Unit,
    onUpdateTopicStatus: (lessonId: String, status: ConceptualStatus) -> Unit,
    onResetTopic: (lessonId: String) -> Unit,
    onConfirmChapterCompletion: () -> Unit,
    onOverrideChapterStatus: (ConceptualStatus, Boolean) -> Unit,
    onOpenQuiz: () -> Unit,
    onUpdatePracticeStatus: (problemId: String, status: PracticeStatus) -> Unit,
) {
    BackHandler(onBack = onBack)

    var showOverrideMenu by remember { mutableStateOf(false) }
    val chapterProblems = remember(summary.chapter.id) {
        PracticeProblemCatalog.forChapter(summary.chapter.id)
    }
    val uriHandler = LocalUriHandler.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Chapter ${summary.chapter.number} · ${summary.chapter.phase.title}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Text(
                            text = summary.chapter.title,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("chapter_detail_back")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    Box {
                        IconButton(
                            onClick = { showOverrideMenu = true },
                            modifier = Modifier.testTag("chapter_override_menu_button"),
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = "Manual Chapter Status Override")
                        }
                        DropdownMenu(
                            expanded = showOverrideMenu,
                            onDismissRequest = { showOverrideMenu = false },
                        ) {
                            ConceptualStatus.entries.forEach { st ->
                                DropdownMenuItem(
                                    text = { Text("Override: ${st.label}") },
                                    onClick = {
                                        showOverrideMenu = false
                                        onOverrideChapterStatus(st, true)
                                    },
                                )
                            }
                            if (summary.manualOverride) {
                                DropdownMenuItem(
                                    text = { Text("Clear Manual Override (Auto Rules)") },
                                    onClick = {
                                        showOverrideMenu = false
                                        onOverrideChapterStatus(ConceptualStatus.IN_PROGRESS, false)
                                    },
                                )
                            }
                        }
                    }
                },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // 1. Separate 4-Indicator Summary Grid (Section E)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = summary.chapter.subtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        ConceptualStatusBadge(status = summary.status)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StatTile(
                            label = "Lessons Studied",
                            value = "${summary.lessonsStudiedCount}/${summary.totalLessonsCount}",
                            icon = Icons.Default.MenuBook,
                            modifier = Modifier.weight(1f),
                        )
                        StatTile(
                            label = "Lessons Completed",
                            value = "${summary.lessonsCompletedCount}/${summary.totalLessonsCount}",
                            accent = MaterialTheme.colorScheme.secondary,
                            icon = Icons.Default.CheckCircle,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StatTile(
                            label = "Assessment",
                            value = if (summary.assessmentPassed) "Passed (${summary.assessmentBestScore}%)" else "Not Passed",
                            accent = if (summary.assessmentPassed) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary,
                            icon = Icons.Default.Quiz,
                            modifier = Modifier.weight(1f),
                        )
                        StatTile(
                            label = "Practice Solved",
                            value = "${summary.practiceSolvedCount}/${summary.practiceTotalCount} LC",
                            accent = MaterialTheme.colorScheme.secondary,
                            icon = Icons.Default.Code,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // 2. Chapter Completion Rules & Quiz Card (Section E)
            item {
                val allLessonsDone = summary.lessonsCompletedCount == summary.totalLessonsCount && summary.totalLessonsCount > 0
                val quizOk = !assessmentsEnabled || summary.assessmentPassed

                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Chapter Completion Checklist",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        RuleCheckRow("All required lessons marked Completed", allLessonsDone)
                        if (assessmentsEnabled) {
                            RuleCheckRow("Chapter revision assessment passed (67%+)", summary.assessmentPassed)
                        }
                        RuleCheckRow("Explicitly confirmed chapter completion", summary.completionConfirmed)
                        if (summary.manualOverride) {
                            Text(
                                text = "Manual status override is currently active.",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = onOpenQuiz,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("chapter_take_quiz_button"),
                            ) {
                                Icon(Icons.Default.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (summary.assessmentPassed) "Retake Quiz" else "Revision Quiz")
                            }
                            Button(
                                onClick = onConfirmChapterCompletion,
                                enabled = allLessonsDone && quizOk && !summary.completionConfirmed,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("confirm_chapter_button"),
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (summary.completionConfirmed) "Confirmed" else "Confirm Done")
                            }
                        }
                    }
                }
            }

            // 3. Topic-Level Lessons List (Section C)
            item {
                SectionHeader(
                    title = "Topics & Lessons (${summary.totalLessonsCount})",
                    subtitle = "Tap any topic to study; opening never auto-completes a lesson",
                )
            }

            items(summary.chapter.lessons, key = { it.id }) { lesson ->
                val progress = topicsMap[lesson.id]
                LessonTopicRow(
                    lesson = lesson,
                    progress = progress,
                    onOpen = { onOpenLesson(lesson.id) },
                    onSetStatus = { status -> onUpdateTopicStatus(lesson.id, status) },
                    onReset = { onResetTopic(lesson.id) },
                )
            }

            // 4. Separate Chapter Coding Practice Section
            if (chapterProblems.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(4.dp))
                    SectionHeader(
                        title = "Linked Practice Problems (${summary.practiceSolvedCount}/${chapterProblems.size})",
                        subtitle = "Striver's A2Z LeetCode problems — tracked separately from conceptual mastery",
                    )
                }

                items(chapterProblems, key = { it.id }) { prob ->
                    val status = practiceMap[prob.id]?.statusEnum() ?: PracticeStatus.NOT_ATTEMPTED
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    val next = when (status) {
                                        PracticeStatus.NOT_ATTEMPTED -> PracticeStatus.ATTEMPTED
                                        PracticeStatus.ATTEMPTED -> PracticeStatus.SOLVED
                                        PracticeStatus.SOLVED -> PracticeStatus.NEEDS_REVISION
                                        PracticeStatus.NEEDS_REVISION -> PracticeStatus.NOT_ATTEMPTED
                                    }
                                    onUpdatePracticeStatus(prob.id, next)
                                }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = "#${prob.leetCodeNumber}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    DifficultyBadge(prob.difficulty)
                                }
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    text = prob.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            PracticeStatusBadge(status = status)
                            IconButton(
                                onClick = { runCatching { uriHandler.openUri(prob.url) } },
                                modifier = Modifier.size(40.dp),
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = "Open ${prob.title} on LeetCode",
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RuleCheckRow(text: String, met: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = if (met) Icons.Default.CheckCircle else Icons.Default.WarningAmber,
            contentDescription = null,
            tint = if (met) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = if (met) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun LessonTopicRow(
    lesson: LessonDef,
    progress: TopicProgressDoc?,
    onOpen: () -> Unit,
    onSetStatus: (ConceptualStatus) -> Unit,
    onReset: () -> Unit,
) {
    val status = progress?.statusEnum() ?: ConceptualStatus.NOT_STARTED
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(
            width = 1.dp,
            color = when (status) {
                ConceptualStatus.COMPLETED -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)
                ConceptualStatus.NEEDS_REVISION -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)
                else -> MaterialTheme.colorScheme.outlineVariant
            },
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .testTag("lesson_row_${lesson.id}"),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${lesson.orderIndex}. ${lesson.title}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = lesson.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.testTag("lesson_menu_${lesson.id}"),
                    ) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Topic status actions")
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("Mark as Completed") },
                            onClick = { menuExpanded = false; onSetStatus(ConceptualStatus.COMPLETED) },
                        )
                        DropdownMenuItem(
                            text = { Text("Mark as In Progress") },
                            onClick = { menuExpanded = false; onSetStatus(ConceptualStatus.IN_PROGRESS) },
                        )
                        DropdownMenuItem(
                            text = { Text("Mark as Needs Revision") },
                            onClick = { menuExpanded = false; onSetStatus(ConceptualStatus.NEEDS_REVISION) },
                        )
                        DropdownMenuItem(
                            text = { Text("Reset Progress") },
                            leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = null) },
                            onClick = { menuExpanded = false; onReset() },
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ConceptualStatusBadge(status = status)
                    Text(
                        text = "${lesson.estimatedMinutes}m · ${lesson.timeComplexity}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if ((progress?.timeSpentSec ?: 0L) > 0L) {
                        Text(
                            text = "· ${ProgressCalculator.formatDuration(progress!!.timeSpentSec)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (status != ConceptualStatus.COMPLETED) {
                        OutlinedButton(
                            onClick = { onSetStatus(ConceptualStatus.COMPLETED) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("mark_complete_${lesson.id}"),
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Done", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    FilledTonalButton(
                        onClick = onOpen,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(2.dp))
                        Text("Study", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            if (progress != null && progress.lastSectionIndex > 0 && status != ConceptualStatus.COMPLETED) {
                val secFrac = ((progress.lastSectionIndex + 1).toFloat() / lesson.sections.size.coerceAtLeast(1)).coerceIn(0f, 1f)
                LinearProgressIndicator(
                    progress = { secFrac },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    strokeCap = StrokeCap.Round,
                )
            }
        }
    }
}
