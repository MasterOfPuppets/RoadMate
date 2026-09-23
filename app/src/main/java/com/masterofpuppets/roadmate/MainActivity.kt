package com.masterofpuppets.roadmate

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.masterofpuppets.roadmate.ui.RoadMateApp
import com.masterofpuppets.roadmate.ui.theme.RoadMateTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            RoadMateTheme(darkTheme = true) {
                RoadMateApp()
            }
        }
    }
}
