package com.zhuanjie.learnhelper.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.zhuanjie.learnhelper.data.AnswerRecord
import com.zhuanjie.learnhelper.data.BankManager
import com.zhuanjie.learnhelper.data.PreferenceManager
import com.zhuanjie.learnhelper.data.Question
import com.zhuanjie.learnhelper.data.QuestionBank
import com.zhuanjie.learnhelper.data.QuizQuestionScope
import com.zhuanjie.learnhelper.data.QuizResult
import com.zhuanjie.learnhelper.data.filterByQuizQuestionScope
import com.zhuanjie.learnhelper.data.isJudgmentQuestion
import com.zhuanjie.learnhelper.data.judgmentAnswer
import com.zhuanjie.learnhelper.data.isSelectAllMultiChoice
import com.zhuanjie.learnhelper.data.JudgmentAnswer
import com.zhuanjie.learnhelper.data.db.AppDatabase
import com.zhuanjie.learnhelper.data.db.FavoriteQuestionEntity
import com.zhuanjie.learnhelper.data.SnowflakeId
import com.zhuanjie.learnhelper.data.db.WrongAnswerEntity
import com.zhuanjie.learnhelper.ui.theme.LearnHelperTheme

private fun quizQuestionScopeLabel(scope: QuizQuestionScope): String = when (scope) {
    QuizQuestionScope.ALL -> "全部题目"
    QuizQuestionScope.JUDGMENT -> "全部判断题"
    QuizQuestionScope.JUDGMENT_CORRECT -> "答案为“正确”"
    QuizQuestionScope.JUDGMENT_WRONG -> "答案为“错误”"
    QuizQuestionScope.MULTI_CHOICE -> "全部多选题"
    QuizQuestionScope.MULTI_CHOICE_ALL -> "答案为“全选”"
    QuizQuestionScope.MULTI_CHOICE_PARTIAL -> "答案为“非全选”"
}

/**
 * 按题目身份恢复刷题位置：优先定位上次题目在当前顺序中的位置，
 * 找不到时退回保存的进度索引（兼容旧版本只保存索引的情况）。
 */
internal fun restoreQuizIndex(
    questions: List<Question>,
    order: List<Int>,
    savedQuestionId: Long,
    savedProgress: Int
): Int {
    if (savedQuestionId != 0L) {
        val questionIndex = questions.indexOfFirst { it.dbId == savedQuestionId }
        if (questionIndex >= 0) {
            val displayPosition = order.indexOf(questionIndex)
            if (displayPosition >= 0) return displayPosition
        }
    }
    return savedProgress.coerceIn(0, questions.size - 1)
}

/**
 * 恢复刷题题目范围：旧版本没有保存过范围时回退到「全部题目」。
 */
