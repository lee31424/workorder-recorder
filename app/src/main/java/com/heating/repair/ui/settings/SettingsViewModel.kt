package com.heating.repair.ui.settings

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.heating.repair.data.repo.TicketRepository
import com.heating.repair.data.settings.AppSettings
import com.heating.repair.data.settings.SettingsRepository
import com.heating.repair.export.CsvExporter
import com.heating.repair.export.SafIo
import com.heating.repair.model.TicketStatus
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val repository: TicketRepository,
    private val settingsRepository: SettingsRepository
) : ViewModel() {

    val settings: StateFlow<AppSettings> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AppSettings.Default)

    val activeCount: StateFlow<Int> = repository.observeActiveCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    fun setDefaultStatus(status: TicketStatus) {
        viewModelScope.launch { settingsRepository.setDefaultStatus(status) }
    }

    /** 导出 CSV，返回导出的条数；失败返回 -1 */
    suspend fun exportCsv(context: Context, uri: Uri): Int {
        val tickets = repository.allTickets().filter { it.deletedAt == null }
        val csv = CsvExporter.build(tickets)
        return if (SafIo.writeText(context, uri, csv)) tickets.size else -1
    }
}
