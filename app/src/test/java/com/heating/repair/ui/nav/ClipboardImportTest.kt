package com.heating.repair.ui.nav

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClipboardImportTest {

    @Test
    fun `标准报修文本应触发自动导入`() {
        val text = """
            红玉小区18号楼1单元102
            餐厅暖气片冰凉
            孟  13800000102
        """.trimIndent()
        assertTrue(looksLikeRepairInfo(text))
    }

    @Test
    fun `只有电话也算报修信息`() {
        assertTrue(looksLikeRepairInfo("13800000000"))
    }

    @Test
    fun `普通聊天内容不触发`() {
        assertFalse(looksLikeRepairInfo("今天下午开会，记得带电脑"))
    }

    @Test
    fun `空内容不触发`() {
        assertFalse(looksLikeRepairInfo(""))
        assertFalse(looksLikeRepairInfo("   "))
    }

    @Test
    fun `超长文本不触发`() {
        val long = "红玉小区18号楼1单元102 暖气不热 13800000000\n".repeat(200)
        assertFalse(looksLikeRepairInfo(long))
    }

    @Test
    fun `超过五条不自动弹窗`() {
        val many = (1..7).joinToString("\n\n") { i ->
            "学府世家${i}号楼1单元101\n暖气不热\n1380000000$i"
        }
        assertFalse(looksLikeRepairInfo(many))
    }
}
