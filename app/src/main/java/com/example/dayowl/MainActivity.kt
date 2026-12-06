package com.example.dayowl

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.navigation.compose.rememberNavController
import com.example.dayowl.ui.MainScaffold
import com.example.dayowl.ui.theme.DayOwlTheme

/**
 * Permission and screen-capture prompts live in HostScreen now, next to the UI that has to explain
 * a refusal; the activity only hosts the Compose tree.
 */
class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        // The app is dark regardless of the system setting, so the bar icons must always be light.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        setContent {
            DayOwlTheme {
                MainScaffold(navController = rememberNavController())
            }
        }
    }
}
