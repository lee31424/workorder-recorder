package com.heating.repair

import android.app.Application
import android.content.Context
import com.heating.repair.data.DeviceIdentity
import com.heating.repair.data.db.AppDatabase
import com.heating.repair.data.repo.TicketRepository
import com.heating.repair.data.settings.SettingsRepository
import com.heating.repair.data.settings.ThemeController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** 手写依赖容器：应用规模不大，不引 Hilt */
class AppGraph(context: Context) {

    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database: AppDatabase = AppDatabase.get(context)
    val deviceId: String = DeviceIdentity.getOrCreate(context)
    val repository: TicketRepository = TicketRepository(
        ticketDao = database.ticketDao(),
        historyDao = database.historyDao(),
        deviceId = deviceId
    )
    val settings: SettingsRepository = SettingsRepository(context)
    val theme: ThemeController = ThemeController(context)

    init {
        // 启动时清理回收站里超过保留期的工单
        applicationScope.launch {
            runCatching { repository.purgeExpiredTrash() }
        }
    }
}

class HeatingApp : Application() {

    lateinit var graph: AppGraph
        private set

    override fun onCreate() {
        super.onCreate()
        graph = AppGraph(this)
    }
}
