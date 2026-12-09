package com.heating.repair.parse

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 解析器回归测试：样本来自现场真实微信群消息（脱敏）。
 * 任何规则调整都必须保证这些用例不退化。
 */
class TicketParserTest {

    private val parser = TicketParser()

    private fun parseOne(text: String): ParsedTicket {
        val report = parser.parse(text)
        assertEquals("应解析出 1 条工单：$text", 1, report.tickets.size)
        return report.tickets.first()
    }

    @Test
    fun `样本1 标准三段式`() {
        val t = parseOne(
            """
            红玉小区18号楼1单元102
            餐厅暖气片冰凉，业主预约明天早上10点上门检修，上门之前联系业主
            孟  13800000102
            """.trimIndent()
        )
        assertEquals("红玉小区", t.community)
        assertEquals("18号楼", t.building)
        assertEquals("1单元", t.unit)
        assertEquals("102", t.room)
        assertEquals("孟", t.owner)
        assertEquals("13800000102", t.phone)
        assertTrue(t.content.contains("餐厅暖气片冰凉"))
        assertEquals(Confidence.HIGH, t.confidence)
    }

    @Test
    fun `样本2 无单元号`() {
        val t = parseOne(
            """
            红玉小区18号楼604
            管道冰凉，室内温度低 ，麻烦尽快联系业主
            樊  13892688661
            """.trimIndent()
        )
        assertEquals("18号楼", t.building)
        assertEquals("", t.unit)
        assertEquals("604", t.room)
        assertEquals("樊", t.owner)
        assertEquals("13892688661", t.phone)
    }

    @Test
    fun `样本3 姓名单字在电话前`() {
        val t = parseOne(
            """
            学府世家6号楼2单元804
            温度下降，室内温度一直上不去，比前两天温度低，麻烦工作人员尽快联系一下业主，约一下上门时间
            鲜 18520028165
            """.trimIndent()
        )
        assertEquals("学府世家", t.community)
        assertEquals("804", t.room)
        assertEquals("鲜", t.owner)
        assertEquals("18520028165", t.phone)
    }

    @Test
    fun `样本4 只有电话没有姓名`() {
        val t = parseOne(
            """
            学府世家16号楼1单元901
            业主反应，前面已经去过一次，关紧了门窗之后到今天室内温度一直上不去，室内温度较低
            18091650688
            """.trimIndent()
        )
        assertEquals("901", t.room)
        assertEquals("", t.owner)
        assertEquals("18091650688", t.phone)
        assertTrue(t.content.contains("业主反应"))
    }

    @Test
    fun `样本5 楼-单元-房 简写形态`() {
        val t = parseOne("长空小区 3-1-301室，小卧室暖气不通，上暖下冰，19992659801")
        assertEquals("长空小区", t.community)
        assertEquals("3号楼", t.building)
        assertEquals("1单元", t.unit)
        assertEquals("301", t.room)
        assertEquals("19992659801", t.phone)
        assertTrue(t.content.contains("小卧室暖气不通"))
        assertTrue("描述不能丢", t.content.isNotBlank())
    }

    @Test
    fun `样本6 楼栋加房号`() {
        val t = parseOne(
            """
            金色外滩5号楼1804
            温度下降快，室内较冷，上门之前联系业主
            周  13800000101
            """.trimIndent()
        )
        assertEquals("5号楼", t.building)
        assertEquals("1804", t.room)
        assertEquals("周", t.owner)
    }

    @Test
    fun `样本7 地址描述电话姓名挤在一行且带女士后缀`() {
        val t = parseOne(
            "长空家属区1号楼2单元503星期五下午两点请管家上门查看一下，13800000115，许女士。我们刚收了今年的费用，她家去年整体温度不行，今年还是一个房间不热。"
        )
        assertEquals("长空家属区", t.community)
        assertEquals("1号楼", t.building)
        assertEquals("2单元", t.unit)
        assertEquals("503", t.room)
        assertEquals("13800000115", t.phone)
        assertEquals("许", t.owner)
        assertTrue(t.content.contains("管家上门"))
        assertTrue("长空家属区不应被识别成长空小区", t.community != "长空小区")
    }

    @Test
    fun `样本8 常规`() {
        val t = parseOne(
            """
            学府世家10号楼2单元304
            室内温度下降，回水管冰凉，业主不在家，麻烦工作人员尽快联系业主，约上门时间
            刘  13800000104
            """.trimIndent()
        )
        assertEquals("刘", t.owner)
        assertEquals("304", t.room)
    }

    @Test
    fun `样本9 小区简称要归一为全称`() {
        val t = parseOne(
            """
            翰辰府3号楼502
            地暖冰凉，管道冰凉，麻烦工作人员尽快联系一下业主，约下上门时间
            陈  13800000105
            """.trimIndent()
        )
        assertEquals("汇成翰辰府", t.community)
        assertEquals("3号楼", t.building)
        assertEquals("502", t.room)
        assertEquals("陈", t.owner)
    }

    @Test
    fun `样本10 姓名与电话用中文逗号分隔`() {
        val t = parseOne(
            """
            金色外滩7号楼1003
            地暖冰凉，业主白天不在家，麻烦工作人员尽快联系业主，约一下上门时间
            马，13800000106
            """.trimIndent()
        )
        assertEquals("1003", t.room)
        assertEquals("马", t.owner)
        assertEquals("13800000106", t.phone)
    }

    @Test
    fun `样本11 四位房号`() {
        val t = parseOne(
            """
            学府世家21号楼1单元1002
            室内温度下降，温度不暖和，业主上午不在家，麻烦工作人员尽快联系业主，约下时间
            陈  13800000107
            """.trimIndent()
        )
        assertEquals("1002", t.room)
        assertEquals("陈", t.owner)
    }

