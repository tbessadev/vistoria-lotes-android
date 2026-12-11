package br.ufc.vistoria

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import br.ufc.vistoria.data.Prefs
import br.ufc.vistoria.ui.AberturaScreen
import br.ufc.vistoria.ui.ConfigScreen
import br.ufc.vistoria.ui.FormScreen
import br.ufc.vistoria.ui.ListaScreen

private val CoresClaras = lightColorScheme(
    primary = Color(0xFF2E5A2E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC8E6C0),
    onPrimaryContainer = Color(0xFF0F2A0F),
    secondary = Color(0xFF8A6D1F),
    secondaryContainer = Color(0xFFF3E2B0),
    onSecondaryContainer = Color(0xFF2B2100),
    background = Color(0xFFF8F6EF),
    surface = Color(0xFFF8F6EF),
    error = Color(0xFFB3261E),
)

private val CoresEscuras = darkColorScheme(
    primary = Color(0xFF9CD08F),
    onPrimary = Color(0xFF0F2A0F),
    primaryContainer = Color(0xFF2E5A2E),
    onPrimaryContainer = Color(0xFFC8E6C0),
    secondary = Color(0xFFE9C46A),
    secondaryContainer = Color(0xFF4A3B0F),
    onSecondaryContainer = Color(0xFFF3E2B0),
    background = Color(0xFF121411),
    surface = Color(0xFF121411),
    error = Color(0xFFF2B8B5),
)

/** Tema escolhido pelo usuário, observado pela interface. */
object Aparencia {
    var tema by mutableStateOf("sistema")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Aparencia.tema = Prefs(this).tema
        val mostrarAbertura = savedInstanceState == null
        setContent {
            val escuro = when (Aparencia.tema) {
                "claro" -> false
                "escuro" -> true
                else -> isSystemInDarkTheme()
            }
            MaterialTheme(colorScheme = if (escuro) CoresEscuras else CoresClaras) { App(mostrarAbertura) }
        }
    }
}

/** Cor da barra superior: verde nos dois temas. */
val Color.Companion.BarraApp get() = Color(0xFF2E5A2E)

@Composable
fun App(mostrarAbertura: Boolean) {
    val nav = rememberNavController()
    NavHost(navController = nav, startDestination = if (mostrarAbertura) "abertura" else "lista") {
        composable("abertura") {
            AberturaScreen(concluir = {
                if (nav.currentDestination?.route == "abertura") {
                    nav.navigate("lista") { popUpTo("abertura") { inclusive = true } }
                }
            })
        }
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
