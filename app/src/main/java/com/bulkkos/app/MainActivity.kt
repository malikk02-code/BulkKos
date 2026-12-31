package com.bulkkos.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.bulkkos.app.alarm.AlarmSoundService
import com.bulkkos.app.ui.BulkKosViewModel
import com.bulkkos.app.ui.dashboard.DashboardScreen
import com.bulkkos.app.ui.foods.FoodsScreen
import com.bulkkos.app.ui.onboarding.OnboardingScreen
import com.bulkkos.app.ui.progress.ProgressAndAlarmScreen
import com.bulkkos.app.ui.theme.BulkKosTheme
import com.bulkkos.app.ui.workout.WorkoutScreen

class MainActivity : ComponentActivity() {

    companion object {
        const val EXTRA_OPEN_TAB = "extra_open_tab"
        const val EXTRA_STOP_ALARM_SERVICE = "extra_stop_alarm_service"
    }

    private val initialTabState = mutableIntStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIncomingIntent(intent)

        setContent {
            val vm: BulkKosViewModel = viewModel()
            val darkMode by vm.darkMode.collectAsState()
            val profile by vm.profile.collectAsState()
            val foods by vm.foods.collectAsState()
            val presets by vm.presets.collectAsState()
            val todayFoodLogs by vm.todayFoodLogs.collectAsState()
            val todayWaterMl by vm.todayWaterMl.collectAsState()
            val dailyTotals by vm.dailyTotals.collectAsState()
            val shoppingItems by vm.shoppingItems.collectAsState()
            val exercises by vm.exercises.collectAsState()
            val sessions by vm.sessions.collectAsState()
            val allSetLogs by vm.allSetLogs.collectAsState()
            val weights by vm.weights.collectAsState()
            val alarms by vm.alarms.collectAsState()
            val restSeconds by vm.restSeconds.collectAsState()

            val snackbarHostState = remember { SnackbarHostState() }
            LaunchedEffect(Unit) {
                vm.snackbarMessage.collect { msg ->
                    snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
                }
            }

            BulkKosTheme(darkTheme = darkMode) {
                val currentProfile = profile
                if (currentProfile == null) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else if (!currentProfile.onboardingCompleted) {
                    OnboardingScreen(
                        initialProfile = currentProfile,
                        onComplete = { completedProfile ->
                            vm.saveProfile(completedProfile, "Setup selesai! Selamat memulai BulkKos!")
                            vm.rescheduleAllAlarms()
                        }
                    )
                } else {
                    var selectedTab by initialTabState
                    val navItems = listOf(
                        Triple(0, "Beranda", Icons.Default.Home),
                        Triple(1, "Makanan", Icons.Default.Restaurant),
                        Triple(2, "Latihan", Icons.Default.FitnessCenter),
                        Triple(3, "Progres", Icons.AutoMirrored.Filled.TrendingUp)
                    )

                    Scaffold(
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        bottomBar = {
                            NavigationBar {
                                navItems.forEach { (idx, label, icon) ->
                                    NavigationBarItem(
                                        selected = selectedTab == idx,
                                        onClick = { selectedTab = idx },
                                        icon = { Icon(icon, contentDescription = label) },
                                        label = { Text(label) }
                                    )
                                }
                            }
                        }
                    ) { innerPadding ->
                        Box(modifier = Modifier.padding(innerPadding)) {
                            when (selectedTab) {
                                0 -> DashboardScreen(
                                    viewModel = vm,
                                    profile = currentProfile,
                                    foods = foods,
                                    presets = presets,
                                    todayLogs = todayFoodLogs,
                                    todayWaterMl = todayWaterMl,
                                    dailyTotals = dailyTotals,
                                    alarms = alarms,
                                    onGoToWorkout = { selectedTab = 2 }
                                )
                                1 -> FoodsScreen(
                                    viewModel = vm,
                                    foods = foods,
                                    presets = presets,
                                    shoppingItems = shoppingItems
                                )
                                2 -> WorkoutScreen(
                                    viewModel = vm,
                                    profile = currentProfile,
                                    exercises = exercises,
                                    sessions = sessions,
                                    allSetLogs = allSetLogs,
                                    defaultRestSeconds = restSeconds
                                )
                                3 -> ProgressAndAlarmScreen(
                                    viewModel = vm,
                                    profile = currentProfile,
                                    weights = weights,
                                    dailyTotals = dailyTotals,
                                    alarms = alarms,
                                    darkMode = darkMode
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return
        if (intent.getBooleanExtra(EXTRA_STOP_ALARM_SERVICE, false)) {
            startService(
                Intent(this, AlarmSoundService::class.java).apply {
                    action = AlarmSoundService.ACTION_STOP_ALARM
                }
            )
        }
        val tab = intent.getIntExtra(EXTRA_OPEN_TAB, -1)
        if (tab in 0..3) {
            initialTabState.intValue = tab
        }
    }
}
