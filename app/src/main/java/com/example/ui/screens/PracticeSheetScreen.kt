package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.example.data.DsaCurriculumCatalog
import com.example.data.PracticeProblemCatalog
import com.example.model.OverallJourneySnapshot
import com.example.model.PracticeProblemDef
import com.example.model.PracticeProgressDoc
import com.example.model.PracticeStatus
import com.example.model.ProblemDifficulty
import com.example.ui.components.DifficultyBadge
import com.example.ui.components.PracticeStatusBadge
import com.example.ui.components.SectionHeader

@Composable
fun PracticeSheetScreen(
    snapshot: OverallJourneySnapshot,
    practiceMap: Map<String, PracticeProgressDoc>,
    initialChapterFilter: String?,
    onConsumeInitialChapterFilter: () -> Unit,
    onUpdatePracticeStatus: (problemId: String, chapterId: String, status: PracticeStatus, notes: String?) -> Unit,
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedDifficulty by remember { mutableStateOf<ProblemDifficulty?>(null) }
    var selectedStatus by remember { mutableStateOf<PracticeStatus?>(null) }
    var selectedChapterId by remember { mutableStateOf<String?>(null) }
    var editingNotesProblem by remember { mutableStateOf<PracticeProblemDef?>(null) }

    LaunchedEffect(initialChapterFilter) {
        if (initialChapterFilter != null) {
            selectedChapterId = initialChapterFilter
            onConsumeInitialChapterFilter()
        }
    }

    val uriHandler = LocalUriHandler.current

    val filteredProblems = remember(
        searchQuery,
        selectedDifficulty,
        selectedStatus,
        selectedChapterId,
        practiceMap,
    ) {
        val query = searchQuery.trim().lowercase()
        PracticeProblemCatalog.problems.filter { problem ->
            val currentStatus = practiceMap[problem.id]?.statusEnum() ?: PracticeStatus.NOT_ATTEMPTED
            val matchesDifficulty = selectedDifficulty == null || problem.difficulty == selectedDifficulty
            val matchesStatus = selectedStatus == null || currentStatus == selectedStatus
            val matchesChapter = selectedChapterId == null || problem.chapterId == selectedChapterId
            val matchesQuery = query.isEmpty() ||
                problem.title.lowercase().contains(query) ||
                problem.subCategory.lowercase().contains(query) ||
                problem.leetCodeNumber.toString().contains(query)
            matchesDifficulty && matchesStatus && matchesChapter && matchesQuery
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("practice_sheet_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SectionHeader(
                title = "Striver's A2Z Practice Sheet",
                subtitle = "${snapshot.practiceSolved} / ${snapshot.totalPracticeProblems} LeetCode problems solved (${snapshot.practicePercent}%)",
            )
        }

        // Dual-track clarity banner
        item {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Code,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Coding Practice Progress",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Text(
                            text = "${snapshot.practicePercent}%",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                    LinearProgressIndicator(
                        progress = { (snapshot.practicePercent / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = MaterialTheme.colorScheme.secondary,
                        trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
                        strokeCap = StrokeCap.Round,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "Solved: ${snapshot.practiceSolved} · Attempted: ${snapshot.practiceAttempted} · Revise: ${snapshot.practiceNeedsRevision}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp),
                        )
                        Text(
                            text = "Tracked separately from Conceptual DSA (${snapshot.overallLearningPercent}%). Solving problems never auto-completes chapters.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        // Search input
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("practice_search_input"),
                placeholder = { Text("Search by title, pattern, or LC # (e.g., 146, Kadane)") },
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = "Search problems")
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Clear, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                shape = MaterialTheme.shapes.medium,
            )
        }

        // Difficulty + Status filters
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = selectedDifficulty == null,
                        onClick = { selectedDifficulty = null },
                        label = { Text("All Levels") },
                        modifier = Modifier.testTag("practice_filter_diff_all"),
                    )
                    ProblemDifficulty.entries.forEach { diff ->
                        FilterChip(
                            selected = selectedDifficulty == diff,
                            onClick = { selectedDifficulty = if (selectedDifficulty == diff) null else diff },
                            label = { Text(diff.label) },
                            modifier = Modifier.testTag("practice_filter_diff_${diff.name.lowercase()}"),
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = selectedStatus == null,
                        onClick = { selectedStatus = null },
                        label = { Text("Any Status") },
                        modifier = Modifier.testTag("practice_filter_status_all"),
                    )
                    PracticeStatus.entries.forEach { st ->
                        FilterChip(
                            selected = selectedStatus == st,
                            onClick = { selectedStatus = if (selectedStatus == st) null else st },
                            label = { Text(st.label) },
                            modifier = Modifier.testTag("practice_filter_status_${st.name.lowercase()}"),
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = selectedChapterId == null,
                        onClick = { selectedChapterId = null },
                        label = { Text("All 18 Chapters") },
                        modifier = Modifier.testTag("practice_filter_chapter_all"),
                    )
                    DsaCurriculumCatalog.chapters.forEach { ch ->
                        FilterChip(
                            selected = selectedChapterId == ch.id,
                            onClick = { selectedChapterId = if (selectedChapterId == ch.id) null else ch.id },
                            label = { Text("Ch ${ch.number}") },
                            modifier = Modifier.testTag("practice_filter_chapter_${ch.id}"),
                        )
                    }
                }
            }
        }

        item {
            Text(
                text = "Showing ${filteredProblems.size} of ${PracticeProblemCatalog.problems.size} problems",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (filteredProblems.isEmpty()) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "No matching problems",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = "Try clearing one of your active filters or search terms.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        TextButton(
                            onClick = {
                                searchQuery = ""
                                selectedDifficulty = null
                                selectedStatus = null
                                selectedChapterId = null
                            },
                            modifier = Modifier.testTag("practice_reset_filters_button"),
                        ) {
                            Text("Reset Filters")
                        }
                    }
                }
            }
        } else {
            items(filteredProblems, key = { it.id }) { problem ->
                val doc = practiceMap[problem.id]
                val status = doc?.statusEnum() ?: PracticeStatus.NOT_ATTEMPTED
                val notes = doc?.notes.orEmpty()
                val chapterNum = DsaCurriculumCatalog.getChapter(problem.chapterId)?.number ?: 0

                PracticeProblemRowCard(
                    problem = problem,
                    chapterNumber = chapterNum,
                    status = status,
                    notes = notes,
                    onUpdateStatus = { newStatus ->
                        onUpdatePracticeStatus(problem.id, problem.chapterId, newStatus, null)
                    },
                    onEditNotes = { editingNotesProblem = problem },
                    onOpenExternal = {
                        runCatching { uriHandler.openUri(problem.url) }
                    },
                )
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    editingNotesProblem?.let { problem ->
        val existingDoc = practiceMap[problem.id]
        val currentStatus = existingDoc?.statusEnum() ?: PracticeStatus.NOT_ATTEMPTED
        var draftNotes by remember(problem.id) { mutableStateOf(existingDoc?.notes.orEmpty()) }

        AlertDialog(
            onDismissRequest = { editingNotesProblem = null },
            title = {
                Text(
                    text = "Notes · #${problem.leetCodeNumber} ${problem.title}",
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Capture key intuition, edge cases, or time/space complexity for revision.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = draftNotes,
                        onValueChange = { if (it.length <= 1500) draftNotes = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .testTag("practice_notes_input"),
                        placeholder = { Text("e.g., Monotonic deque O(n) time, O(k) space...") },
                        maxLines = 6,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdatePracticeStatus(problem.id, problem.chapterId, currentStatus, draftNotes.trim())
                        editingNotesProblem = null
                    },
                    modifier = Modifier.testTag("practice_notes_save_button"),
                ) {
                    Text("Save Notes")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingNotesProblem = null }) {
                    Text("Cancel")
                }
            },
        )
    }
}

