package br.ufc.vistoria.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.ufc.vistoria.BuildConfig
import br.ufc.vistoria.R

/** Contexto do Projeto Pertencer (TED INCRA/UFC). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SobreScreen(voltar: () -> Unit) {
    Scaffold(topBar = {
        TopAppBar(
            title = { Text("Sobre o projeto") },
            navigationIcon = { IconButton(onClick = voltar) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar") } },
        )
    }) { pad ->
        Column(
            Modifier.padding(pad).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth().background(Color(0xFFF9F4F0), RoundedCornerShape(16.dp)).padding(20.dp),
            ) {
                Image(
                    painterResource(R.drawable.logo_pertencer), "Projeto Pertencer",
                    modifier = Modifier.fillMaxWidth(0.8f).aspectRatio(600f / 458f),
                )
                Text(
                    "“Porque Pertencer é ter raízes fincadas na terra”",
                    color = Color(0xFF636540), fontStyle = FontStyle.Italic, textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 12.dp),
                )
            }

            Bloco("Apresentação",
                "O Projeto Pertencer – Regularização e Titulação da Terra nasce de um Termo de Execução " +
                    "Descentralizada (TED) entre o INCRA e a Universidade Federal do Ceará. O objetivo é regularizar " +
                    "e titular áreas da Reforma Agrária no Ceará, buscando justiça social e segurança jurídica para " +
                    "as famílias que vivem em projetos de assentamento.")

            Bloco("Três eixos de trabalho",
                "• Regularização cadastral e documental\n• Titulação\n• Regularização fundiária")

            Bloco("Unindo forças",
                "• O INCRA viabiliza as políticas públicas e os recursos.\n" +
                    "• A UFC entra com o conhecimento acadêmico, a produção científica e o trabalho técnico.\n" +
                    "• As famílias participam de todo o processo, com seu conhecimento sobre a terra, sua história e sua realidade.")

            Bloco("O papel deste app",
                "Apoiar a supervisão ocupacional com verificação em campo: localizar cada parcela por GPS, " +
                    "registrar fotos, ocupantes, documentação, usos e benfeitorias, e reunir esses dados para a " +
                    "atualização cadastral e a instrução dos dossiês de titulação (Título de Domínio ou CDRU).")

            Bloco("Metas do TED",
                "• Meta 1: titulação em projetos de assentamento, com previsão de cerca de 2.400 títulos.\n" +
                    "• Meta 2: diagnóstico de assentamentos urbanizados (Suipé, Redonda e Guriú) e preparação para doação aos municípios.\n" +
                    "• Meta 3: levantamento de mais de 30 áreas federais e indicação da solução fundiária.\n\n" +
                    "A primeira fase de campo se concentra no PA Redonda, em Icapuí (CE): 3.951 hectares e capacidade para até 350 famílias.")

            Bloco("Missão",
                "Buscar justiça social e segurança jurídica para as famílias que vivem em terras da União ou do INCRA, " +
                    "por meio da regularização e titulação fundiária, e fortalecer o sentimento de pertencimento à terra onde vivem e produzem.")

            Bloco("Valores", "Justiça · Dignidade · Segurança · Trabalho · Pertencimento · Humanização · Sustentabilidade")

            Bloco("Vigência", "Dezembro de 2025 a dezembro de 2028.")

            Bloco("Redes sociais", "Instagram: @projeto.pertencer\nTikTok e Facebook: Projeto Pertencer")

            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Realização", style = MaterialTheme.typography.titleSmall)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 8.dp).background(Color.White, RoundedCornerShape(12.dp)).padding(12.dp),
                    ) {
                        Image(painterResource(R.drawable.logo_ufc), "UFC", Modifier.height(40.dp).aspectRatio(900f / 398f))
                        Column(Modifier.width(16.dp)) {}
                        Image(painterResource(R.drawable.logo_incra), "INCRA", Modifier.height(40.dp).aspectRatio(534f / 400f))
                    }
                    Text("UFC · Departamento de Geografia", Modifier.padding(top = 8.dp), fontWeight = FontWeight.SemiBold)
                    Text(
                        "App desenvolvido por Tiago Bessa Aragão\ntiago.bessaz@gmail.com\nVersão ${BuildConfig.VERSION_NAME}",
                        textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun Bloco(titulo: String, texto: String) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(titulo, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
            Text(texto, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 6.dp))
        }
    }
}
