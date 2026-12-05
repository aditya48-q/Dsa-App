package com.example.model

enum class LearningPhase(val number: Int, val title: String, val subtitle: String) {
    PHASE_1(1, "Phase 1 · Foundations", "Complexity, Math, Bits & Recursion"),
    PHASE_2(2, "Phase 2 · Core Linear Structures", "Arrays, Strings, Search, Linked Lists & Stacks"),
    PHASE_3(3, "Phase 3 · Trees, Heaps & Graphs", "Sliding Window, Heaps, Greedy, Trees & Graph Basics"),
    PHASE_4(4, "Phase 4 · Advanced Algorithms", "Shortest Paths, Dynamic Programming & Tries");

    companion object {
        fun fromNumber(number: Int): LearningPhase =
            entries.firstOrNull { it.number == number } ?: PHASE_1
    }
}

data class LessonSection(
    val title: String,
    val body: String,
    val codeSnippet: String? = null,
)

data class LessonDef(
    val id: String,
    val chapterId: String,
    val orderIndex: Int,
    val title: String,
    val summary: String,
    val estimatedMinutes: Int,
    val timeComplexity: String,
    val spaceComplexity: String,
    val keyPattern: String,
    val sections: List<LessonSection>,
)

data class QuizQuestion(
    val id: String,
    val prompt: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
)

data class ChapterDef(
    val id: String,
    val number: Int,
    val phase: LearningPhase,
    val title: String,
    val subtitle: String,
    val prerequisites: List<String>,
    val lessons: List<LessonDef>,
    val quiz: List<QuizQuestion>,
)

enum class ProblemDifficulty(val label: String) {
    EASY("Easy"),
    MEDIUM("Medium"),
    HARD("Hard"),
}

data class PracticeProblemDef(
    val id: String,
    val leetCodeNumber: Int,
    val title: String,
    val chapterId: String,
    val subCategory: String,
    val difficulty: ProblemDifficulty,
    val url: String,
)
