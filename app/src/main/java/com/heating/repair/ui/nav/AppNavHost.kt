package com.heating.repair.ui.nav

import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.heating.repair.parse.TicketParser
import com.heating.repair.ui.detail.TicketDetailScreen
import com.heating.repair.ui.imports.TicketImportScreen
import com.heating.repair.ui.list.TicketListScreen
import com.heating.repair.ui.settings.CommunitiesScreen
import com.heating.repair.ui.settings.SettingsScreen
import com.heating.repair.ui.trash.TrashScreen

object Routes {
    const val LIST = "list"
    const val IMPORT = "import?text={text}"
    const val DETAIL = "detail/{id}"
    const val SETTINGS = "settings"
    const val COMMUNITIES = "communities"
    const val TRASH = "trash"

    fun importWithText(text: String): String = "import?text=" + Uri.encode(text)
    fun detail(id: String): String = "detail/$id"
}

@Composable
fun AppNavHost(sharedText: String?) {
    val navController = rememberNavController()
    val consumedSharedText = remember { arrayOfNulls<String>(1) }
    val context = LocalContext.current
    val clipboardChecked = remember { arrayOf(false) }

    NavHost(navController = navController, startDestination = Routes.LIST) {

        composable(Routes.LIST) {
            TicketListScreen(
                onOpenTicket = { id -> navController.navigate(Routes.detail(id)) },
                onImport = { navController.navigate("import") },
                onSettings = { navController.navigate(Routes.SETTINGS) },
                onOpenTrash = { navController.navigate(Routes.TRASH) }
            )
        }

        composable(
            route = Routes.IMPORT,
            arguments = listOf(
                navArgument("text") {
                    type = NavType.StringType
                    defaultValue = ""
                }
            )
        ) { entry ->
            TicketImportScreen(
                initialText = entry.arguments?.getString("text").orEmpty(),
                fromShare = !sharedText.isNullOrBlank(),
                onBack = { navController.popBackStack() },
                onSaved = {
                    navController.popBackStack(Routes.LIST, inclusive = false)
                }
            )
        }

        composable(
            route = Routes.DETAIL,
            arguments = listOf(navArgument("id") { type = NavType.StringType })
        ) { entry ->
            TicketDetailScreen(
                ticketId = entry.arguments?.getString("id").orEmpty(),
                onBack = { navController.popBackStack() }
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                onBack = { navController.popBackStack() },
                onOpenCommunities = { navController.navigate(Routes.COMMUNITIES) }
            )
        }

        composable(Routes.COMMUNITIES) {
            CommunitiesScreen(onBack = { navController.popBackStack() })
        }

        composable(Routes.TRASH) {
            TrashScreen(onBack = { navController.popBackStack() })
        }
    }

    // 从微信分享进来：直接跳到确认页
    LaunchedEffect(sharedText) {
        val text = sharedText
        if (!text.isNullOrBlank() && consumedSharedText[0] != text) {
            consumedSharedText[0] = text
            navController.navigate(Routes.importWithText(text))
        }
    }

    // 冷启动时预读剪贴板：像报修信息就直接弹确认页（每次进程只尝试一次）
    LaunchedEffect(Unit) {
        if (clipboardChecked[0] || !sharedText.isNullOrBlank()) return@LaunchedEffect
        clipboardChecked[0] = true
        val text = runCatching {
            val manager = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            manager.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
        }.getOrNull()
        if (!text.isNullOrBlank() && looksLikeRepairInfo(text)) {
            navController.navigate(Routes.importWithText(text))
        }
    }
}
