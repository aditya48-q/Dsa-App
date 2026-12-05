package com.example.data

import com.example.model.ChapterDef
import com.example.model.LessonDef

object DsaCurriculumCatalog {
    val chapters: List<ChapterDef> = DsaCurriculumPart1.chapters + DsaCurriculumPart2.chapters

    val totalChapters: Int = chapters.size // 18

    val allLessons: List<LessonDef> = chapters.flatMap { it.lessons }

    val totalLessons: Int = allLessons.size

    private val chapterByIdMap: Map<String, ChapterDef> = chapters.associateBy { it.id }
    private val lessonByIdMap: Map<String, LessonDef> = allLessons.associateBy { it.id }

    fun getChapter(chapterId: String): ChapterDef? = chapterByIdMap[chapterId]

    fun getLesson(lessonId: String): LessonDef? = lessonByIdMap[lessonId]

    fun getNextChapter(chapterId: String): ChapterDef? {
        val idx = chapters.indexOfFirst { it.id == chapterId }
        return if (idx in 0 until chapters.lastIndex) chapters[idx + 1] else null
    }

    fun getNextLesson(lessonId: String): LessonDef? {
        val idx = allLessons.indexOfFirst { it.id == lessonId }
        return if (idx in 0 until allLessons.lastIndex) allLessons[idx + 1] else null
    }
}
