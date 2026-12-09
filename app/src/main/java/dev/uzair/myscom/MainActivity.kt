package dev.uzair.myscom

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dev.uzair.myscom.ui.MyScomApp
import dev.uzair.myscom.ui.theme.MyScomTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyScomTheme {
                MyScomApp()
            }
        }
    }
}