@Composable
private fun PracticeProblemRowCard(
    problem: PracticeProblemDef,
    chapterNumber: Int,
    status: PracticeStatus,
    notes: String,
    onUpdateStatus: (PracticeStatus) -> Unit,
    onEditNotes: () -> Unit,
    onOpenExternal: () -> Unit,
) {
    var statusMenuOpen by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("practice_problem_card_${problem.id}"),
        color = MaterialTheme.colorScheme.surface,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(
            width = 1.dp,
            color = if (status == PracticeStatus.SOLVED) {
                MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            },
        ),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = {
                        val next = if (status == PracticeStatus.SOLVED) {
                            PracticeStatus.NOT_ATTEMPTED
                        } else {
                            PracticeStatus.SOLVED
                        }
                        onUpdateStatus(next)
                    },
                    modifier = Modifier.testTag("practice_toggle_${problem.id}"),
                ) {
                    Icon(
                        imageVector = when (status) {
                            PracticeStatus.SOLVED -> Icons.Default.CheckCircle
                            PracticeStatus.NEEDS_REVISION -> Icons.Default.WarningAmber
                            PracticeStatus.ATTEMPTED -> Icons.Default.Refresh
                            PracticeStatus.NOT_ATTEMPTED -> Icons.Default.RadioButtonUnchecked
                        },
                        contentDescription = "Toggle problem solved status",
                        tint = when (status) {
                            PracticeStatus.SOLVED -> MaterialTheme.colorScheme.secondary
                            PracticeStatus.NEEDS_REVISION -> MaterialTheme.colorScheme.tertiary
                            PracticeStatus.ATTEMPTED -> MaterialTheme.colorScheme.primary
                            PracticeStatus.NOT_ATTEMPTED -> MaterialTheme.colorScheme.outline
                        },
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "#${problem.leetCodeNumber}  ${problem.title}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "Ch $chapterNumber · ${problem.subCategory}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                IconButton(
                    onClick = onEditNotes,
                    modifier = Modifier.testTag("practice_notes_btn_${problem.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Default.EditNote,
                        contentDescription = "Edit problem notes",
                        tint = if (notes.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }

                IconButton(
                    onClick = onOpenExternal,
                    modifier = Modifier.testTag("practice_open_lc_${problem.id}"),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                        contentDescription = "Open on LeetCode",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                DifficultyBadge(difficulty = problem.difficulty)

                Box {
                    PracticeStatusBadge(
                        status = status,
                        modifier = Modifier
                            .clickable { statusMenuOpen = true }
                            .testTag("practice_status_chip_${problem.id}"),
                    )
                    DropdownMenu(
                        expanded = statusMenuOpen,
                        onDismissRequest = { statusMenuOpen = false },
                    ) {
                        PracticeStatus.entries.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.label) },
                                onClick = {
                                    statusMenuOpen = false
                                    onUpdateStatus(option)
                                },
                            )
                        }
                    }
                }
            }

            if (notes.isNotBlank()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = MaterialTheme.shapes.small,
                ) {
                    Text(
                        text = notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}
