package br.com.cafeteria

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import br.com.cafeteria.ui.CafeteriaApp
import br.com.cafeteria.ui.theme.CafeteriaTheme

/**
 * A Activity só hospeda a interface. Regra de negócio fica nos ViewModels e
 * acesso a dados nos repositórios.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // A barra superior do app é sempre marrom escuro: ícones da status bar claros.
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        setContent {
            CafeteriaTheme {
                CafeteriaApp()
            }
        }
    }
}
