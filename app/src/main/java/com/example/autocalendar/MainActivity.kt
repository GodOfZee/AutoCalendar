package com.example.autocalendar

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.autocalendar.ui.AutoCalendarApp
import com.example.autocalendar.ui.theme.AutoCalendarTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AutoCalendarTheme {
                AutoCalendarApp()
            }
        }
    }
}
