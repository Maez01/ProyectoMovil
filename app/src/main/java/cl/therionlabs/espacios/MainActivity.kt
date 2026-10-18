package cl.therionlabs.espacios

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import cl.therionlabs.espacios.ui.navigation.AppNavigation
import cl.therionlabs.espacios.ui.theme.TherionEspaciosTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TherionEspaciosTheme {
                AppNavigation(container = (application as TherionApp).container)
            }
        }
    }
}