package com.heating.repair.ui.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.heating.repair.data.entity.HistoryEntity
import com.heating.repair.data.entity.TicketEntity
import com.heating.repair.data.repo.TicketRepository
import com.heating.repair.model.TicketStatus
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TicketDetailViewModel(
    private val repository: TicketRepository,
    private val ticketId: String
) : ViewModel() {

    val ticket: StateFlow<TicketEntity?> = repository.observeTicket(ticketId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val history: StateFlow<List<HistoryEntity>> = repository.observeHistory(ticketId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun save(edited: TicketEntity, onSaved: () -> Unit) {
        viewModelScope.launch {
            val original = repository.getTicket(ticketId)
            if (original != null) {
                repository.saveEdits(original, edited)
            }
            onSaved()
        }
    }

    fun toggleStatus(current: TicketEntity) {
        val next = if (current.status.isDone) TicketStatus.UNDONE else TicketStatus.DONE
        viewModelScope.launch { repository.setStatus(ticketId, next) }
    }

    fun setStatus(status: TicketStatus) {
        viewModelScope.launch { repository.setStatus(ticketId, status) }
    }

    fun saveNote(note: String) {
        viewModelScope.launch { repository.setContactNote(ticketId, note) }
    }

    fun logCall() {
        viewModelScope.launch { repository.logCall(ticketId) }
    }

    fun delete(onDeleted: () -> Unit) {
        viewModelScope.launch {
            repository.softDelete(ticketId)
            onDeleted()
        }
    }
}
