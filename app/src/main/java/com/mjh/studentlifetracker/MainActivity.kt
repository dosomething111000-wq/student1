package com.mjh.studentlifetracker

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color as AColor
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.mjh.studentlifetracker.ui.LocalLang
import com.mjh.studentlifetracker.ui.SltTheme
import com.mjh.studentlifetracker.ui.screens.*
import com.mjh.studentlifetracker.ui.tr
import com.mjh.studentlifetracker.ui.vm.*

class MainActivity : ComponentActivity() {
    private val notifPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(AColor.TRANSPARENT))
        val container = (application as SltApp).container
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS)

        setContent {
            val lang by container.prefs.lang.collectAsStateWithLifecycle()
            CompositionLocalProvider(LocalLang provides lang) {
                SltTheme { AppRoot(container) }
            }
        }
    }
}

private data class NavTab(val route: String, val icon: ImageVector, val en: String, val bn: String)

private val TABS = listOf(
    NavTab("home", Icons.Filled.Home, "Home", "হোম"),
    NavTab("routine", Icons.Filled.CalendarMonth, "Routine", "রুটিন"),
    NavTab("timer", Icons.Filled.Timer, "Timer", "টাইমার"),
    NavTab("tasks", Icons.Filled.Checklist, "Tasks", "টাস্ক"),
    NavTab("progress", Icons.Filled.EmojiEvents, "Progress", "অগ্রগতি")
)

private fun NavController.goTab(route: String) = navigate(route) {
    popUpTo("home") { saveState = true }
    launchSingleTop = true
    restoreState = true
}

@Composable
fun AppRoot(c: AppContainer) {
    val factory = remember { VmFactory(c) }
    val nav = rememberNavController()
    val route = nav.currentBackStackEntryAsState().value?.destination?.route

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        bottomBar = {
            if (TABS.any { it.route == route }) {
                NavigationBar {
                    TABS.forEach { t ->
                        NavigationBarItem(
                            selected = route == t.route,
                            onClick = { nav.goTab(t.route) },
                            icon = { Icon(t.icon, null) },
                            label = { Text(tr(t.en, t.bn), maxLines = 1) }
                        )
                    }
                }
            }
        }
    ) { pad ->
        NavHost(nav, startDestination = "home", modifier = Modifier.padding(pad)) {
            composable("home") {
                DashboardScreen(
                    viewModel<DashboardVM>(factory = factory),
                    onSettings = { nav.navigate("settings") },
                    onStartFocus = { nav.goTab("timer") }
                )
            }
            composable("routine") { RoutineScreen(viewModel<RoutineVM>(factory = factory)) }
            composable("timer") { TimerScreen(viewModel<TimerVM>(factory = factory)) }
            composable("tasks") { TasksScreen(viewModel<TasksVM>(factory = factory)) }
            composable("progress") { ProgressScreen(viewModel<ProgressVM>(factory = factory)) }
            composable("settings") { SettingsScreen(viewModel<SettingsVM>(factory = factory), onBack = { nav.popBackStack() }) }
        }
    }
}
