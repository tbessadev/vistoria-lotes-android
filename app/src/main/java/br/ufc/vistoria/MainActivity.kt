package br.ufc.vistoria

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import br.ufc.vistoria.ui.ConfigScreen
import br.ufc.vistoria.ui.FormScreen
import br.ufc.vistoria.ui.ListaScreen

private val Cores = lightColorScheme(
    primary = Color(0xFF2E5A2E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC8E6C0),
    onPrimaryContainer = Color(0xFF0F2A0F),
    secondary = Color(0xFF8A6D1F),
    secondaryContainer = Color(0xFFF3E2B0),
    background = Color(0xFFF8F6EF),
    surface = Color(0xFFF8F6EF),
    error = Color(0xFFB3261E),
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = Cores) { App() }
        }
    }
}

@Composable
fun App() {
    val nav = rememberNavController()
    NavHost(navController = nav, startDestination = "lista") {
        composable("lista") {
            ListaScreen(
                abrir = { id -> nav.navigate("form/$id") },
                config = { nav.navigate("config") },
            )
        }
        composable("form/{id}", arguments = listOf(navArgument("id") { type = NavType.LongType })) { e ->
            FormScreen(id = e.arguments?.getLong("id") ?: 0L, voltar = { nav.popBackStack() })
        }
        composable("config") {
            ConfigScreen(voltar = { nav.popBackStack() })
        }
    }
}
