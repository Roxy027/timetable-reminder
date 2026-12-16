package com.example.timetable.data

const val MAX_TOTAL_WEEKS = 60

data class WeekRuleParseResult(
    val mask: Long = 0L,
    val error: String? = null,
) {
    val isValid: Boolean
        get() = error == null && mask != 0L
}

fun weeksMaskContains(mask: Long, week: Int): Boolean =
    week in 1..MAX_TOTAL_WEEKS && (mask and (1L shl (week - 1))) != 0L

/** 卡片上显示的周次文本：输入 "1-16" 显示为 "1-16周"，已经以“周”结尾则原样显示。 */
fun weeksDisplayText(weeksText: String): String {
    val text = weeksText.trim()
    return if (text.endsWith("周")) text else "${text}周"
}

/**
 * 周次规则解析器。
 *
 * 支持：
 * - 1-16
 * - 1,9,14-16
 * - 1-4,7,9-12（多段区间）
 * - 1-16单周 / 1-16单 / 1-16(单) / 单周（单周可单独使用）
 * - 1-16双周 / 1-16双 / 1-16(双) / 双周
 * - 中文逗号、顿号、全角数字、全角括号、波浪线/“至”等写法
 *
 * 单双周按“周次本身的奇偶”计算：1-16单周 = 第 1,3,5,...,15 周。
 */
object WeekRuleParser {

    fun parse(input: String, totalWeeks: Int): WeekRuleParseResult {
        if (totalWeeks !in 1..MAX_TOTAL_WEEKS) {
            return WeekRuleParseResult(error = "学期总周数必须在 1–$MAX_TOTAL_WEEKS 之间")
        }
        if (input.isBlank()) {
            return WeekRuleParseResult(error = "请输入周次规则，例如 1-16")
        }

        val tokens = normalize(input).split(',').filter { it.isNotEmpty() }
        if (tokens.isEmpty()) {
            return WeekRuleParseResult(error = "请输入周次规则，例如 1-16")
        }

        var mask = 0L

        for (rawToken in tokens) {
            var token = rawToken
            var parity: Int? = null

            val hasOddMarker = token.contains('单') || token.contains('奇')
            val hasEvenMarker = token.contains('双') || token.contains('偶')
            when {
                hasOddMarker && hasEvenMarker -> {
                    token = token
                        .replace("单", "")
                        .replace("双", "")
                        .replace("奇", "")
                        .replace("偶", "")
                }

                hasOddMarker -> {
                    parity = 1
                    token = token.replace("单", "").replace("奇", "")
                }

                hasEvenMarker -> {
                    parity = 0
                    token = token.replace("双", "").replace("偶", "")
                }
            }

            token = token.trim()

            if (token.isEmpty()) {
                if (parity == null) {
                    return WeekRuleParseResult(error = "无法识别的周次：$rawToken")
                }
                // 只写了“单周”或“双周”：对整个学期按奇偶取周。
                for (week in 1..totalWeeks) {
                    if (week % 2 == parity) {
                        mask = mask or weekBit(week)
                    }
                }
                continue
            }

            if (token.any { !it.isDigit() && it != '-' }) {
                return WeekRuleParseResult(error = "无法识别的周次：$rawToken")
            }

            val parts = token.split('-')
            if (parts.size !in 1..2 || parts.any { it.isEmpty() }) {
                return WeekRuleParseResult(error = "无法识别的周次区间：$rawToken")
            }

            val start = parts[0].toIntOrNull()
            val end = if (parts.size == 2) parts[1].toIntOrNull() else start
            if (start == null || end == null) {
                return WeekRuleParseResult(error = "无法识别的周次：$rawToken")
            }
            if (start < 1 || end < start || end > totalWeeks) {
                return WeekRuleParseResult(
                    error = "周次必须在 1–$totalWeeks 之间，且区间要从小到大",
                )
            }

            for (week in start..end) {
                if (parity == null || week % 2 == parity) {
                    mask = mask or weekBit(week)
                }
            }
        }

        if (mask == 0L) {
            return WeekRuleParseResult(error = "没有匹配到任何周次")
        }
        return WeekRuleParseResult(mask = mask)
    }

    private fun weekBit(week: Int): Long = 1L shl (week - 1)

    private fun normalize(input: String): String {
        val builder = StringBuilder()
        for (ch in input.trim()) {
            when {
                ch.isWhitespace() -> Unit
                ch in '０'..'９' -> builder.append('0' + (ch - '０'))
                ch == '，' || ch == '、' || ch == '；' || ch == ';' || ch == ',' -> builder.append(',')
                ch == '（' || ch == '）' || ch == '(' || ch == ')' -> Unit
                ch == '－' || ch == '—' || ch == '–' || ch == '~' || ch == '～' ||
                    ch == '至' || ch == '到' || ch == '-' -> builder.append('-')

                ch == '周' || ch == '第' -> Unit
                else -> builder.append(ch)
            }
        }
        return builder.toString()
    }
}