    @Test
    fun `样本12 半角逗号混用`() {
        val t = parseOne(
            """
            金色外滩5号楼1单元303
            地暖冰凉，室内温度低,麻烦工作人员尽快联系业主
            唐  13800000108
            """.trimIndent()
        )
        assertEquals("1单元", t.unit)
        assertEquals("303", t.room)
        assertEquals("唐", t.owner)
        assertTrue(t.content.contains("地暖冰凉"))
    }

    @Test
    fun `样本13 姓名紧贴电话无分隔`() {
        val t = parseOne(
            """
            华燕小区5号楼1单元101
            暖气片冰凉，室内温度低麻烦工作人员尽快联系业主，约上门时间
            刘13800000109
            """.trimIndent()
        )
        assertEquals("华燕小区", t.community)
        assertEquals("101", t.room)
        assertEquals("刘", t.owner)
        assertEquals("13800000109", t.phone)
    }

    @Test
    fun `样本14 描述中含温度数值`() {
        val t = parseOne(
            """
            金色外滩7号楼2703
            室内温度低，只有16度，麻烦工作人员尽快联系业主，约上门时间
            徐  13800000110
            """.trimIndent()
        )
        assertEquals("2703", t.room)
        assertEquals("徐", t.owner)
        assertTrue(t.content.contains("只有16度"))
    }

    @Test
    fun `样本15 新小区`() {
        val t = parseOne(
            """
            龙惠春天1号楼1803
            室内温度较低
            马 13800000111
            """.trimIndent()
        )
        assertEquals("龙惠春天", t.community)
        assertEquals("1803", t.room)
        assertEquals("马", t.owner)
    }

    @Test
    fun `样本16 全角空格分隔 姓名在电话前 层-室房号`() {
        val t = parseOne("金色外滩7号楼01单元19-01　林敏　13800000112　室内温度较低　入户调试")
        assertEquals("金色外滩", t.community)
        assertEquals("1单元", t.unit)
        assertEquals("19-01", t.room)
        assertEquals("林敏", t.owner)
        assertEquals("13800000112", t.phone)
        assertTrue(t.content.contains("室内温度较低"))
    }

    @Test
    fun `样本17 姓名在电话后面`() {
        val t = parseOne("桃李春风11号楼01单元02-01　13800000113　邓　室内温度较低　入户调试")
        assertEquals("桃李春风", t.community)
        assertEquals("1单元", t.unit)
        assertEquals("02-01", t.room)
        assertEquals("邓", t.owner)
        assertEquals("13800000113", t.phone)
    }

    @Test
    fun `样本18 错别字小区别名`() {
        val t = parseOne("龙慧春天4号楼01单元12-04 安珍 13800000114 室内温度 17.5° 要求测温")
        assertEquals("龙惠春天", t.community)
        assertEquals("1单元", t.unit)
        assertEquals("12-04", t.room)
        assertEquals("安珍", t.owner)
        assertEquals("13800000114", t.phone)
    }

    @Test
    fun `样本19 小区名后紧跟逗号且姓名带称谓无分隔`() {
        val t = parseOne(
            "红玉小区，20号楼2单元304室，古先生业主要办理空置，已换暖气片说可以单独锁扣，请上门确认！13800000103"
        )
        assertEquals("红玉小区", t.community)
        assertEquals("20号楼", t.building)
        assertEquals("2单元", t.unit)
        assertEquals("304", t.room)
        assertEquals("古", t.owner)
        assertEquals("13800000103", t.phone)
        assertEquals(Confidence.HIGH, t.confidence)
        assertTrue("描述应保留办理空置", t.content.contains("办理空置"))
        assertTrue("描述不应残留「先生」", !t.content.contains("先生"))
        assertTrue("描述不应残留「室」", !t.content.startsWith("室"))
    }

    @Test
    fun `麻烦师傅上门不能把师傅当成姓名`() {
        val t = parseOne("学府世家6号楼2单元804\n麻烦师傅上门看一下，室内温度低\n13800001111")
        assertEquals("", t.owner)
        assertTrue(t.content.contains("麻烦师傅上门"))
    }

    @Test
    fun `空行分隔的两条消息解析为两条工单`() {
        val report = parser.parse(
            """
            红玉小区18号楼1单元102
            餐厅暖气片冰凉
            孟  13800000102

            金色外滩5号楼1804
            温度下降快
            周  13800000101
            """.trimIndent()
        )
        assertEquals(2, report.tickets.size)
        assertEquals("孟", report.tickets[0].owner)
        assertEquals("周", report.tickets[1].owner)
    }

    @Test
    fun `原文必须保留真实换行而不是字面反斜杠n`() {
        val t = parseOne(
            """
            红玉小区18号楼1单元102
            餐厅暖气片冰凉
            孟  13800000102
            """.trimIndent()
        )
        assertTrue("rawText 应含真实换行", t.rawText.contains("\n"))
        assertTrue("rawText 不应出现字面 \\n", !t.rawText.contains("\\n"))
    }

    @Test
    fun `没有电话的工单也要能解析出来并标低置信`() {
        val report = parser.parse("学府世家6号楼2单元804\n室内温度较低")
        assertEquals(1, report.tickets.size)
        val t = report.tickets.first()
        assertEquals("804", t.room)
        assertEquals("", t.phone)
        assertEquals(Confidence.LOW, t.confidence)
        assertTrue(t.warnings.any { it.contains("电话") })
    }
}
