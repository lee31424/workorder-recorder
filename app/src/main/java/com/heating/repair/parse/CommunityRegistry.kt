package com.heating.repair.parse

/**
 * 小区注册表：支持「全称 + 简称别名」，按长度优先匹配，避免
 * 「翰辰府」和「汇成翰辰府」、「公主花园」和「公主花园北区」互相抢匹配。
 */
class CommunityRegistry(
    canonicalNames: List<String>,
    aliases: Map<String, String> = emptyMap()
) {

    /** 匹配用的「词 -> 规范名」，按长度降序 */
    private val patterns: List<Pair<String, String>> =
        (canonicalNames.map { it to it } + aliases.map { (alias, canonical) -> alias to canonical })
            .filter { it.first.isNotBlank() }
            .distinctBy { it.first }
            .sortedByDescending { it.first.length }

    private val canonicalSet = canonicalNames.toSet()

    data class Match(
        val canonical: String,
        val start: Int,
        val end: Int,
        val known: Boolean
    )

    fun find(text: String): Match? {
        if (text.isBlank()) return null
        var best: Match? = null
        for ((pattern, canonical) in patterns) {
            val idx = text.indexOf(pattern)
            if (idx < 0) continue
            val candidate = Match(canonical, idx, idx + pattern.length, known = true)
            if (best == null || candidate.end - candidate.start > best.end - best.start) {
                best = candidate
            }
        }
        return best
    }

    fun isKnown(name: String): Boolean = canonicalSet.contains(name)

    companion object {
        /** 现场已确认的小区（可在设置页增删） */
        val DEFAULT_COMMUNITIES = listOf(
            "桃李春风",
            "双维家园",
            "红玉小区",
            "汇成翰辰府",
            "公主花园北区",
            "公主花园",
            "金色外滩",
            "学府世家",
            "长空小区",
            "长空家属区",
            "华燕小区",
            "龙惠春天"
        )

        /** 现场简写 / 错别字 */
        val DEFAULT_ALIASES = mapOf(
            "翰辰府" to "汇成翰辰府",
            "龙慧春天" to "龙惠春天"
        )

        fun default(): CommunityRegistry = CommunityRegistry(DEFAULT_COMMUNITIES, DEFAULT_ALIASES)
    }
}
