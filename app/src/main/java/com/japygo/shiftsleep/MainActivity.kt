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
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ShiftSleepTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    val navController = rememberNavController()
                    NavHost(navController = navController, startDestination = "home") {
                        composable("home") {
                            com.japygo.shiftsleep.ui.feature.home.HomeScreen(
                                onNavigateToSleep = {
                                    navController.navigate("sleep_mode")
                                },
                                onNavigateToSchedule = {
                                    navController.navigate("schedule")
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
                        composable("sleep_analysis") {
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