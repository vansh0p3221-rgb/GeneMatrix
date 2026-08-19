package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.*
import com.example.ui.screens.*
import com.example.ui.theme.*
import com.example.ui.viewmodel.BioViewModel

sealed class Screen(val route: String, val title: String, val icon: ImageVector) {
    object Home : Screen("home", "Suite", Icons.Default.Biotech)
    object Alignment : Screen("alignment", "Align", Icons.Default.CompareArrows)
    object Blast : Screen("blast", "BLAST", Icons.Default.Search)
    object Tree : Screen("phylo_tree", "Phylo", Icons.Default.AccountTree)
    object Tools : Screen("genomics_tools", "Tools", Icons.Default.Science)
    object History : Screen("history", "Notebook", Icons.Default.Bookmarks)

    // Sub-screens
    object DnaAnalyzer : Screen("dna_analyzer", "DNA Stats", Icons.Default.Analytics)
    object Transcription : Screen("transcription", "RNA & ORFs", Icons.Default.Translate)
    object ProteinStructure : Screen("protein_structure", "Protein 3D", Icons.Default.ViewInAr)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BioGenomixTheme {
                val bioViewModel: BioViewModel = viewModel()
                val navController = rememberNavController()
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = navBackStackEntry?.destination?.route

                val bottomNavItems = listOf(
                    Screen.Home,
                    Screen.Alignment,
                    Screen.Blast,
                    Screen.Tree,
                    Screen.Tools,
                    Screen.History
                )

                val showBottomBar = currentRoute in bottomNavItems.map { it.route }

                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    bottomBar = {
                        if (showBottomBar) {
                            NavigationBar(
                                containerColor = BioDarkSurface,
                                contentColor = BioNeonGreenPrimary,
                                tonalElevation = 0.dp
                            ) {
                                bottomNavItems.forEach { screen ->
                                    val isSelected = currentRoute == screen.route
                                    NavigationBarItem(
                                        icon = { Icon(screen.icon, contentDescription = screen.title) },
                                        label = { Text(screen.title, style = TextStyle(fontSize = 10.sp)) },
                                        selected = isSelected,
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = BioNeonGreenPrimary,
                                            selectedTextColor = BioNeonGreenPrimary,
                                            indicatorColor = BioDarkSurfaceElevated,
                                            unselectedIconColor = Color(0xFF71717A),
                                            unselectedTextColor = Color(0xFF71717A)
                                        ),
                                        onClick = {
                                            if (currentRoute != screen.route) {
                                                navController.navigate(screen.route) {
                                                    popUpTo(navController.graph.findStartDestination().id) {
                                                        saveState = true
                                                    }
                                                    launchSingleTop = true
                                                    restoreState = true
                                                }
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = Screen.Home.route,
                        modifier = Modifier.padding(innerPadding)
                    ) {
                        composable(Screen.Home.route) {
                            HomeScreen(
                                viewModel = bioViewModel,
                                onNavigateToTool = { route ->
                                    navController.navigate(route)
                                }
                            )
                        }

                        composable(Screen.DnaAnalyzer.route) {
                            DnaAnalyzerScreen(
                                viewModel = bioViewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Screen.Transcription.route) {
                            TranscriptionTranslationScreen(
                                viewModel = bioViewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Screen.ProteinStructure.route) {
                            ProteinStructureScreen(
                                viewModel = bioViewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Screen.Alignment.route) {
                            SequenceAlignmentScreen(
                                viewModel = bioViewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Screen.Blast.route) {
                            BlastSearchScreen(
                                viewModel = bioViewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Screen.Tree.route) {
                            PhyloTreeScreen(
                                viewModel = bioViewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Screen.Tools.route) {
                            GenomicsToolsScreen(
                                viewModel = bioViewModel,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(Screen.History.route) {
                            HistoryScreen(
                                viewModel = bioViewModel,
                                onLoadSequence = {
                                    navController.navigate(Screen.Home.route) {
                                        popUpTo(Screen.Home.route) { inclusive = true }
                                    }
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
