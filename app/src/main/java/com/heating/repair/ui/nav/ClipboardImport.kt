package com.heating.repair.ui.nav

import com.heating.repair.parse.TicketParser

/**
 * 剪贴板内容是否像一条报修信息。
 * 条件故意保守：能解析出 1~5 条，且至少带电话或楼栋，避免误弹确认页。
 */
internal fun looksLikeRepairInfo(text: String): Boolean {
    if (text.length > 4_000) return false
    val report = runCatching { TicketParser().parse(text) }.getOrNull() ?: return false
    if (report.tickets.isEmpty() || report.tickets.size > 5) return false
    return report.tickets.any { it.phone.isNotBlank() || it.building.isNotBlank() }
}

/**
 * 是否应该因为剪贴板内容而自动弹出确认页。
 *
 * 两个条件缺一不可：
 * 1. 内容符合报修信息格式；
 * 2. 和「上一次读取到的剪贴板内容」不一致（避免同一段文本反复弹窗）。
 */
internal fun shouldShowImport(clipText: String?, lastReadText: String?): Boolean {
    if (clipText.isNullOrBlank()) return false
    if (clipText == lastReadText) return false
    return looksLikeRepairInfo(clipText)
}
