package com.zhuanjie.learnhelper.data

/** 判断题标准答案的语义。 */
enum class JudgmentAnswer {
    CORRECT,
    WRONG
}

/** 刷题时可选择的题目范围。 */
enum class QuizQuestionScope {
    ALL,
    JUDGMENT,
    JUDGMENT_CORRECT,
    JUDGMENT_WRONG,
    MULTI_CHOICE,
    MULTI_CHOICE_ALL,
    MULTI_CHOICE_PARTIAL
}

private val correctJudgmentOptions = setOf("正确", "对", "√", "T", "TRUE", "是", "Y", "YES")
private val wrongJudgmentOptions = setOf("错误", "错", "×", "F", "FALSE", "否", "N", "NO")

private fun String.toJudgmentAnswerOrNull(): JudgmentAnswer? {
    return when (trim().uppercase()) {
        in correctJudgmentOptions -> JudgmentAnswer.CORRECT
        in wrongJudgmentOptions -> JudgmentAnswer.WRONG
        else -> null
    }
}

private data class JudgmentOptionKeys(
    val correct: String,
    val wrong: String
)

private fun Question.judgmentOptionKeysOrNull(): JudgmentOptionKeys? {
    if (isMultiChoice || options.size != 2) return null

    val semanticOptions = options.entries.mapNotNull { (key, value) ->
        value.toJudgmentAnswerOrNull()?.let { answer -> key.trim().uppercase() to answer }
    }
    if (semanticOptions.size != 2) return null

    val correctKey = semanticOptions.singleOrNull { it.second == JudgmentAnswer.CORRECT }?.first
        ?: return null
    val wrongKey = semanticOptions.singleOrNull { it.second == JudgmentAnswer.WRONG }?.first
        ?: return null
    if (correctKey == wrongKey) return null
    return JudgmentOptionKeys(correctKey, wrongKey)
}

/**
 * 是否为判断题。
 *
 * 现有导入器会把判断题保存为普通单选题，因此这里根据一真一假两个选项的语义识别，
 * 而不是仅检查 type 或选项数量，避免把普通二选一单选题误判为判断题。
 */
val Question.isJudgmentQuestion: Boolean
    get() = judgmentOptionKeysOrNull() != null

/**
 * 返回这道判断题的标准答案语义；答案缺失、无效或题目不是判断题时返回 null。
 */
val Question.judgmentAnswer: JudgmentAnswer?
    get() {
        val keys = judgmentOptionKeysOrNull() ?: return null
        return when (answer.trim().uppercase()) {
            keys.correct -> JudgmentAnswer.CORRECT
            keys.wrong -> JudgmentAnswer.WRONG
            else -> null
        }
    }

/**
 * 是否为“全选”多选题：正确答案覆盖了全部选项。
 */
val Question.isSelectAllMultiChoice: Boolean
    get() = isMultiChoice && options.isNotEmpty() && correctAnswerSet == options.keys

/** 按刷题范围筛选，并保持题库中的原始顺序。 */
fun List<Question>.filterByQuizQuestionScope(scope: QuizQuestionScope): List<Question> {
    return when (scope) {
        QuizQuestionScope.ALL -> this
        QuizQuestionScope.JUDGMENT -> filter { it.isJudgmentQuestion }
        QuizQuestionScope.JUDGMENT_CORRECT -> filter { it.judgmentAnswer == JudgmentAnswer.CORRECT }
        QuizQuestionScope.JUDGMENT_WRONG -> filter { it.judgmentAnswer == JudgmentAnswer.WRONG }
        QuizQuestionScope.MULTI_CHOICE -> filter { it.isMultiChoice }
        QuizQuestionScope.MULTI_CHOICE_ALL -> filter { it.isSelectAllMultiChoice }
        QuizQuestionScope.MULTI_CHOICE_PARTIAL -> filter { it.isMultiChoice && !it.isSelectAllMultiChoice }
    }
}
