package com.duoc.aquaflow

import android.os.Bundle
import android.content.Context
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import com.duoc.aquaflow.navigation.AquaFlowNavHost
import com.duoc.aquaflow.ui.theme.AquaFlowTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val preferencias = getSharedPreferences("apariencia", Context.MODE_PRIVATE)
        setContent {
            var preferenciaOscura by remember {
                mutableStateOf(preferencias.takeIf { it.contains("oscuro") }?.getBoolean("oscuro", false))
            }
            val oscuro = preferenciaOscura ?: isSystemInDarkTheme()
            SideEffect {
                WindowCompat.getInsetsController(window, window.decorView).apply {
                    isAppearanceLightStatusBars = !oscuro
                    isAppearanceLightNavigationBars = !oscuro
                }
            }
            AquaFlowTheme(oscuro = oscuro) {
                AquaFlowNavHost(
                    backendUrl = BuildConfig.API_URL,
                    authUrl = BuildConfig.AUTH_URL,
                    modoOscuro = oscuro,
                    onModoOscuro = { nuevo ->
                        preferenciaOscura = nuevo
                        preferencias.edit().putBoolean("oscuro", nuevo).apply()
                    }
                )
            }
        }
    }
}
