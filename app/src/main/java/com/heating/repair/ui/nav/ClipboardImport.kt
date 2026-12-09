package com.heating.repair.ui.nav

import com.heating.repair.parse.TicketParser

/**
 * 判断剪贴板内容是否像一条报修信息。
 * 条件故意保守：能解析出 1~5 条，且至少带电话或楼栋，避免误弹确认页。
 */
internal fun looksLikeRepairInfo(text: String): Boolean {
    if (text.length > 4_000) return false
    val report = runCatching { TicketParser().parse(text) }.getOrNull() ?: return false
    if (report.tickets.isEmpty() || report.tickets.size > 5) return false
    return report.tickets.any { it.phone.isNotBlank() || it.building.isNotBlank() }
}
