package com.abcworld.submanager

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.abcworld.submanager.ui.navigation.AppNavigation
import com.abcworld.submanager.ui.theme.SubmanagerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SubmanagerTheme {
                AppNavigation()
            }
        }
    }
}
