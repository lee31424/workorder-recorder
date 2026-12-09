package com.heating.repair.ui.imports

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.heating.repair.data.repo.TicketRepository
import com.heating.repair.data.settings.SettingsRepository
import com.heating.repair.model.TicketSource
import com.heating.repair.model.TicketStatus
import com.heating.repair.parse.CommunityRegistry
import com.heating.repair.parse.TicketParser
import kotlinx.coroutines.launch

class ImportViewModel(
    private val repository: TicketRepository,
    private val settingsRepository: SettingsRepository,
    private val fromShare: Boolean
) : ViewModel() {

    var inputText by mutableStateOf("")
        private set

    var drafts by mutableStateOf<List<DraftTicket>>(emptyList())
        private set

    var parseWarnings by mutableStateOf<List<String>>(emptyList())
        private set

    var communities by mutableStateOf(CommunityRegistry.DEFAULT_COMMUNITIES)
        private set

    var defaultStatus by mutableStateOf(TicketStatus.UNDONE)
        private set

    var parsing by mutableStateOf(false)
        private set

    var saving by mutableStateOf(false)
        private set

    var message by mutableStateOf<String?>(null)
        private set

    private var existingFingerprints: Set<String> = emptySet()

    init {
        viewModelScope.launch {
            settingsRepository.settings.collect { value ->
                communities = value.communities
                defaultStatus = value.defaultStatus
            }
        }
    }

    fun setInput(text: String) {
        inputText = text
    }

    /** 分享进来的文本：首次进入自动填好并解析 */
    fun prefillIfNeeded(text: String) {
        if (text.isBlank()) return
        if (inputText.isNotBlank()) return
        inputText = text
        parse()
    }

    fun parse() {
        val text = inputText
        if (text.isBlank()) {
            message = "先粘贴报修文本"
            return
        }
        parsing = true
        viewModelScope.launch {
            val parser = TicketParser(CommunityRegistry(communities, CommunityRegistry.DEFAULT_ALIASES))
            val report = parser.parse(text)
            existingFingerprints = runCatching { repository.existingFingerprints() }.getOrDefault(emptySet())
            drafts = report.tickets.map { parsed ->
                val draft = DraftTicket.from(parsed)
                draft.copy(duplicate = existingFingerprints.contains(draft.fingerprint()))
            }
            parseWarnings = report.warnings
            parsing = false
            if (drafts.isEmpty()) {
                message = "没解析出工单，可检查文本或手动新建"
            }

            // 陌生小区自动进名单
            val unknown = drafts.mapNotNull { it.community.trim().takeIf(String::isNotBlank) }
                .distinct()
                .filter { it !in communities }
            if (unknown.isNotEmpty()) {
                runCatching { settingsRepository.addCommunities(unknown) }
                communities = (communities + unknown).distinct()
            }
        }
    }

    fun updateDraft(index: Int, transform: (DraftTicket) -> DraftTicket) {
        drafts = drafts.mapIndexed { i, draft -> if (i == index) transform(draft) else draft }
    }

    fun toggleSelected(index: Int) {
        updateDraft(index) { it.copy(selected = !it.selected) }
    }

    fun removeDraft(index: Int) {
        drafts = drafts.filterIndexed { i, _ -> i != index }
    }

    fun save(onDone: () -> Unit) {
        val toSave = drafts.filter { it.selected }
        if (toSave.isEmpty()) {
            message = "没有勾选任何工单"
            return
        }
        saving = true
        viewModelScope.launch {
            val entities = toSave.map { it.toEntity(defaultStatus) }
            val source = if (fromShare) TicketSource.SHARE else TicketSource.PASTE
            val count = repository.createTickets(entities, source)
            saving = false
            message = "已保存 $count 条工单"
            onDone()
        }
    }

    fun consumeMessage() {
        message = null
    }
}
