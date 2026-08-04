package com.zhuanjie.learnhelper.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuizQuestionScopeTest {

    @Test
    fun `recognizes canonical correct and wrong judgment answers`() {
        val correct = question(1, linkedMapOf("A" to "正确", "B" to "错误"), "A")
        val wrong = question(2, linkedMapOf("A" to "正确", "B" to "错误"), "B")

        assertTrue(correct.isJudgmentQuestion)
        assertEquals(JudgmentAnswer.CORRECT, correct.judgmentAnswer)
        assertTrue(wrong.isJudgmentQuestion)
        assertEquals(JudgmentAnswer.WRONG, wrong.judgmentAnswer)
    }

    @Test
    fun `uses option semantics instead of hard-coded answer keys`() {
        val correct = question(1, linkedMapOf("X" to " 错误 ", "Y" to " 正确 "), "y")
        val wrong = correct.copy(number = 2, answer = "x")

        assertEquals(JudgmentAnswer.CORRECT, correct.judgmentAnswer)
        assertEquals(JudgmentAnswer.WRONG, wrong.judgmentAnswer)
    }

    @Test
    fun `supports common true and false option labels only when they form a pair`() {
        val yesNo = question(1, linkedMapOf("A" to "是", "B" to "否"), "A")
        val incompletePair = question(2, linkedMapOf("A" to "是", "B" to "不知道"), "A")

        assertTrue(yesNo.isJudgmentQuestion)
        assertEquals(JudgmentAnswer.CORRECT, yesNo.judgmentAnswer)
        assertFalse(incompletePair.isJudgmentQuestion)
        assertNull(incompletePair.judgmentAnswer)
    }

    @Test
    fun `does not misclassify ordinary two-option or multi-choice questions`() {
        val ordinary = question(1, linkedMapOf("A" to "保留", "B" to "删除"), "A")
        val multi = question(
            2,
            linkedMapOf("A" to "正确", "B" to "错误"),
            "AB",
            type = "multi"
        )
        val threeOptions = question(
            3,
            linkedMapOf("A" to "正确", "B" to "错误", "C" to "无法判断"),
            "A"
        )

        assertFalse(ordinary.isJudgmentQuestion)
        assertFalse(multi.isJudgmentQuestion)
        assertFalse(threeOptions.isJudgmentQuestion)
    }

    @Test
    fun `rejects option keys that collide after normalization`() {
        val duplicateKeys = question(
            1,
            linkedMapOf("A" to "正确", " a " to "错误"),
            "A"
        )

        assertFalse(duplicateKeys.isJudgmentQuestion)
        assertNull(duplicateKeys.judgmentAnswer)
    }

    @Test
    fun `keeps a malformed judgment question out of answer-specific scopes`() {
        val malformed = question(1, linkedMapOf("A" to "正确", "B" to "错误"), "C")

        assertTrue(malformed.isJudgmentQuestion)
        assertNull(malformed.judgmentAnswer)
        assertEquals(listOf(malformed), listOf(malformed).filterByQuizQuestionScope(QuizQuestionScope.JUDGMENT))
        assertTrue(listOf(malformed).filterByQuizQuestionScope(QuizQuestionScope.JUDGMENT_CORRECT).isEmpty())
        assertTrue(listOf(malformed).filterByQuizQuestionScope(QuizQuestionScope.JUDGMENT_WRONG).isEmpty())
    }

    @Test
    fun `filters correct and wrong judgments independently and preserves order`() {
        val ordinary = question(1, linkedMapOf("A" to "保留", "B" to "删除"), "A")
        val wrongFirst = question(2, linkedMapOf("A" to "正确", "B" to "错误"), "B")
        val correctFirst = question(3, linkedMapOf("A" to "正确", "B" to "错误"), "A")
        val wrongSecond = question(4, linkedMapOf("A" to "正确", "B" to "错误"), "B")
        val correctSecond = question(5, linkedMapOf("A" to "正确", "B" to "错误"), "A")
        val questions = listOf(ordinary, wrongFirst, correctFirst, wrongSecond, correctSecond)

        assertEquals(
            listOf(wrongFirst, correctFirst, wrongSecond, correctSecond),
            questions.filterByQuizQuestionScope(QuizQuestionScope.JUDGMENT)
        )
        assertEquals(
            listOf(correctFirst, correctSecond),
            questions.filterByQuizQuestionScope(QuizQuestionScope.JUDGMENT_CORRECT)
        )
        assertEquals(
            listOf(wrongFirst, wrongSecond),
            questions.filterByQuizQuestionScope(QuizQuestionScope.JUDGMENT_WRONG)
        )
        assertEquals(questions, questions.filterByQuizQuestionScope(QuizQuestionScope.ALL))
    }

    @Test
    fun `structured text import remains compatible with judgment filtering`() {
        val questions = StructuredQuestionParser.parse(
            """
            判断题
            1、第一题
            答案：正确
            2、第二题
            答案：错误
            """.trimIndent()
        )

        assertEquals(listOf(1), questions.filterByQuizQuestionScope(QuizQuestionScope.JUDGMENT_CORRECT).map { it.number })
        assertEquals(listOf(2), questions.filterByQuizQuestionScope(QuizQuestionScope.JUDGMENT_WRONG).map { it.number })
    }

    @Test
    fun `recognizes select-all multi-choice questions`() {
        val selectAll = question(1, linkedMapOf("A" to "甲", "B" to "乙", "C" to "丙"), "ABC", type = "multi")
        val partial = question(2, linkedMapOf("A" to "甲", "B" to "乙", "C" to "丙"), "AB", type = "multi")
        val single = question(3, linkedMapOf("A" to "甲", "B" to "乙"), "A")

        assertTrue(selectAll.isMultiChoice)
        assertTrue(selectAll.isSelectAllMultiChoice)
        assertTrue(partial.isMultiChoice)
        assertFalse(partial.isSelectAllMultiChoice)
        assertFalse(single.isSelectAllMultiChoice)
    }

    @Test
    fun `filters select-all and partial multi-choice questions independently`() {
        val ordinary = question(1, linkedMapOf("A" to "保留", "B" to "删除"), "A")
        val selectAllFirst = question(2, linkedMapOf("A" to "甲", "B" to "乙", "C" to "丙"), "ABC", type = "multi")
        val partialFirst = question(3, linkedMapOf("A" to "甲", "B" to "乙", "C" to "丙"), "AC", type = "multi")
        val selectAllSecond = question(4, linkedMapOf("A" to "甲", "B" to "乙", "C" to "丙"), "BAC", type = "multi")
        val questions = listOf(ordinary, selectAllFirst, partialFirst, selectAllSecond)

        assertEquals(
            listOf(selectAllFirst, partialFirst, selectAllSecond),
            questions.filterByQuizQuestionScope(QuizQuestionScope.MULTI_CHOICE)
        )
        assertEquals(
            listOf(selectAllFirst, selectAllSecond),
            questions.filterByQuizQuestionScope(QuizQuestionScope.MULTI_CHOICE_ALL)
        )
        assertEquals(
            listOf(partialFirst),
            questions.filterByQuizQuestionScope(QuizQuestionScope.MULTI_CHOICE_PARTIAL)
        )
    }

    @Test
    fun `keeps multi-choice scopes independent from judgment scopes`() {
        val judgment = question(1, linkedMapOf("A" to "正确", "B" to "错误"), "A")
        val multi = question(2, linkedMapOf("A" to "甲", "B" to "乙"), "AB", type = "multi")
        val questions = listOf(judgment, multi)

        assertEquals(listOf(judgment), questions.filterByQuizQuestionScope(QuizQuestionScope.JUDGMENT))
        assertEquals(listOf(multi), questions.filterByQuizQuestionScope(QuizQuestionScope.MULTI_CHOICE_ALL))
        assertTrue(questions.filterByQuizQuestionScope(QuizQuestionScope.MULTI_CHOICE_PARTIAL).isEmpty())
    }

    private fun question(
        number: Int,
        options: Map<String, String>,
        answer: String,
        type: String = "single"
    ) = Question(
        number = number,
        question = "题目 $number",
        options = options,
        answer = answer,
        type = type,
        dbId = number.toLong()
    )
}
