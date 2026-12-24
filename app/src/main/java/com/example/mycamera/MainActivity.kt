package com.example.mycamera

import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.mycamera.ui.theme.MyCameraTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val navController = rememberNavController()
            MyCameraTheme {
                NavHost(
                    navController = navController,
                    startDestination = MainActivityRoutes.Photo
                ) {
                    composable<MainActivityRoutes.Photo> {  }
                    composable<MainActivityRoutes.Video> {  }
                    composable<MainActivityRoutes.Gallery> {  }
                }
            }
        }
    }
}