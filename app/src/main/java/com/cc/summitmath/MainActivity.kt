package com.cc.summitmath

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.cc.summitmath.ui.SummitApp
import com.cc.summitmath.ui.theme.SummitTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SummitTheme {
                SummitApp()
            }
        }
    }
}
