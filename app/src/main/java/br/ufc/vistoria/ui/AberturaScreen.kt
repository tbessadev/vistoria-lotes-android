package br.ufc.vistoria.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.ufc.vistoria.BuildConfig
import br.ufc.vistoria.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Tela de abertura animada. Toque para pular. */
@Composable
fun AberturaScreen(concluir: () -> Unit) {
    val ufc = remember { Animatable(0f) }
    val pinoY = remember { Animatable(-260f) }
    val pinoAlpha = remember { Animatable(0f) }
    val titulo = remember { Animatable(0f) }
    val rodape = remember { Animatable(0f) }
    val faixa = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch { ufc.animateTo(1f, tween(600, easing = FastOutSlowInEasing)) }
        launch {
            delay(350)
            launch { pinoAlpha.animateTo(1f, tween(250)) }
            pinoY.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
        }
        launch { delay(900); faixa.animateTo(1f, tween(700, easing = FastOutSlowInEasing)) }
        launch { delay(1100); titulo.animateTo(1f, tween(600, easing = FastOutSlowInEasing)) }
        launch { delay(1600); rodape.animateTo(1f, tween(600)) }
        delay(3400)
        concluir()
    }

    // Ondas de "sinal GPS" saindo do marcador, em loop.
    val loop = rememberInfiniteTransition(label = "ondas")
    val onda by loop.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1600, easing = LinearEasing), RepeatMode.Restart),
        label = "onda",
    )

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF1E3F1E), Color(0xFF2E5A2E), Color(0xFF3F6F35))))
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { concluir() },
    ) {
        Column(
            Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Logos institucionais: UFC (Departamento de Geografia) e INCRA
            Surface(
                shape = RoundedCornerShape(20.dp), color = Color.White,
                modifier = Modifier.padding(top = 16.dp).alpha(ufc.value).scale(0.85f + 0.15f * ufc.value),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Image(
                            painterResource(R.drawable.logo_ufc), contentDescription = "Universidade Federal do Ceará",
                            modifier = Modifier.height(56.dp).aspectRatio(900f / 398f),
                        )
                        Box(
                            Modifier.padding(horizontal = 14.dp).width(1.dp).height(52.dp)
                                .background(Color(0xFFBDBDBD)),
                        )
                        Image(
                            painterResource(R.drawable.logo_incra), contentDescription = "INCRA",
                            modifier = Modifier.height(56.dp).aspectRatio(534f / 400f),
                        )
                    }
                    Text(
                        "Departamento de Geografia", color = Color(0xFF1E3F1E),
                        fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 10.dp),
                    )
                }
            }

            Spacer(Modifier.weight(1f))

            // Logo do app com ondas
            Box(contentAlignment = Alignment.Center, modifier = Modifier.size(220.dp)) {
                Canvas(Modifier.fillMaxSize().alpha(pinoAlpha.value)) {
                    val c = Offset(size.width / 2, size.height / 2)
                    for (k in 0..2) {
                        val p = (onda + k / 3f) % 1f
                        drawCircle(
                            color = Color(0xFFE9C46A).copy(alpha = (1f - p) * 0.6f),
                            radius = size.minDimension / 2 * (0.35f + 0.65f * p),
                            center = c, style = Stroke(width = 3.dp.toPx()),
                        )
                    }
                }
                Image(
                    painterResource(R.drawable.logo_app), contentDescription = null,
                    modifier = Modifier.size(120.dp).graphicsLayer {
                        translationY = pinoY.value
                        alpha = pinoAlpha.value
                    },
                )
            }

            // Faixa dourada que "desenha" o lote
            Box(
                Modifier.padding(top = 8.dp).height(4.dp).fillMaxWidth(0.55f * faixa.value)
                    .background(Color(0xFFE9C46A), RoundedCornerShape(2.dp)),
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 16.dp).graphicsLayer {
                    alpha = titulo.value
                    translationY = (1f - titulo.value) * 40f
                },
            ) {
                Text("Vistoria de Lotes", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Bold)
                Text(
                    "Assentamentos rurais · coleta em campo, mesmo sem internet",
                    color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp, textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }

            Spacer(Modifier.weight(1f))

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.alpha(rodape.value),
            ) {
                Text("Desenvolvido por Tiago Bessa Aragão", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text("tiago.bessaz@gmail.com", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
                Text("Versão ${BuildConfig.VERSION_NAME}", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
            }
        }
    }
}
