package com.example.expensetracker

import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.expensetracker.ui.ExpenseApp
import com.example.expensetracker.ui.ExpenseTheme
import kotlin.math.min
import kotlin.math.roundToInt

/** Size of the whole app compared with the phone's setting. Lower fits more on screen. */
private const val UI_SCALE = 0.85f

class MainActivity : ComponentActivity() {
    // Scales every screen and dialog, and stops a large system font from enlarging the app.
    override fun attachBaseContext(newBase: Context) {
        val config = Configuration(newBase.resources.configuration)
        config.densityDpi = (config.densityDpi * UI_SCALE).roundToInt()
        config.fontScale = min(config.fontScale, 1f)
        super.attachBaseContext(newBase.createConfigurationContext(config))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ExpenseTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    ExpenseApp()
                }
            }
        }
    }
}