internal fun restoreQuizQuestionScope(savedName: String): QuizQuestionScope {
    return QuizQuestionScope.entries.firstOrNull { it.name == savedName } ?: QuizQuestionScope.ALL
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizScreen(
    questions: List<Question>,
    prefManager: PreferenceManager,
    isReviewMode: Boolean = false,
    reviewTitle: String = "错题复习",
    onOpenAiChat: (Question) -> Unit,
    onBack: (() -> Unit)? = null,
    onFinish: ((QuizResult) -> Unit)? = null,
    onEditQuestion: ((Question) -> Unit)? = null,
    onDeleteQuestion: ((Question) -> Unit)? = null,
    banks: List<QuestionBank> = emptyList(),
    activeBankId: String = "",
    onSwitchBank: ((String) -> Unit)? = null
) {
    if (questions.isEmpty()) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text(if (isReviewMode) reviewTitle else "刷题") },
                    navigationIcon = {
                        if (isReviewMode && onBack != null) {
                            IconButton(onClick = onBack) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回")
                            }
                        }
                    }
                )
            }
        ) { padding ->
            Column(
                modifier = Modifier.fillMaxSize().padding(padding).padding(32.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    if (isReviewMode) "当前列表为空，继续加油!" else "暂无题目",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        return
    }

    val context = LocalContext.current
    val db = remember { AppDatabase.getInstance(context) }
    val wrongAnswerDao = remember { db.wrongAnswerDao() }
    val customExplanationDao = remember { db.customExplanationDao() }
    val favoriteQuestionDao = remember { db.favoriteQuestionDao() }

    var questionScope by rememberSaveable(activeBankId, isReviewMode) {
        mutableStateOf(
            if (isReviewMode) QuizQuestionScope.ALL
            else restoreQuizQuestionScope(prefManager.quizQuestionScopeName)
        )
    }
    val requestedQuestions = remember(questions, questionScope) {
        questions.filterByQuizQuestionScope(questionScope)
    }
    val effectiveQuestionScope = if (
        questionScope != QuizQuestionScope.ALL && requestedQuestions.isEmpty()
    ) QuizQuestionScope.ALL else questionScope
    val activeQuestions = if (effectiveQuestionScope == questionScope) requestedQuestions else questions

    var isRandomMode by rememberSaveable { mutableStateOf(if (isReviewMode) false else prefManager.quizIsRandomMode) }
    var isReciteMode by rememberSaveable { mutableStateOf(if (isReviewMode) false else prefManager.quizIsReciteMode) }
    var randomSeed by rememberSaveable { mutableStateOf(prefManager.ensureQuizRandomSeed()) }
    var questionOrder by remember(randomSeed, isRandomMode, activeQuestions) {
        mutableStateOf(
            if (isRandomMode) activeQuestions.indices.toList().shuffled(kotlin.random.Random(randomSeed))
            else activeQuestions.indices.toList()
        )
    }
    var currentIndex by rememberSaveable(activeBankId, isReviewMode) {
        mutableIntStateOf(
            if (isReviewMode) 0
            else restoreQuizIndex(
                questions = activeQuestions,
                order = questionOrder,
                savedQuestionId = prefManager.quizCurrentQuestionId,
                savedProgress = prefManager.quizProgress
            )
        )
    }
    var showFinishDialog by remember { mutableStateOf(false) }
    var showCatalog by remember { mutableStateOf(false) }
    // Pending mode switch: "random" or "sequential", confirmed after dialog
    var pendingSwitch by remember { mutableStateOf<String?>(null) }
    var pendingQuestionScope by remember { mutableStateOf<QuizQuestionScope?>(null) }
    var pendingBankId by remember { mutableStateOf<String?>(null) }

    // Unified answer state: supports both single and multi choice
    var selectedOptions by remember(activeBankId, isReviewMode) { mutableStateOf<Set<String>>(emptySet()) }
    var hasSubmitted by remember(activeBankId, isReviewMode) { mutableStateOf(false) }

    // Session answer tracking: questionDbId -> userAnswer string
    var sessionAnswers by remember(activeBankId, isReviewMode) { mutableStateOf<Map<Long, String>>(emptyMap()) }

    val safeIndex = currentIndex.coerceIn(0, activeQuestions.size - 1)
    val actualIndex = questionOrder.getOrElse(safeIndex) { 0 }.coerceIn(0, activeQuestions.size - 1)
    val question = activeQuestions[actualIndex]

    // Read from Room DB instead of SharedPreferences
    var customExplanation by remember { mutableStateOf<String?>(null) }
    var isInWrongBook by remember { mutableStateOf(false) }
    var isFavorite by remember { mutableStateOf(false) }

    LaunchedEffect(question.dbId) {
        customExplanation = customExplanationDao.findByQuestionId(question.dbId)?.content
        isInWrongBook = wrongAnswerDao.exists(question.dbId)
        isFavorite = favoriteQuestionDao.exists(question.dbId)
    }

    // Restore state when navigating to a previously answered question
    LaunchedEffect(question.dbId) {
        val prev = sessionAnswers[question.dbId]
        if (prev != null) {
            selectedOptions = prev.map { it.toString() }.toSet()
            hasSubmitted = true
        } else {
            selectedOptions = emptySet()
            hasSubmitted = false
        }
    }

    LaunchedEffect(safeIndex) {
        if (!isReviewMode) {
            prefManager.quizCurrentQuestionId = question.dbId
            prefManager.quizProgress = safeIndex
        }
    }

    fun userAnswerStr(): String = selectedOptions.sorted().joinToString("")

    fun isCorrectAnswer(): Boolean = userAnswerStr() == question.correctAnswerSet.joinToString("")

    fun submitAnswer() {
        if (hasSubmitted || selectedOptions.isEmpty()) return
        hasSubmitted = true
        val ansStr = userAnswerStr()
        sessionAnswers = sessionAnswers + (question.dbId to ansStr)
        if (!isCorrectAnswer()) {
            if (!wrongAnswerDao.exists(question.dbId)) {
                wrongAnswerDao.insert(WrongAnswerEntity(id = SnowflakeId.next(), questionId = question.dbId))
            }
            isInWrongBook = true
        } else if (isReviewMode) {
            wrongAnswerDao.deleteByQuestionId(question.dbId)
            isInWrongBook = false
        }
    }

    fun goToQuestion(newIndex: Int) {
        currentIndex = newIndex
        // State will be restored in LaunchedEffect
    }

    fun buildResult(): QuizResult {
        val records = sessionAnswers.mapNotNull { (qDbId, userAnswer) ->
            val q = activeQuestions.find { it.dbId == qDbId } ?: return@mapNotNull null
            AnswerRecord(q, userAnswer, userAnswer == q.correctAnswerSet.joinToString(""))
        }
        return QuizResult(records)
    }

    fun sessionCorrectCount(): Int = sessionAnswers.count { (qDbId, answer) ->
        activeQuestions.find { it.dbId == qDbId }
            ?.correctAnswerSet
            ?.joinToString("") == answer
    }

    fun resetQuizSession() {
        currentIndex = 0
        if (!isReviewMode) {
            prefManager.quizProgress = 0
            prefManager.quizCurrentQuestionId = 0
        }
        sessionAnswers = emptyMap()
        selectedOptions = emptySet()
        hasSubmitted = false
    }

    fun toggleFavorite() {
        isFavorite = if (isFavorite) {
            favoriteQuestionDao.deleteByQuestionId(question.dbId)
            false
        } else {
            favoriteQuestionDao.insert(
                FavoriteQuestionEntity(id = SnowflakeId.next(), questionId = question.dbId)
            )
            true
        }
    }

    fun doSwitchToRandom() {
        isRandomMode = true
        prefManager.quizIsRandomMode = true
        val newSeed = System.nanoTime()
        randomSeed = newSeed
        prefManager.quizRandomSeed = newSeed
        resetQuizSession()
    }

    fun doSwitchToSequential() {
        isRandomMode = false
        prefManager.quizIsRandomMode = false
        resetQuizSession()
    }

    fun doSwitchQuestionScope(scope: QuizQuestionScope) {
        questionScope = scope
        prefManager.quizQuestionScopeName = scope.name
        resetQuizSession()
    }

    fun doSwitchBank(bankId: String) {
        questionScope = QuizQuestionScope.ALL
        prefManager.quizQuestionScopeName = QuizQuestionScope.ALL.name
        resetQuizSession()
        onSwitchBank?.invoke(bankId)
    }

    fun trySwitch(target: String) {
        if (sessionAnswers.isNotEmpty()) {
            pendingSwitch = target
        } else {
            if (target == "random") doSwitchToRandom() else doSwitchToSequential()
        }
    }

    fun trySwitchQuestionScope(scope: QuizQuestionScope) {
        if (scope == effectiveQuestionScope) return
        if (sessionAnswers.isNotEmpty()) {
            pendingQuestionScope = scope
        } else {
            doSwitchQuestionScope(scope)
        }
    }

    fun trySwitchBank(bankId: String) {
        if (bankId == activeBankId) return
        if (sessionAnswers.isNotEmpty()) {
            pendingBankId = bankId
        } else {
            doSwitchBank(bankId)
        }
    }

    LaunchedEffect(effectiveQuestionScope, questionScope) {
        if (effectiveQuestionScope != questionScope) {
            questionScope = effectiveQuestionScope
            prefManager.quizQuestionScopeName = effectiveQuestionScope.name
            resetQuizSession()
        }
    }

    var showBankDropdown by remember { mutableStateOf(false) }

    // Resolve display name for active bank
    val activeBankName = when {
        isReviewMode -> reviewTitle
        activeBankId == BankManager.MIXED_ID -> "混合模式"
        else -> banks.find { it.id == activeBankId }?.name ?: "刷题"
    }

    val judgmentQuestionCount = remember(questions) { questions.count { it.isJudgmentQuestion } }
    val correctJudgmentCount = remember(questions) {
        questions.count { it.judgmentAnswer == JudgmentAnswer.CORRECT }
    }
    val wrongJudgmentCount = remember(questions) {
        questions.count { it.judgmentAnswer == JudgmentAnswer.WRONG }
    }
    val multiChoiceCount = remember(questions) { questions.count { it.isMultiChoice } }
    val selectAllMultiChoiceCount = remember(questions) { questions.count { it.isSelectAllMultiChoice } }
    val partialMultiChoiceCount = remember(questions) {
        questions.count { it.isMultiChoice && !it.isSelectAllMultiChoice }
    }
    var showQuestionScopeMenu by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    if (!isReviewMode && banks.size > 1 && onSwitchBank != null) {
                        // Clickable dropdown title
                        Row(
                            modifier = Modifier.clickable { showBankDropdown = true },
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(activeBankName, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                            Icon(Icons.Default.ArrowDropDown, contentDescription = "切换题库")
                            DropdownMenu(
                                expanded = showBankDropdown,
                                onDismissRequest = { showBankDropdown = false }
                            ) {
                                banks.forEach { bank ->
                                    DropdownMenuItem(
                                        text = { Text(bank.name) },
                                        onClick = {
                                            showBankDropdown = false
                                            trySwitchBank(bank.id)
                                        },
                                        trailingIcon = {
                                            if (bank.id == activeBankId) Text("*", fontWeight = FontWeight.Bold)
                                        }
                                    )
                                }
                                DropdownMenuItem(
                                    text = { Text("混合模式") },
                                    onClick = {
                                        showBankDropdown = false
                                        trySwitchBank(BankManager.MIXED_ID)
                                    },
                                    trailingIcon = {
                                        if (activeBankId == BankManager.MIXED_ID) Text("*", fontWeight = FontWeight.Bold)
                                    }
                                )
                            }
                        }
                    } else {
                        Text(activeBankName)
                    }
                },
                navigationIcon = {
                    if (isReviewMode && onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "返回")
                        }
                    }
                },
                actions = {
                    // 目录：题目导航/跳转
                    IconButton(onClick = { showCatalog = true }) {
                        Icon(Icons.Default.Menu, contentDescription = "目录")
                    }
                    if (!isReviewMode) {
                        // Order dropdown: 随机/顺序
                        var showOrderMenu by remember { mutableStateOf(false) }
                        TextButton(onClick = { showOrderMenu = true }) {
                            Text(if (isRandomMode) "随机" else "顺序", style = MaterialTheme.typography.labelLarge)
                            Icon(Icons.Default.ArrowDropDown, null, modifier = Modifier.size(18.dp))
                            DropdownMenu(expanded = showOrderMenu, onDismissRequest = { showOrderMenu = false }) {
                                DropdownMenuItem(
                                    text = { Text("随机") },
                                    onClick = {
                                        showOrderMenu = false
                                        if (!isRandomMode) trySwitch("random")
                                    },
                                    trailingIcon = { if (isRandomMode) Text("*", fontWeight = FontWeight.Bold) }
                                )
                                DropdownMenuItem(
                                    text = { Text("顺序") },
                                    onClick = {
                                        showOrderMenu = false
                                        if (isRandomMode) trySwitch("sequential")
                                    },
                                    trailingIcon = { if (!isRandomMode) Text("*", fontWeight = FontWeight.Bold) }
                                )
                            }
                        }

                        // Mode dropdown: 刷题/背诵
                        var showModeMenu by remember { mutableStateOf(false) }
                        TextButton(onClick = { showModeMenu = true }) {
                            Text(if (isReciteMode) "背诵" else "刷题", style = MaterialTheme.typography.labelLarge)
                            Icon(Icons.Default.ArrowDropDown, null, modifier = Modifier.size(18.dp))
                            DropdownMenu(expanded = showModeMenu, onDismissRequest = { showModeMenu = false }) {
                                DropdownMenuItem(
                                    text = { Text("刷题") },
                                    onClick = { showModeMenu = false; isReciteMode = false; prefManager.quizIsReciteMode = false },
                                    trailingIcon = { if (!isReciteMode) Text("*", fontWeight = FontWeight.Bold) }
                                )
                                DropdownMenuItem(
                                    text = { Text("背诵") },
                                    onClick = { showModeMenu = false; isReciteMode = true; prefManager.quizIsReciteMode = true },
                                    trailingIcon = { if (isReciteMode) Text("*", fontWeight = FontWeight.Bold) }
                                )
                            }
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp)
        ) {
            // Progress + session stats
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "第 ${safeIndex + 1} / ${activeQuestions.size} 题",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (sessionAnswers.isNotEmpty()) {
                    val correct = sessionCorrectCount()
                    Text(
                        "已答 ${sessionAnswers.size} 对 $correct 错 ${sessionAnswers.size - correct}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (!isReviewMode && (judgmentQuestionCount > 0 || multiChoiceCount > 0)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "题目范围：",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(onClick = { showQuestionScopeMenu = true }) {
                        Text(
                            quizQuestionScopeLabel(effectiveQuestionScope),
                            style = MaterialTheme.typography.labelLarge
                        )
                        Icon(Icons.Default.ArrowDropDown, null, modifier = Modifier.size(18.dp))
                        DropdownMenu(
                            expanded = showQuestionScopeMenu,
                            onDismissRequest = { showQuestionScopeMenu = false }
                        ) {
                            listOf(
                                QuizQuestionScope.ALL to questions.size,
                                QuizQuestionScope.JUDGMENT to judgmentQuestionCount,
                                QuizQuestionScope.JUDGMENT_CORRECT to correctJudgmentCount,
                                QuizQuestionScope.JUDGMENT_WRONG to wrongJudgmentCount,
                                QuizQuestionScope.MULTI_CHOICE to multiChoiceCount,
                                QuizQuestionScope.MULTI_CHOICE_ALL to selectAllMultiChoiceCount,
                                QuizQuestionScope.MULTI_CHOICE_PARTIAL to partialMultiChoiceCount
                            ).forEach { (scope, count) ->
                                DropdownMenuItem(
                                    text = { Text("${quizQuestionScopeLabel(scope)} ($count)") },
                                    enabled = scope == QuizQuestionScope.ALL || count > 0,
                                    onClick = {
                                        showQuestionScopeMenu = false
                                        trySwitchQuestionScope(scope)
                                    },
                                    trailingIcon = {
                                        if (scope == effectiveQuestionScope) {
                                            Text("*", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (isInWrongBook) {
                Text("已加入错题本", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
            }

            if (isFavorite) {
                Text("已收藏", style = MaterialTheme.typography.bodySmall, color = Color(0xFFFFB300))
            }

            LinearProgressIndicator(
                progress = { (safeIndex + 1).toFloat() / activeQuestions.size },
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
            )

            // Question title + type badge
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    question.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                if (question.isMultiChoice) {
                    Text(
                        "多选",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier
                            .padding(start = 8.dp)
                            .then(Modifier)
                    )
                }
                IconButton(onClick = { toggleFavorite() }) {
                    Icon(
                        Icons.Default.Star,
                        contentDescription = if (isFavorite) "取消收藏" else "收藏",
                        tint = if (isFavorite) Color(0xFFFFB300) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
            Text(question.question, style = MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(16.dp))

            // Options
            val showAnswer = hasSubmitted || isReciteMode
            val sortedOptions = question.options.entries.sortedBy { it.key }
            sortedOptions.forEach { (key, value) ->
                val isCorrectOption = key in question.correctAnswerSet
                val isSelected = key in selectedOptions

                val containerColor = when {
                    isReciteMode && isCorrectOption -> Color(0xFF4CAF50).copy(alpha = 0.15f)
                    isReciteMode -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    !hasSubmitted && isSelected -> MaterialTheme.colorScheme.primaryContainer
                    !hasSubmitted -> MaterialTheme.colorScheme.surfaceVariant
                    isCorrectOption -> Color(0xFF4CAF50).copy(alpha = 0.15f)
                    isSelected -> Color(0xFFF44336).copy(alpha = 0.15f)
                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                }

                val borderColor = when {
                    isReciteMode && isCorrectOption -> Color(0xFF4CAF50)
                    isReciteMode -> MaterialTheme.colorScheme.outlineVariant
                    !hasSubmitted && isSelected -> MaterialTheme.colorScheme.primary
                    hasSubmitted && isCorrectOption -> Color(0xFF4CAF50)
                    hasSubmitted && isSelected && !isCorrectOption -> Color(0xFFF44336)
                    else -> MaterialTheme.colorScheme.outlineVariant
                }

                OutlinedCard(
                    onClick = {
                        if (!isReciteMode && !hasSubmitted) {
                            if (question.isMultiChoice) {
                                selectedOptions = if (isSelected) selectedOptions - key else selectedOptions + key
                            } else {
                                selectedOptions = setOf(key)
                                submitAnswer()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    colors = CardDefaults.outlinedCardColors(containerColor = containerColor),
                    border = BorderStroke(
                        if ((showAnswer && isCorrectOption) || (!isReciteMode && hasSubmitted && isSelected) || (!hasSubmitted && !isReciteMode && isSelected)) 2.dp else 1.dp,
                        borderColor
                    )
                ) {
                    Row(modifier = Modifier.padding(16.dp)) {
                        Text("$key.", fontWeight = FontWeight.Bold, modifier = Modifier.width(28.dp))
                        Text(value, modifier = Modifier.weight(1f))
                        if (showAnswer && isCorrectOption) {
                            Text(" OK", color = Color(0xFF4CAF50), fontWeight = FontWeight.Bold)
                        } else if (hasSubmitted && isSelected && !isCorrectOption) {
                            Text(" X", color = Color(0xFFF44336), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Multi-choice submit button
            if (!isReciteMode && question.isMultiChoice && !hasSubmitted && selectedOptions.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { submitAnswer() },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("确认答案 (已选 ${selectedOptions.sorted().joinToString("")})")
                }
            }

            // Navigation
            Spacer(Modifier.height(16.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Button(onClick = { goToQuestion(safeIndex - 1) }, enabled = safeIndex > 0) {
                    Text("上一题")
                }
                Button(onClick = { goToQuestion(safeIndex + 1) }, enabled = safeIndex < activeQuestions.size - 1) {
                    Text("下一题")
                }
            }

            // Result & Explanation
            if (showAnswer) {
                Spacer(Modifier.height(16.dp))

                if (isReciteMode) {
                    val correctStr = question.correctAnswerSet.joinToString("")
                    Text(
                        "答案: $correctStr",
                        color = Color(0xFF4CAF50),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    val correct = isCorrectAnswer()
                    val correctStr = question.correctAnswerSet.joinToString("")
                    Text(
                        if (correct) "回答正确!" else "回答错误，正确答案是 $correctStr",
                        color = if (correct) Color(0xFF4CAF50) else Color(0xFFF44336),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    if (isReviewMode && correct) {
                        Text("已从错题本移除", style = MaterialTheme.typography.bodySmall, color = Color(0xFF4CAF50))
                    }
                }

                Spacer(Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(Modifier.height(12.dp))

                if (customExplanation != null) {
                    Text("AI 解析", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    MarkdownText(text = customExplanation!!, style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(12.dp))
                }

                if (!question.explanationText.isNullOrBlank()) {
                    Text(
                        if (customExplanation != null) "原始解析" else "解析",
                        style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(question.explanationText, style = MaterialTheme.typography.bodyMedium)
                }

                Spacer(Modifier.height(16.dp))
                OutlinedButton(onClick = { onOpenAiChat(question) }, modifier = Modifier.fillMaxWidth()) {
                    Text("问 AI 答疑解惑")
                }

            }

            if (sessionAnswers.isNotEmpty() && onFinish != null) {
                Spacer(Modifier.height(16.dp))
                OutlinedButton(onClick = { showFinishDialog = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("结束刷题，查看结果")
                }
            }

            // Edit / Delete — collapsed at bottom
            if (onEditQuestion != null || onDeleteQuestion != null) {
                var showManage by remember { mutableStateOf(false) }
                Spacer(Modifier.height(16.dp))
                HorizontalDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { showManage = !showManage }
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        if (showManage) "收起管理" else "管理题目",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (showManage) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (onEditQuestion != null) {
                            OutlinedButton(onClick = { onEditQuestion(question) }, modifier = Modifier.weight(1f)) {
                                Text("编辑题目")
                            }
                        }
                        if (onDeleteQuestion != null) {
                            OutlinedButton(onClick = { onDeleteQuestion(question) }, modifier = Modifier.weight(1f)) {
                                Text("删除题目")
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(32.dp))
        }
    }

    if (showCatalog) {
        QuestionCatalogDialog(
            questions = activeQuestions,
            order = questionOrder,
            currentPos = safeIndex,
            onJump = { pos -> goToQuestion(pos) },
            onDismiss = { showCatalog = false }
        )
    }

    if (showFinishDialog) {
        val count = sessionAnswers.size
        val correct = sessionCorrectCount()
        AlertDialog(
            onDismissRequest = { showFinishDialog = false },
            title = { Text("结束刷题") },
            text = { Text("本次共作答 $count 题，正确 $correct 题，错误 ${count - correct} 题。\n\n确定结束并查看结果?") },
            confirmButton = {
                TextButton(onClick = { showFinishDialog = false; onFinish?.invoke(buildResult()) }) { Text("查看结果") }
            },
            dismissButton = {
                TextButton(onClick = { showFinishDialog = false }) { Text("继续刷题") }
            }
        )
    }

    // Switch mode confirmation when there's progress
    pendingSwitch?.let { target ->
        val count = sessionAnswers.size
        val correct = sessionCorrectCount()
        val targetName = if (target == "random") "随机" else "顺序"
        QuizSessionResetDialog(
            title = "切换为${targetName}模式",
            message = "切换模式将重置进度，如何处理本次刷题?",
            count = count,
            correct = correct,
            onFinishAndReset = {
                val result = buildResult()
                pendingSwitch = null
                onFinish?.invoke(result)
                if (target == "random") doSwitchToRandom() else doSwitchToSequential()
            },
            onDiscardAndReset = {
                pendingSwitch = null
                if (target == "random") doSwitchToRandom() else doSwitchToSequential()
            },
            onCancel = { pendingSwitch = null }
        )
    }

    pendingQuestionScope?.let { targetScope ->
        QuizSessionResetDialog(
            title = "切换题目范围",
            message = "切换为“${quizQuestionScopeLabel(targetScope)}”将从第 1 题重新开始，如何处理本次刷题?",
            count = sessionAnswers.size,
            correct = sessionCorrectCount(),
            onFinishAndReset = {
                val result = buildResult()
                pendingQuestionScope = null
                onFinish?.invoke(result)
                doSwitchQuestionScope(targetScope)
            },
            onDiscardAndReset = {
                pendingQuestionScope = null
                doSwitchQuestionScope(targetScope)
            },
            onCancel = { pendingQuestionScope = null }
        )
    }

    pendingBankId?.let { targetBankId ->
        val targetBankName = if (targetBankId == BankManager.MIXED_ID) {
            "混合模式"
        } else {
            banks.find { it.id == targetBankId }?.name ?: "目标题库"
        }
        QuizSessionResetDialog(
            title = "切换题库",
            message = "切换到“$targetBankName”将从第 1 题重新开始，如何处理本次刷题?",
            count = sessionAnswers.size,
            correct = sessionCorrectCount(),
            onFinishAndReset = {
                val result = buildResult()
                pendingBankId = null
                onFinish?.invoke(result)
                doSwitchBank(targetBankId)
            },
            onDiscardAndReset = {
                pendingBankId = null
                doSwitchBank(targetBankId)
            },
            onCancel = { pendingBankId = null }
        )
    }
}

@Composable
private fun QuizSessionResetDialog(
    title: String,
    message: String,
    count: Int,
    correct: Int,
    onFinishAndReset: () -> Unit,
    onDiscardAndReset: () -> Unit,
    onCancel: () -> Unit
) {
    val wrong = count - correct
    val accuracy = if (count > 0) "%.0f".format(correct.toFloat() / count * 100) else "0"
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(title) },
        text = {
            Column {
                Text(message, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(12.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$count", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("已答", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$correct", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFF4CAF50))
                            Text("正确", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$wrong", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFFF44336))
                            Text("错误", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$accuracy%", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            Text("正确率", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
                Button(onClick = onFinishAndReset, modifier = Modifier.fillMaxWidth()) {
                    Text("结束并生成总结")
                }
                Spacer(Modifier.height(4.dp))
                OutlinedButton(onClick = onDiscardAndReset, modifier = Modifier.fillMaxWidth()) {
                    Text("放弃本次记录")
                }
                Spacer(Modifier.height(4.dp))
                TextButton(onClick = onCancel, modifier = Modifier.fillMaxWidth()) { Text("取消") }
            }
        },
        dismissButton = {}
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuestionCatalogDialog(
    questions: List<Question>,
    order: List<Int>,
    currentPos: Int,
    onJump: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var jumpText by remember { mutableStateOf("") }
    val total = order.size
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = currentPos.coerceIn(0, maxOf(0, total - 1))
    )

    val positions = remember(query, total) {
        val q = query.trim()
        if (q.isBlank()) (0 until total).toList()
        else (0 until total).filter { pos ->
            val question = questions[order[pos]]
            question.title.contains(q, ignoreCase = true) ||
                question.question.contains(q, ignoreCase = true) ||
                (pos + 1).toString() == q ||
                question.number.toString().contains(q)
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "目录（共 $total 题）",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = onDismiss) { Text("关闭") }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = jumpText,
                        onValueChange = { input -> jumpText = input.filter { it.isDigit() } },
                        label = { Text("输入序号 (1-$total)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = {
                        val n = jumpText.toIntOrNull()
                        if (n != null && total > 0) {
                            onJump((n - 1).coerceIn(0, total - 1))
                            onDismiss()
                        }
                    }) { Text("跳转") }
                }

                Spacer(Modifier.height(8.dp))

                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("搜索题号或关键词") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                )

                Spacer(Modifier.height(8.dp))
                HorizontalDivider()

                if (positions.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("没有匹配的题目", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    LazyColumn(state = listState, modifier = Modifier.fillMaxSize()) {
                        items(positions) { pos ->
                            val question = questions[order[pos]]
                            val isCurrent = pos == currentPos
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onJump(pos); onDismiss() }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${pos + 1}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.width(56.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        question.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        question.question,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                if (question.isMultiChoice) {
                                    Text(
                                        "多选",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.padding(start = 8.dp)
                                    )
                                }
                            }
                            HorizontalDivider()
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun QuizScreenPreview() {
    LearnHelperTheme {
        QuizScreen(
            questions = sampleQuestions,
            prefManager = PreferenceManager(LocalContext.current),
            onOpenAiChat = {},
            onFinish = {}
        )
    }
}
