package com.zhuanjie.learnhelper.ui.screen

import com.zhuanjie.learnhelper.data.Question
import com.zhuanjie.learnhelper.data.QuizQuestionScope
import org.junit.Assert.assertEquals
import org.junit.Test

class QuizRestoreTest {

    @Test
    fun `restores by question identity in sequential order`() {
        val questions = questions(5)
        val order = (0 until 5).toList()

        assertEquals(2, restoreQuizIndex(questions, order, savedQuestionId = 3, savedProgress = 0))
        assertEquals(0, restoreQuizIndex(questions, order, savedQuestionId = 1, savedProgress = 4))
    }

    @Test
    fun `restores by question identity in random order`() {
        val questions = questions(4)
        val order = listOf(2, 0, 1, 3)

        // 题目 3 的原索引是 2，随机顺序中排在第 1 位
        assertEquals(0, restoreQuizIndex(questions, order, savedQuestionId = 3, savedProgress = 0))
        // 题目 1 的原索引是 0，随机顺序中排在第 2 位
        assertEquals(1, restoreQuizIndex(questions, order, savedQuestionId = 1, savedProgress = 0))
    }

    @Test
    fun `falls back to saved progress when question is missing`() {
        val questions = questions(5)
        val order = (0 until 5).toList()

        assertEquals(3, restoreQuizIndex(questions, order, savedQuestionId = 99, savedProgress = 3))
        assertEquals(0, restoreQuizIndex(questions, order, savedQuestionId = 0, savedProgress = 0))
    }

    @Test
    fun `coerces out-of-range progress`() {
        val questions = questions(3)
        val order = (0 until 3).toList()

        assertEquals(2, restoreQuizIndex(questions, order, savedQuestionId = 0, savedProgress = 99))
        assertEquals(0, restoreQuizIndex(questions, order, savedQuestionId = 0, savedProgress = -5))
    }

    @Test
    fun `restores saved question scope`() {
        assertEquals(QuizQuestionScope.JUDGMENT, restoreQuizQuestionScope("JUDGMENT"))
        assertEquals(QuizQuestionScope.JUDGMENT_CORRECT, restoreQuizQuestionScope("JUDGMENT_CORRECT"))
        assertEquals(QuizQuestionScope.MULTI_CHOICE_ALL, restoreQuizQuestionScope("MULTI_CHOICE_ALL"))
        assertEquals(QuizQuestionScope.MULTI_CHOICE_PARTIAL, restoreQuizQuestionScope("MULTI_CHOICE_PARTIAL"))
    }

    @Test
    fun `falls back to all questions for unknown or empty scope`() {
        assertEquals(QuizQuestionScope.ALL, restoreQuizQuestionScope(""))
        assertEquals(QuizQuestionScope.ALL, restoreQuizQuestionScope("UNKNOWN_SCOPE"))
    }

    private fun questions(count: Int): List<Question> = (1..count).map { number ->
        Question(
            number = number,
            question = "题目 $number",
            options = mapOf("A" to "甲", "B" to "乙"),
            answer = "A",
            dbId = number.toLong()
        )
    }
}