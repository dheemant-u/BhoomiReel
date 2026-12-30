package com.bhoomireel.app

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.bhoomireel.app.ui.*
import org.osmdroid.config.Configuration
import java.io.File

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Configuration.getInstance().apply {
            userAgentValue = packageName
            osmdroidBasePath = File(cacheDir, "map")
            osmdroidTileCache = File(cacheDir, "map/tiles").apply { mkdirs() }
        }
        enableEdgeToEdge()
        setContent { AppTheme { AppRoot(vm) } }
    }

    override fun onStop() {
        super.onStop()
        vm.saveNow()
    }
}

private class BottomTab(val route: String, val label: String, val icon: ImageVector)

private val tabs = listOf(
    BottomTab("feed", "Videos", Icons.Filled.PlayArrow),
    BottomTab("map", "Map", Icons.Filled.LocationOn),
    BottomTab("post", "Post", Icons.Filled.Add),
    BottomTab("inbox", "Inbox", Icons.Filled.Email),
    BottomTab("me", "Me", Icons.Filled.Person),
)

private fun NavHostController.openTab(route: String) = navigate(route) {
    popUpTo(graph.findStartDestination().id) { saveState = true }
    launchSingleTop = true
    restoreState = true
}

@Composable
private fun AppRoot(vm: AppViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val nav = rememberNavController()
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route?.substringBefore('?')
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(Unit) { vm.notices.collect { snackbar.showSnackbar(it) } }

    // White status icons over the videos, normal ones everywhere else.
    val view = LocalView.current
    val dark = isSystemInDarkTheme()
    SideEffect {
        (view.context as? Activity)?.window?.let {
            WindowCompat.getInsetsController(it, view).isAppearanceLightStatusBars = !dark && route != "feed"
        }
    }

    val open: (String) -> Unit = { target ->
        if (tabs.any { it.route == target }) nav.openTab(target) else nav.navigate(target) { launchSingleTop = true }
    }
    val back: () -> Unit = { nav.popBackStack() }

    val showTabs = tabs.any { it.route == route }

    Scaffold(
        contentWindowInsets = WindowInsets(0),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar, if (showTabs) Modifier else Modifier.navigationBarsPadding()) },
        bottomBar = {
            if (showTabs) NavigationBar {
                tabs.forEach { tab ->
                    NavigationBarItem(
                        selected = tab.route == route,
                        onClick = { nav.openTab(tab.route) },
                        icon = { Icon(tab.icon, contentDescription = null) },
                        label = { Text(tab.label) },
                    )
                }
            }
        },
    ) { padding ->
        val frame = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)
        Box(if (showTabs) frame else frame.navigationBarsPadding()) {
            NavHost(nav, startDestination = "feed") {
                composable("feed") { FeedScreen(state, vm, open) }
                composable("map?focus={focus}", listOf(navArgument("focus") { type = NavType.StringType; nullable = true; defaultValue = null })) {
                    MapScreen(state, it.arguments?.getString("focus"), open)
                }
                composable("post") { PostScreen(state, vm, open) }
                composable("inbox") { InboxScreen(state, vm, open) }
                composable("me") { MeScreen(state, vm, open) }
                composable("search") { SearchScreen(state, open, back) }
                composable("saved") { SavedScreen(state, vm, open, back) }
                composable("dashboard") { DashboardScreen(state, vm, open, back) }
                composable("listing/{id}") { DetailScreen(it.arguments?.getString("id").orEmpty(), state, vm, open, back) }
                composable("chat/{id}") { ChatScreen(it.arguments?.getString("id").orEmpty(), state, vm, open, back) }
                composable("boundary") {
                    BoundaryScreen(
                        state.draft,
                        onDone = { at, boundary -> vm.editDraft { copy(at = at, boundary = boundary) }; back() },
                        onBack = back,
                    )
                }
            }
        }
    }
}
