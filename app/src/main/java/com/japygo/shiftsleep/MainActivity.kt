package com.japygo.shiftsleep

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.japygo.shiftsleep.ui.theme.ShiftSleepTheme
import com.japygo.shiftsleep.ui.feature.settings.SettingsScreen
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MainViewModel = androidx.hilt.navigation.compose.hiltViewModel()
            val startDestination by viewModel.startDestination.collectAsState()
            
            if (startDestination == "loading") {
                // Keep default splash or show loading
            } else {
                ShiftSleepTheme {
                    Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background,
                    ) {
                        val navController = rememberNavController()
                        NavHost(navController = navController, startDestination = startDestination) {
                            composable("onboarding") {
                                com.japygo.shiftsleep.ui.feature.onboarding.OnboardingScreen(
                                    onOnboardingFinished = {
                                        navController.navigate("home") {
                                            popUpTo("onboarding") { inclusive = true }
                                        }
                                    }
                                )
                            }
                            composable("home") {
                                com.japygo.shiftsleep.ui.feature.home.HomeScreen(
                                    onNavigateToSleep = {
                                        navController.navigate("sleep_mode")
                                    },
                                    onNavigateToSchedule = {
                                        navController.navigate("schedule")
                                    },
                                    onNavigateToSettings = {
                                        navController.navigate("settings")
                                    },
                                    onNavigateToAnalysis = {
                                        navController.navigate("sleep_analysis")
                                    },
                                    onNavigateToHistory = {
                                        navController.navigate("sleep_history")
                                    }
                                )
                            }
                            composable("settings") {
                                SettingsScreen(
                                    onNavigateBack = {
                                        navController.popBackStack()
                                    },
                                    onNavigateToBatteryGuide = {
                                        navController.navigate("battery_guide")
                                    }
                                )
                            }
                            composable("battery_guide") {
                                com.japygo.shiftsleep.ui.feature.settings.BatteryGuideScreen(
                                    onNavigateBack = {
                                        navController.popBackStack()
                                    }
                                )
                            }
                            composable("schedule") {
                                com.japygo.shiftsleep.ui.feature.schedule.ScheduleScreen(
                                    onNavigateToSleep = {
                                        navController.navigate("sleep_mode")
                                    }
                                )
                            }
                            composable("sleep_mode") {
                                com.japygo.shiftsleep.ui.feature.sleep.SleepModeScreen(
                                    onNavigateBack = {
                                        navController.popBackStack()
                                    },
                                    onNavigateToAnalysis = {
                                        // Pop sleep mode and go to analysis so back button goes to home
                                        navController.navigate("sleep_analysis") {
                                            popUpTo("home") { saveState = false }
                                        }
                                    }
                                )
                            }
                            composable("sleep_history") {
                                com.japygo.shiftsleep.ui.feature.analysis.SleepHistoryScreen(
                                    onNavigateBack = {
                                        navController.popBackStack()
                                    },
                                    onNavigateToDetail = { sessionId ->
                                        navController.navigate("sleep_analysis?sessionId=$sessionId")
                                    }
                                )
                            }
                            composable(
                                route = "sleep_analysis?sessionId={sessionId}",
                                arguments = listOf(
                                    androidx.navigation.navArgument("sessionId") {
                                        type = androidx.navigation.NavType.LongType
                                        defaultValue = -1L
                                    }
                                )
                            ) {
                                com.japygo.shiftsleep.ui.feature.analysis.SleepAnalysisScreen(
                                    onNavigateBack = {
                                        navController.popBackStack("home", inclusive = false)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}