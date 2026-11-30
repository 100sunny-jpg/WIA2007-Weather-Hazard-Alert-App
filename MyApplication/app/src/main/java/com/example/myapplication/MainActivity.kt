package com.example.myapplication

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.myapplication.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                MainAppContainer()
            }
        }
    }
}

@Composable
fun MainAppContainer() {
    // App starts on Home. One bottom bar for the whole app (Figma design, see AppBottomBar.kt)
    var selectedTab by remember { mutableStateOf(AppTab.HOME) }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.White,
        bottomBar = {
            AppBottomBar(selected = selectedTab, onSelect = { selectedTab = it })
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (selectedTab) {
                // Home: timetable module (add, view and delete classes)
                AppTab.HOME -> TimetableFeatureContainer()
                // AI Assistant: module not built yet
                AppTab.AI_ASSISTANT -> ComingSoon("AI Assistant")
                // Map module: map + report hazard flow, with live Firestore reports
                AppTab.MAP -> AppNavigation()
                // Profile: module not built yet
                AppTab.PROFILE -> ComingSoon("Profile")
            }
        }
    }
}

// Placeholder for tabs whose module isn't built yet
@Composable
fun ComingSoon(name: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("$name is coming soon", color = Color.Gray)
    }
}

@Composable
fun TimetableFeatureContainer() {
    val classList = remember { mutableStateListOf(*getInitialClasses().toTypedArray()) }
    var showAddScreen by remember { mutableStateOf(false) }

    if (showAddScreen) {
        AddClassScreen(
            onBackToTimetable = { showAddScreen = false },
            onSaveClass = { newClass ->
                classList.add(newClass)
                showAddScreen = false
            }
        )
    } else {
        TimetableScreen(
            classes = classList,
            onBackClick = { },
            onAddNewClassClick = { showAddScreen = true },
            onDeleteClass = { classId ->
                classList.removeIf { it.id == classId }
            }
        )
    }
}