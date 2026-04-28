package com.fitmedia

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.fitmedia.ui.navigation.NavRoutes
import com.fitmedia.ui.queue.QueueScreen
import com.fitmedia.ui.result.ResultScreen
import com.fitmedia.ui.settings.SettingsScreen
import com.fitmedia.ui.theme.FitMediaTheme
import androidx.compose.runtime.LaunchedEffect
import androidx.hilt.navigation.compose.hiltViewModel
import com.fitmedia.ui.queue.QueueViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FitMediaTheme {
                FitMediaApp(intent = intent)
            }
        }
    }
}

@Composable
fun FitMediaApp(intent: android.content.Intent? = null) {
    val navController = rememberNavController()
    val queueViewModel: QueueViewModel = hiltViewModel()

    LaunchedEffect(intent) {
        if (intent != null) {
            val context = navController.context
            queueViewModel.loadFromIntent(intent, context)
            navController.navigate(NavRoutes.Queue.route) {
                popUpTo(NavRoutes.Queue.route) { inclusive = true }
            }
        }
    }
    
    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = NavRoutes.Queue.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(NavRoutes.Queue.route) {
                QueueScreen(onNavigateToResult = {
                    navController.navigate(NavRoutes.Result.route)
                }, onNavigateToSettings = {
                    navController.navigate(NavRoutes.Settings.route)
                })
            }
            composable(NavRoutes.Result.route) {
                ResultScreen(onBack = {
                    navController.popBackStack()
                })
            }
            composable(NavRoutes.Settings.route) {
                SettingsScreen(onBack = {
                    navController.popBackStack()
                })
            }
        }
    }
}
