package com.signready.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.signready.app.ui.navigation.SignReadyAppRoot
import com.signready.app.ui.theme.SignReadyTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SignReadyTheme {
                SignReadyAppRoot()
            }
        }
    }
}
