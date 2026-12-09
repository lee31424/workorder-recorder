package com.heating.repair.data.db

import androidx.room.TypeConverter
import com.heating.repair.model.TicketStatus

class Converters {
    @TypeConverter
    fun statusToLabel(status: TicketStatus): String = status.label

    @TypeConverter
    fun labelToStatus(label: String?): TicketStatus = TicketStatus.fromLabel(label)
}
