package br.ufc.vistoria.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.ufc.vistoria.BuildConfig
import br.ufc.vistoria.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val Creme = Color(0xFFF9F4F0)
private val Oliva = Color(0xFF636540)
private val OlivaEscuro = Color(0xFF3E4027)

/**
 * Tela de abertura animada do Projeto Pertencer.
 * A logo é "desenhada" de cima para baixo, como raízes crescendo. Toque para pular.
 */
@Composable
fun AberturaScreen(concluir: () -> Unit) {
    val logoAlpha = remember { Animatable(0f) }
    val raizes = remember { Animatable(0f) }
    val titulo = remember { Animatable(0f) }
    val lema = remember { Animatable(0f) }
    val instituicoes = remember { Animatable(0f) }
    val creditos = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch { logoAlpha.animateTo(1f, tween(400)) }
        launch { raizes.animateTo(1f, tween(1600, easing = LinearOutSlowInEasing)) }
        launch { delay(1200); titulo.animateTo(1f, tween(600, easing = FastOutSlowInEasing)) }
        launch { delay(1700); lema.animateTo(1f, tween(700)) }
        launch { delay(2000); instituicoes.animateTo(1f, tween(600, easing = FastOutSlowInEasing)) }
        launch { delay(2400); creditos.animateTo(1f, tween(600)) }
        delay(4200)
        concluir()
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Creme)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { concluir() },
    ) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.weight(0.8f))

            // Logo do Projeto Pertencer, revelada de cima para baixo
            Image(
                painterResource(R.drawable.logo_pertencer),
                contentDescription = "Projeto Pertencer: Regularização e Titulação da Terra",
                modifier = Modifier
                    .fillMaxWidth(0.88f)
                    .aspectRatio(600f / 458f)
                    .alpha(logoAlpha.value)
                    .drawWithContent {
                        clipRect(bottom = size.height * (0.30f + 0.70f * raizes.value)) {
                            this@drawWithContent.drawContent()
                        }
                    },
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 20.dp).graphicsLayer {
                    alpha = titulo.value
                    translationY = (1f - titulo.value) * 40f
                },
            ) {
                Text("Diagnóstico Ocupacional", color = OlivaEscuro, fontSize = 26.sp, textAlign = TextAlign.Center, fontWeight = FontWeight.Bold)
                Text(
                    "Supervisão ocupacional em campo · TED INCRA/UFC",
                    color = Oliva, fontSize = 13.sp, textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }

            Text(
                "“Porque Pertencer é ter raízes fincadas na terra”",
                color = Oliva, fontSize = 14.sp, fontStyle = FontStyle.Italic, textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 16.dp).alpha(lema.value),
            )

            Spacer(Modifier.weight(1f))

            // Realização: UFC (Departamento de Geografia) e INCRA
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.graphicsLayer {
                    alpha = instituicoes.value
                    translationY = (1f - instituicoes.value) * 30f
                },
            ) {
                Text("REALIZAÇÃO", color = Oliva, fontSize = 10.sp, letterSpacing = 3.sp, fontWeight = FontWeight.SemiBold)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 8.dp)
                        .background(Color.White, RoundedCornerShape(14.dp))
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Image(
                        painterResource(R.drawable.logo_ufc), contentDescription = "Universidade Federal do Ceará",
                        modifier = Modifier.height(44.dp).aspectRatio(900f / 398f),
                    )
                    Box(Modifier.padding(horizontal = 12.dp).width(1.dp).height(40.dp).background(Color(0xFFCCCCCC)))
                    Image(
                        painterResource(R.drawable.logo_incra), contentDescription = "INCRA",
                        modifier = Modifier.height(44.dp).aspectRatio(534f / 400f),
                    )
                }
                Text(
                    "Departamento de Geografia", color = OlivaEscuro, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(1.dp),
                modifier = Modifier.padding(top = 16.dp).alpha(creditos.value),
            ) {
                Text("Desenvolvido por Tiago Bessa Aragão", color = OlivaEscuro, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text("tiago.bessaz@gmail.com", color = Oliva, fontSize = 11.sp)
                Text("Versão ${BuildConfig.VERSION_NAME}", color = Oliva.copy(alpha = 0.7f), fontSize = 11.sp)
            }
        }
    }
}
