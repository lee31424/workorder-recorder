package com.heating.repair.ui.imports

import com.heating.repair.data.entity.TicketEntity
import com.heating.repair.model.TicketStatus
import com.heating.repair.parse.Confidence
import com.heating.repair.parse.ParsedTicket

/**
 * 确认页上的一条草稿：解析结果的「可编辑版本」。
 * 只有在这里被人工确认后才会写库。
 */
data class DraftTicket(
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
    val warnings: List<String> = emptyList(),
    val duplicate: Boolean = false,
    val selected: Boolean = true
) {
    val addressText: String
        get() = listOf(community, building, unit, room)
            .filter { it.isNotBlank() }
            .joinToString(" ")

    fun fingerprint(): String = listOf(
        phone.trim(), community.trim(), building.trim(), unit.trim(), room.trim(), content.trim()
    ).joinToString("|")

    fun toEntity(status: TicketStatus): TicketEntity = TicketEntity(
        community = community.trim(),
        building = building.trim(),
        unit = unit.trim(),
        room = room.trim(),
        owner = owner.trim(),
        phone = phone.trim(),
        phone2 = phone2.trim(),
        content = content.trim(),
        status = status,
        rawText = rawText
    )

    companion object {
        fun from(parsed: ParsedTicket, duplicate: Boolean = false): DraftTicket = DraftTicket(
            community = parsed.community,
            building = parsed.building,
            unit = parsed.unit,
            room = parsed.room,
            owner = parsed.owner,
            phone = parsed.phone,
            phone2 = parsed.phone2,
            content = parsed.content,
            rawText = parsed.rawText,
            confidence = parsed.confidence,
            warnings = parsed.warnings,
            duplicate = duplicate
        )
    }
}
