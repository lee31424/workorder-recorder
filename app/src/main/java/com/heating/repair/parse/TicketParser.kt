package com.heating.repair.parse

/**
 * 离线启发式解析器。
 *
 * 流水线：规范化 → 分段 → 字段抽取 → 置信度。
 * 设计原则：
 *  1. 只做「保守识别」，无法确定就留空，绝不猜；
 *  2. 原文完整保留（rawText），解析错了可以人工改；
 *  3. 不直接入库，产出 [ParsedTicket] 交给确认页。
 */
class TicketParser(
    private val registry: CommunityRegistry = CommunityRegistry.default()
) {

    fun parse(input: String): ParseReport {
        val normalized = TextNormalizer.normalize(input)
        if (normalized.isBlank()) {
            return ParseReport(warnings = listOf("没有可解析的内容"))
        }

        val segments = splitSegments(normalized)
        val tickets = mutableListOf<ParsedTicket>()
        val warnings = mutableListOf<String>()

        for (segment in segments) {
            val ticket = parseSegment(segment)
            if (ticket != null) {
                tickets += ticket
            } else {
                warnings += "有一段内容没能识别成工单：${segment.first().take(24)}"
            }
        }

        if (tickets.isEmpty()) {
            warnings += "整段文本都没识别出工单，可在确认页手动补字段"
        }
        return ParseReport(tickets = tickets, warnings = warnings)
    }

    // ---------------------------------------------------------------- 分段

    /** 空行分段；遇到「以小区名开头」的新行也断段 */
    private fun splitSegments(text: String): List<List<String>> {
        val result = mutableListOf<List<String>>()
        var current = mutableListOf<String>()

        fun flush() {
            if (current.isNotEmpty()) {
                result += current.toList()
                current = mutableListOf()
            }
        }

        for (rawLine in text.split('\n')) {
            val line = rawLine.trim()
            if (line.isBlank()) {
                flush()
                continue
            }
            val startsNewTicket = registry.find(line)?.let { it.start == 0 } == true
            if (startsNewTicket && current.isNotEmpty()) flush()
            current += line
        }
        flush()
        return result
    }

    // ---------------------------------------------------------------- 字段抽取

    private data class AddressSpan(
        val building: String,
        val unit: String,
        val room: String,
        val first: Int,
        val last: Int
    )

    private fun parseSegment(lines: List<String>): ParsedTicket? {
        val joined = lines.joinToString(" ").replace(Regex("\\s+"), " ").trim()
        if (joined.isBlank()) return null
        val rawText = lines.joinToString("\n")

        // 1) 小区
        val match = registry.find(joined)
        var community = ""
        var knownCommunity = false
        var headEnd = 0
        if (match != null) {
            community = match.canonical
            knownCommunity = true
            headEnd = match.end
        } else {
            val generic = GENERIC_COMMUNITY.find(joined)
            if (generic != null && generic.range.first <= 12) {
                community = generic.value
                headEnd = generic.range.last + 1
            }
        }

        // 2) 地址（小区名后常跟逗号等标点，需要跳过再匹配）
        val safeHead = headEnd.coerceIn(0, joined.length)
        val rawTail = joined.substring(safeHead)
        val tail = rawTail.trimStart { it.isWhitespace() || it in ADDRESS_LEAD_CHARS }
        val leading = rawTail.length - tail.length
        val addressStart = safeHead + leading
        val address = parseAddress(tail)

        val removed = mutableListOf<IntRange>()
        if (safeHead > 0) removed += 0 until safeHead
        if (address != null) {
            removed += (addressStart + address.first) until (addressStart + address.last + 1)
        }

        // 3) 电话（手机优先，其次座机）
        val phoneValues = mutableListOf<String>()
        for (m in MOBILE_PHONE.findAll(joined)) {
            val digits = m.value.filter { it.isDigit() }
            if (!phoneValues.contains(digits)) phoneValues += digits
            removed += m.range
        }
        if (phoneValues.isEmpty()) {
            for (m in LANDLINE_PHONE.findAll(joined)) {
                val digits = m.value.filter { it.isDigit() }
                if (!phoneValues.contains(digits)) phoneValues += digits
                removed += m.range
            }
        }

        // 4) 残留文本 → 姓名 / 描述
        val residual = removeRanges(joined, removed)
        val ownerMatch = extractOwner(residual)
        val owner = ownerMatch?.name
        val content = buildContent(residual, ownerMatch)

        if (community.isBlank() && phoneValues.isEmpty() && content.isBlank() &&
            address?.building.isNullOrBlank()
        ) {
            return null
        }

        // 5) 置信度与提示
        val warnings = mutableListOf<String>()
        if (community.isBlank()) {
            warnings += "未识别出小区"
        } else if (!knownCommunity) {
            warnings += "小区「$community」不在名单内，请核对"
        }
        if (phoneValues.isEmpty()) warnings += "未识别出电话"
        if (address?.building.isNullOrBlank() == true) warnings += "未识别出楼栋/房号"
        if (!owner.isNullOrBlank()) warnings += "姓名请核对"

        val confidence = when {
            knownCommunity && address?.building?.isNotBlank() == true && phoneValues.isNotEmpty() ->
                Confidence.HIGH
            community.isNotBlank() && phoneValues.isNotEmpty() -> Confidence.MEDIUM
            else -> Confidence.LOW
        }

        return ParsedTicket(
            community = community,
            building = address?.building.orEmpty(),
            unit = address?.unit.orEmpty(),
            room = address?.room.orEmpty(),
            owner = owner.orEmpty(),
            phone = phoneValues.getOrElse(0) { "" },
            phone2 = phoneValues.getOrElse(1) { "" },
            content = content,
            rawText = rawText,
            confidence = confidence,
            warnings = warnings
        )
    }

    private fun parseAddress(text: String): AddressSpan? {
        // A. 「楼-单元-房」简写，如 3-1-301室
        ADDRESS_DASH.find(text)?.let { m ->
            val building = normalizeNumber(m.groupValues[1])
            val unit = normalizeNumber(m.groupValues[2])
            val room = m.groupValues[3]
            if (building.isNotEmpty() && unit.isNotEmpty() && room.isNotEmpty()) {
                return AddressSpan("${building}号楼", "${unit}单元", room, m.range.first, m.range.last)
            }
        }

        // B. N号楼 [N单元] [房号 / 层-室]
        ADDRESS_BUILDING.find(text)?.let { m ->
            val building = normalizeNumber(m.groupValues[1])
            if (building.isEmpty()) return@let
            val unitRaw = m.groupValues[2]
            val floor = m.groupValues[3]
            val roomAfterFloor = m.groupValues[4]
            val plainRoom = m.groupValues[5]

            val room = when {
                floor.isNotBlank() && roomAfterFloor.isNotBlank() -> "$floor-$roomAfterFloor"
                roomAfterFloor.isNotBlank() -> roomAfterFloor
                else -> plainRoom
            }
            val unit = if (unitRaw.isBlank()) "" else "${normalizeNumber(unitRaw)}单元"
            return AddressSpan("${building}号楼", unit, room, m.range.first, m.range.last)
        }

        return null
    }

    private fun normalizeNumber(raw: String): String {
        val t = raw.trim()
        if (t.isEmpty()) return ""
        return when (t) {
            "一" -> "1"; "二" -> "2"; "三" -> "3"; "四" -> "4"; "五" -> "5"
            "六" -> "6"; "七" -> "7"; "八" -> "8"; "九" -> "9"; "十" -> "10"
            else -> t.trimStart('0').ifEmpty { "0" }
        }
    }

    /** 命中的姓名：显示用 name，原文剔除用 raw（如「古先生」整体剔除） */
    private data class OwnerMatch(val name: String, val raw: String)

    private fun extractOwner(residual: String): OwnerMatch? {
        // 1) 姓 + 称谓：古先生 / 许女士 / 王师傅
        NAME_TITLE.find(residual)?.let { match ->
            val name = match.groupValues[1].trim()
            val following = residual.substring(minOf(match.range.last + 1, residual.length))
            // 称谓后面必须是断句、业主或结尾，避免把「麻烦师傅上门」里的「烦」当姓名
            val boundary = following.isEmpty() ||
                following.first().isWhitespace() ||
                following.first() in NAME_BOUNDARY_CHARS ||
                following.startsWith("业主")
            if (boundary && isPlausibleName(name)) return OwnerMatch(name, match.value)
        }
        // 2) 姓名 + 业主：古业主 / 张三业主（前面必须是断句或开头，避免「联系一下业主」误判）
        NAME_OWNER.find(residual)?.let { match ->
            val name = match.groupValues[1].trim()
            val before = residual.getOrNull(match.range.first - 1)
            val startsClean = match.range.first == 0 || before == null ||
                before.isWhitespace() || before in NAME_BOUNDARY_CHARS
            if (startsClean && isPlausibleName(name)) return OwnerMatch(name, name)
        }
        // 3) 兜底：独立短 token（孟 / 刘 / 林敏）
        val tokens = residual.split(SEPARATORS).map { it.trim() }.filter { it.isNotEmpty() }
        for (token in tokens) {
            var candidate = token
            for (suffix in NAME_SUFFIXES) {
                if (candidate.length > suffix.length && candidate.endsWith(suffix)) {
                    candidate = candidate.removeSuffix(suffix)
                    break
                }
            }
            if (isPlausibleName(candidate)) return OwnerMatch(candidate, candidate)
        }
        return null
    }

    private fun isPlausibleName(candidate: String): Boolean {
        if (candidate.length !in 1..3) return false
        if (!candidate.all { it in '\u4e00'..'\u9fa5' }) return false
        if (NAME_STOPWORDS.contains(candidate)) return false
        if (DESCRIPTION_HINTS.any { candidate.contains(it) }) return false
        return true
    }

    private fun buildContent(residual: String, ownerMatch: OwnerMatch?): String {
        var text = residual
        if (ownerMatch != null) {
            text = text.replaceFirst(ownerMatch.raw, " ")
        }
        text = text.replace(Regex("\\s+"), " ").trim()
        text = text.trimStart(*CONTENT_TRIM).trimEnd(*CONTENT_TRIM).trim()
        return text
    }

    private fun removeRanges(text: String, ranges: List<IntRange>): String {
        if (ranges.isEmpty()) return text
        val sb = StringBuilder(text)
        ranges.sortedByDescending { it.first }.forEach { range ->
            val from = range.first.coerceIn(0, sb.length)
            val to = (range.last + 1).coerceIn(0, sb.length)
            if (from < to) sb.replace(from, to, " ")
        }
        return sb.toString()
    }

    companion object {
        /** 手机号，允许中间空格或短横线 */
        private val MOBILE_PHONE = Regex("1[3-9](?:[\\s\\-]?\\d){9}")
        /** 座机，如 0531-88888888 */
        private val LANDLINE_PHONE = Regex("0\\d{2,3}[\\s\\-]?\\d{7,8}")

        /** 名单外小区的通用后缀识别 */
        private val GENERIC_COMMUNITY = Regex(
            "[\\u4e00-\\u9fa5]{2,8}(?:小区|家园|花园|家属区|公寓|新村|苑|府|城|春天)"
        )

        /** 楼-单元-房 简写 */
        private val ADDRESS_DASH = Regex(
            "^\\s*(\\d{1,2})\\s*[-－]\\s*(\\d{1,2})\\s*[-－]\\s*(\\d{2,4})\\s*室?"
        )

        /** N号楼 [N单元] [层-室 或 房号] */
        private val ADDRESS_BUILDING = Regex(
            "^\\s*(\\d{1,3})\\s*(?:号楼|栋|#)\\s*" +
                "(?:(\\d{1,2}|[一二三四五六七八九十]{1,3})\\s*单元)?\\s*" +
                "(?:(\\d{1,2})\\s*[-－]\\s*(\\d{1,2})|(\\d{2,4}))\\s*室?"
        )

        private val SEPARATORS = Regex("[\\s,，、。;；:：/|\\\\]+")

        private val NAME_SUFFIXES = listOf("女士", "先生", "师傅", "老师")

        /** 姓 + 称谓 */
        private val NAME_TITLE = Regex("([\\u4e00-\\u9fa5]{1,3})(?:先生|女士|师傅|老师)")

        /** 姓名 + 业主 */
        private val NAME_OWNER = Regex("([\\u4e00-\\u9fa5]{1,3})业主")

        /** 地址前允许出现的标点（小区名后面常有逗号） */
        private val ADDRESS_LEAD_CHARS = charArrayOf(
            ',', '，', '、', '。', ';', '；', ':', '：', '-', '—', '/', ' ', '\n', '\t'
        )

        private val NAME_STOPWORDS = setOf(
            "业主", "维修", "电话", "联系", "报修", "楼", "栋", "室", "单元", "小区", "号",
            "先生", "女士", "师傅", "老师"
        )

        /** 称谓后面允许的断句字符 */
        private val NAME_BOUNDARY_CHARS = charArrayOf(
            ',', '，', '、', '。', '；', ';', '：', ':', '！', '!', '/', '|', '\n'
        )

        /** 出现这些词的短 token 不是姓名 */
        private val DESCRIPTION_HINTS = listOf(
            "暖气", "温度", "冰凉", "管道", "地暖", "维修", "上门", "联系", "业主",
            "麻烦", "房间", "室内", "不热", "不通", "较冷", "下降", "调试", "测温",
            "漏水", "小区", "号楼", "单元", "费用", "暖", "冷", "热", "度"
        )

        private val CONTENT_TRIM = charArrayOf(
            ',', '，', '、', '。', ';', '；', ':', '：', '-', ' ', '\n'
        )
    }
}
