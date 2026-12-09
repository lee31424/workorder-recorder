package com.heating.repair.parse

/** 解析置信度：高=字段基本齐且小区在名单内；低=需要人工大改 */
enum class Confidence(val label: String) {
    HIGH("高"),
    MEDIUM("中"),
    LOW("低")
}

/** 解析出的一条工单（尚未入库） */
data class ParsedTicket(
    val community: String = "",
    val building: String = "",
    val unit: String = "",
    val room: String = "",
    val owner: String = "",
    val phone: String = "",
    val phone2: String = "",
    val content: String = "",
    val rawText: String = "",
    val confidence: Confidence = Confidence.MEDIUM,
    val warnings: List<String> = emptyList()
)

/** 一次解析的整体结果 */
data class ParseReport(
    val tickets: List<ParsedTicket> = emptyList(),
    val warnings: List<String> = emptyList()
) {
    val isEmpty: Boolean get() = tickets.isEmpty()
}
