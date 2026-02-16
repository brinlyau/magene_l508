package com.magene.radar

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.magene.radar.ui.theme.MageneRadarTheme
import com.magene.radar.viewmodel.RadarViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MageneRadarTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val vm: RadarViewModel = viewModel()
                    RadarApp(vm)
                }
            }
        }
    }
}
