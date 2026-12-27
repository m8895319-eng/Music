package com.nextmusic.app

import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.nextmusic.app.core.theme.NextMusicTheme
import com.nextmusic.app.domain.model.ThemeMode
import com.nextmusic.app.ui.components.BottomBar
import com.nextmusic.app.ui.components.MiniPlayer
import com.nextmusic.app.ui.components.bottomNavItems
import com.nextmusic.app.ui.screens.*
import com.nextmusic.app.ui.viewmodel.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NextMusicRoot() {
    val context = LocalContext.current
    val app = context.applicationContext as NextMusicApp
    val factory = app.container.factory
    val navController = rememberNavController()

    val homeVm: HomeViewModel = viewModel(factory = factory)
    val searchVm: SearchViewModel = viewModel(factory = factory)
    val libraryVm: LibraryViewModel = viewModel(factory = factory)
    val radioVm: RadioViewModel = viewModel(factory = factory)
    val profileVm: ProfileViewModel = viewModel(factory = factory)
    val importVm: ImportViewModel = viewModel(factory = factory)
    val playerVm: PlayerViewModel = viewModel(factory = factory)

    val themeMode by app.container.settingsStore.theme.collectAsState(initial = ThemeMode.DARK)
    val volume by app.container.settingsStore.volume.collectAsState(initial = 1f)
    val player by playerVm.player.collectAsState()
    val playerError by playerVm.error.collectAsState(initial = null)
    val operationError by playerVm.operationError.collectAsState(initial = null)
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(player, volume) { playerVm.setVolume(volume) }
    LaunchedEffect(operationError) {
        val message = operationError ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        playerVm.clearOperationError()
    }
    LaunchedEffect(playerError) {
        val message = playerError ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(message)
        playerVm.clearError()
    }

    NextMusicTheme(themeMode = themeMode) {
        val backStackEntry by navController.currentBackStackEntryAsState()
        val route = backStackEntry?.destination?.route ?: "home"
        val isTab = bottomNavItems.any { it.route == route }
        val showMiniPlayer = route != "player"

        Scaffold(
            containerColor = androidx.compose.material3.MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (isTab) {
                    BottomBar(selectedRoute = route, onSelect = { destination ->
                        navController.navigate(destination) {
                            popUpTo(navController.graph.startDestinationId) { saveState = true }
                            launchSingleTop = true
                            restoreState = true
                        }
                    })
                }
            },
        ) { innerPadding ->
            Column(Modifier.padding(innerPadding).fillMaxSize()) {
                NavHost(
                    navController = navController,
                    startDestination = "home",
                    modifier = Modifier.weight(1f).fillMaxSize(),
                ) {
                    composable("home") { HomeScreen(navController, homeVm, playerVm) }
                    composable("search") { SearchScreen(navController, searchVm, playerVm) }
                    composable("library") { LibraryScreen(navController, libraryVm, playerVm) }
                    composable("radio") { RadioScreen(navController, radioVm, playerVm) }
                    composable("profile") { ProfileScreen(navController, profileVm) }
                    composable("import") { ImportScreen(navController, importVm) }
                    composable("player") { PlayerScreen(navController, playerVm) }
                    composable("playlist/{id}") { entry ->
                        PlaylistDetailScreen(navController, Uri.decode(entry.arguments?.getString("id") ?: ""), libraryVm, playerVm)
                    }
                    composable("album/{id}") { entry ->
                        AlbumDetailScreen(navController, Uri.decode(entry.arguments?.getString("id") ?: ""), libraryVm, playerVm)
                    }
                    composable("artist/{id}") { entry ->
                        ArtistDetailScreen(navController, Uri.decode(entry.arguments?.getString("id") ?: ""), libraryVm, playerVm)
                    }
                    composable("genre/{key}") { entry ->
                        val key = Uri.decode(entry.arguments?.getString("key") ?: "")
                        GenreMoodScreen(navController, key, true, key, libraryVm, playerVm)
                    }
                    composable("mood/{key}") { entry ->
                        val key = Uri.decode(entry.arguments?.getString("key") ?: "")
                        GenreMoodScreen(navController, key, false, key, libraryVm, playerVm)
                    }
                    composable("station/{id}") { entry ->
                        RadioStationScreen(navController, Uri.decode(entry.arguments?.getString("id") ?: ""), radioVm, playerVm)
                    }
                }
                if (showMiniPlayer) {
                    MiniPlayer(viewModel = playerVm, onOpen = { navController.navigate("player") })
                }
            }
        }
    }
}
