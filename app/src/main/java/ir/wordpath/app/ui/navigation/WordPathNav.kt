package ir.wordpath.app.ui.navigation

import android.net.Uri
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import ir.wordpath.app.AppContainer
import ir.wordpath.app.ui.screens.AddWordScreen
import ir.wordpath.app.ui.screens.AssistantScreen
import ir.wordpath.app.ui.screens.BackupScreen
import ir.wordpath.app.ui.screens.HomeScreen
import ir.wordpath.app.ui.screens.MyWordsScreen
import ir.wordpath.app.ui.screens.PracticeScreen
import ir.wordpath.app.ui.screens.ProgressScreen
import ir.wordpath.app.ui.screens.ReadingScreen
import ir.wordpath.app.ui.screens.SettingsScreen
import ir.wordpath.app.ui.screens.WordDetailScreen

private data class Tab(
    val route: String,
    val label: String,
    val icon: ImageVector,
)

private val tabs = listOf(
    Tab("home", "خانه", Icons.Rounded.Home),
    Tab("words", "لغت‌نامه من", Icons.AutoMirrored.Rounded.MenuBook),
    Tab("practice", "تمرین", Icons.Rounded.School),
    Tab("progress", "پیشرفت", Icons.Rounded.Insights),
    Tab("assistant", "دستیار", Icons.Rounded.AutoAwesome),
)

@Composable
fun WordPathNav(
    container: AppContainer,
    sharedText: String?,
    onSharedTextHandled: () -> Unit,
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val route = backStackEntry?.destination?.route
    val showBottomBar = tabs.any { it.route == route }

    LaunchedEffect(sharedText) {
        if (!sharedText.isNullOrBlank()) {
            navController.navigate("add?text=${Uri.encode(sharedText.trim())}") {
                launchSingleTop = true
            }
            onSharedTextHandled()
        }
    }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    tabs.forEach { tab ->
                        NavigationBarItem(
                            selected = route == tab.route,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(navController.graph.startDestinationId) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(tab.icon, contentDescription = tab.label) },
                            label = { Text(tab.label) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.padding(padding),
        ) {
            composable("home") {
                HomeScreen(
                    container = container,
                    onOpenWord = { term -> navController.navigate("word/${Uri.encode(term)}") },
                    onAddWord = { navController.navigate("add?text=") },
                    onStartReview = { navController.navigate("practice") },
                    onOpenReading = { navController.navigate("reading") },
                    onOpenSettings = { navController.navigate("settings") },
                )
            }
            composable("words") {
                MyWordsScreen(
                    container = container,
                    onOpenWord = { term -> navController.navigate("word/${Uri.encode(term)}") },
                    onAddWord = { navController.navigate("add?text=") },
                )
            }
            composable("practice") {
                PracticeScreen(container = container, onGoToWords = { navController.navigate("words") })
            }
            composable("progress") {
                ProgressScreen(container = container, onOpenWord = { term ->
                    navController.navigate("word/${Uri.encode(term)}")
                })
            }
            composable("assistant") {
                AssistantScreen(container = container)
            }
            composable("reading") {
                ReadingScreen(
                    container = container,
                    onOpenWord = { term -> navController.navigate("word/${Uri.encode(term)}") },
                )
            }
            composable(
                route = "add?text={text}",
                arguments = listOf(navArgument("text") {
                    type = NavType.StringType
                    defaultValue = ""
                }),
            ) { entry ->
                val text = entry.arguments?.getString("text").orEmpty()
                AddWordScreen(
                    container = container,
                    initialText = Uri.decode(text),
                    onBack = { navController.popBackStack() },
                    onOpenWord = { term ->
                        navController.navigate("word/${Uri.encode(term)}") {
                            popUpTo("home")
                        }
                    },
                )
            }
            composable(
                route = "word/{term}",
                arguments = listOf(navArgument("term") { type = NavType.StringType }),
            ) { entry ->
                val term = Uri.decode(entry.arguments?.getString("term").orEmpty())
                WordDetailScreen(
                    container = container,
                    term = term,
                    onBack = { navController.popBackStack() },
                    onOpenWord = { next -> navController.navigate("word/${Uri.encode(next)}") },
                )
            }
            composable("settings") {
                SettingsScreen(
                    container = container,
                    onBack = { navController.popBackStack() },
                    onOpenBackup = { navController.navigate("backup") },
                )
            }
            composable("backup") {
                BackupScreen(
                    container = container,
                    onBack = { navController.popBackStack() },
                )
            }
        }
    }
}
