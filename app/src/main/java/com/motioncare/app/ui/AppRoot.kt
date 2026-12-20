package com.motioncare.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.motioncare.app.ui.theme.Navy

@Composable
fun AppRoot() {
    val vm: MainViewModel = hiltViewModel()
    val state by vm.appState.collectAsStateWithLifecycle()
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.refreshPermissions() }

    val s = state
    if (s == null) {
        Box(Modifier.fillMaxSize().background(Navy))
        return
    }
    if (!s.onboardingDone) {
        OnboardingScreen(vm)
        return
    }

    var tab by rememberSaveable { mutableIntStateOf(0) }
    val items: List<Pair<String, ImageVector>> = listOf(
        "Dashboard" to Icons.Filled.Home,
        "Focus" to Icons.Filled.PlayArrow,
        "Settings" to Icons.Filled.Settings,
    )
    Scaffold(
        containerColor = Navy,
        bottomBar = {
            NavigationBar {
                items.forEachIndexed { i, (label, icon) ->
                    NavigationBarItem(
                        selected = tab == i,
                        onClick = { tab = i },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label) },
                    )
                }
            }
        },
    ) { inner ->
        Box(Modifier.padding(inner)) {
            when (tab) {
                0 -> DashboardScreen(vm, s)
                1 -> FocusScreen(vm, s)
                else -> SettingsScreen(vm, s)
            }
        }
    }
}
