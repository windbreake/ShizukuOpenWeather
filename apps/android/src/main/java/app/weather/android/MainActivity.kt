package app.weather.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import app.weather.android.ui.ShizukuWeatherApp

class MainActivity : ComponentActivity() {
    private val weatherViewModel: WeatherViewModel by viewModels()

    override fun onStart() {
        super.onStart()
        weatherViewModel.setForeground(true)
    }

    override fun onStop() {
        weatherViewModel.setForeground(false)
        super.onStop()
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ShizukuWeatherApp()
        }
    }
}
