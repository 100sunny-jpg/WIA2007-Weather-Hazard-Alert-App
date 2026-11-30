package com.example.myapplication

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.myapplication.ui.theme.MyApplicationTheme

object Routes {
    const val MAP = "map"
    const val REPORT = "report"
}

@Composable
fun AppNavigation() {
    val navController = rememberNavController()
    // One shared ViewModel, so the map and the report form use the same list.
    val viewModel: HazardViewModel = viewModel()
    val hazards by viewModel.hazards.collectAsState()
    val votedIds by viewModel.votedIds.collectAsState()

    NavHost(navController = navController, startDestination = Routes.MAP) {
        composable(Routes.MAP) {
            MapScreen(
                hazards = hazards,
                onReportClick = { navController.navigate(Routes.REPORT) },
                votedIds = votedIds,
                onVote = { id, stillHappening -> viewModel.vote(id, stillHappening) },
                loadPhoto = { id -> viewModel.loadPhoto(id) }
            )
        }
        composable(Routes.REPORT) {
            ReportHazardScreen(
                onBack = { navController.popBackStack() },
                onSubmit = { category, description, location, photo ->
                    viewModel.submit(category, description, location, photo)
                    navController.popBackStack()
                }
            )
        }
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun AppNavigationPreview() {
    MyApplicationTheme(darkTheme = false) { AppNavigation() }
}
