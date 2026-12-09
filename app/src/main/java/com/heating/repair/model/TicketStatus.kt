package com.heating.repair.model

/**
 * 工单状态：现场只需要两个状态。默认「未完成」。
 * 存库用 label（中文），便于导出与人工阅读。
 * 兼容历史数据：旧版本写入的「已联系」会按「未完成」处理。
 */
enum class TicketStatus(val label: String) {
    UNDONE("未完成"),
    DONE("已完成");

    val isDone: Boolean get() = this == DONE

    companion object {
        fun fromLabel(label: String?): TicketStatus = when (label?.trim()) {
            "已完成", DONE.label, "DONE" -> DONE
            else -> UNDONE
        }
    }
}

/** 工单来源，用于导出与统计 */
enum class TicketSource(val label: String) {
    SHARE("微信分享"),
    PASTE("粘贴导入"),
    MANUAL("手动新建");

    companion object {
        fun fromName(name: String?): TicketSource =
            entries.firstOrNull { it.name == name } ?: MANUAL
    }
}

/** 历史操作类型 */
enum class HistoryAction(val label: String) {
    CREATE("新建工单"),
    EDIT("修改字段"),
    STATUS("切换状态"),
    CONTACT("拨打电话"),
    NOTE("联系备注"),
    DELETE("删除工单"),
    RESTORE("恢复工单");

    companion object {
        fun fromName(name: String?): HistoryAction =
            entries.firstOrNull { it.name == name } ?: EDIT
    }
}

/** 主题模式 */
enum class ThemeMode(val label: String) {
    SYSTEM("跟随系统"),
    LIGHT("浅色"),
    DARK("深色");

    companion object {
        fun fromName(name: String?): ThemeMode =
            entries.firstOrNull { it.name == name } ?: SYSTEM
    }
}
