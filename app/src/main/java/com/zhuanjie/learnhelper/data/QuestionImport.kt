package com.zhuanjie.learnhelper.data

import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream

/**
 * 从 .docx 文件中提取纯文本（按段落）。
 *
 * .docx 本质是一个 ZIP 包，正文在 word/document.xml 中。这里仅依赖 Android 自带的
 * [ZipInputStream] 与正则，无需引入 Apache POI 等重型依赖，因此不会增大 APK。
 */
object DocxExtractor {

    /** docx/zip 文件的魔数：'P','K' (0x50 0x4B)。 */
    fun isDocx(bytes: ByteArray): Boolean =
        bytes.size >= 2 && bytes[0] == 0x50.toByte() && bytes[1] == 0x4B.toByte()

    /** 提取正文文本，段落之间以换行分隔。 */
    fun extractText(bytes: ByteArray): String {
        val documentXml = readDocumentXml(bytes)
            ?: throw IllegalArgumentException("不是有效的 Word 文档（缺少 word/document.xml）")

        val sb = StringBuilder()
        // 以段落 </w:p> 为界，逐段落拼接其中的所有 <w:t> 文本
        for (para in documentXml.split("</w:p>")) {
            val text = TEXT_RUN.findAll(para)
                .joinToString("") { unescapeXml(it.groupValues[1]) }
                .trim()
            if (text.isNotEmpty()) sb.append(text).append('\n')
        }
        return sb.toString()
    }

    private val TEXT_RUN = Regex("<w:t[^>]*>(.*?)</w:t>", RegexOption.DOT_MATCHES_ALL)

    private fun readDocumentXml(bytes: ByteArray): String? {
        ZipInputStream(ByteArrayInputStream(bytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (entry.name == "word/document.xml") {
                    return zis.readBytes().toString(Charsets.UTF_8)
                }
                entry = zis.nextEntry
            }
        }
        return null
    }

    private fun unescapeXml(s: String): String = s
        .replace("&lt;", "<")
        .replace("&gt;", ">")
        .replace("&quot;", "\"")
        .replace("&apos;", "'")
        .replace("&amp;", "&")
}

/**
 * 解析结构化的题目文本，支持如下格式（可来自 .docx 或 .txt）：
 *
 * ```
 * 单选题
 * 1、题干内容（）。
 * A、选项一
 * B、选项二
 * 答案：D
 * 归属条线及标识：安全保卫部-安全管理
 * ```
 *
 * 规则：
 * - 「单选题 / 多选题 / 判断题」独立成行，作为后续题目的题型标记；
 * - 「数字、题干」开启一道新题；
 * - 「字母、选项」为选项（判断题无选项）；
 * - 「答案：X」为答案（判断题为「正确 / 错误」）；
 * - 「归属条线及标识：xxx」作为题目标签（tag）；
 * - 判断题统一转换为单选题，选项为 A=正确、B=错误。
 */
object StructuredQuestionParser {

    private const val TYPE_SINGLE = "single"
    private const val TYPE_MULTI = "multi"
    private const val TYPE_JUDGE = "judge"

    private val typeMarkers = mapOf(
        "单选题" to TYPE_SINGLE,
        "多选题" to TYPE_MULTI,
        "判断题" to TYPE_JUDGE,
    )

    private val questionRe = Regex("""^\s*(\d+)\s*[、.．]\s*(.*)$""")
    private val optionRe = Regex("""^\s*([A-Z])\s*[、.．]\s*(.*)$""")
    private val answerRe = Regex("""^\s*答案\s*[：:]\s*(.*)$""")
    private val tagRe = Regex("""^\s*归属条线及标识\s*[：:]\s*(.*)$""")

    private val trueAnswers = setOf("正确", "对", "√", "T", "是", "Y")
    private val falseAnswers = setOf("错误", "错", "×", "F", "否", "N")

    private data class Draft(
        var type: String,
        val number: Int,
        var question: String,
        val options: LinkedHashMap<String, String> = LinkedHashMap(),
        var answer: String = "",
        var tag: String? = null,
    )

    fun parse(text: String): List<Question> {
        val drafts = ArrayList<Draft>()
        var currentType = TYPE_SINGLE
        var current: Draft? = null
        // 记录上一处可追加文本的位置："q" 表示题干，单个字母表示某个选项
        var lastField: String? = null

        for (raw in text.split('\n')) {
            val line = raw.trim()
            if (line.isEmpty()) continue

            val marker = typeMarkers[line]
            if (marker != null) {
                currentType = marker
                continue
            }

            val qm = questionRe.matchEntire(line)
            if (qm != null && optionRe.matchEntire(line) == null) {
                current?.let { drafts.add(it) }
                current = Draft(
                    type = currentType,
                    number = qm.groupValues[1].toIntOrNull() ?: 0,
                    question = qm.groupValues[2],
                )
                lastField = "q"
                continue
            }

            val cur = current ?: continue

            val om = optionRe.matchEntire(line)
            if (om != null && cur.type != TYPE_JUDGE) {
                val key = om.groupValues[1]
                cur.options[key] = om.groupValues[2]
                lastField = key
                continue
            }

            val am = answerRe.matchEntire(line)
            if (am != null) {
                cur.answer = am.groupValues[1].trim()
                lastField = null
                continue
            }

            val tm = tagRe.matchEntire(line)
            if (tm != null) {
                cur.tag = tm.groupValues[1].trim()
                lastField = null
                continue
            }

            // 其它行视为上一字段的换行续写
            when (val f = lastField) {
                "q" -> cur.question += line
                null -> {}
                else -> if (cur.options.containsKey(f)) {
                    cur.options[f] = cur.options[f] + line
                }
            }
        }
        current?.let { drafts.add(it) }

        return drafts.map { it.toQuestion() }
    }

    private fun Draft.toQuestion(): Question {
        return if (type == TYPE_JUDGE) {
            val normalized = when (answer) {
                in trueAnswers -> "A"
                in falseAnswers -> "B"
                else -> answer.uppercase()
            }
            Question(
                tag = tag,
                number = number,
                question = question,
                options = linkedMapOf("A" to "正确", "B" to "错误"),
                answer = normalized,
                type = TYPE_SINGLE,
            )
        } else {
            val cleanAnswer = answer.uppercase().filter { it in 'A'..'Z' }
            Question(
                tag = tag,
                number = number,
                question = question,
                options = options,
                answer = cleanAnswer,
                type = if (type == TYPE_MULTI) TYPE_MULTI else TYPE_SINGLE,
            )
        }
    }
}
