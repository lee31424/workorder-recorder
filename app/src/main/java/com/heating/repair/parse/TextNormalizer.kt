package com.heating.repair.parse

/**
 * 文本规范化：微信复制出来的文本常带全角空格、零宽字符、混合换行，
 * 直接正则匹配会大面积失效，所以必须先统一。
 */
object TextNormalizer {

    fun normalize(input: String): String {
        if (input.isEmpty()) return ""

        val builder = StringBuilder(input.length)
        for (raw in input) {
            val c = raw
            when {
                // 零宽字符 / BOM
                c == '\uFEFF' || c == '\u200B' || c == '\u200C' || c == '\u200D' -> Unit
                // 全角空格、不间断空格 -> 普通空格
                c == '\u3000' || c == '\u00A0' -> builder.append(' ')
                // 全角数字/字母 -> 半角
                c in '０'..'９' -> builder.append('0' + (c - '０'))
                c in 'Ａ'..'Ｚ' -> builder.append('A' + (c - 'Ａ'))
                c in 'ａ'..'ｚ' -> builder.append('a' + (c - 'ａ'))
                else -> builder.append(c)
            }
        }

        return builder.toString()
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .lines()
            .joinToString("\n") { line ->
                line.replace(SPACES, " ").trim()
            }
            .trim()
    }

    private val SPACES = Regex("[ \\t]+")
}
