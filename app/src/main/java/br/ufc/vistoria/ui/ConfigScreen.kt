package br.ufc.vistoria.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import br.ufc.vistoria.Aparencia
import br.ufc.vistoria.BuildConfig
import br.ufc.vistoria.data.Prefs
import br.ufc.vistoria.sync.DriveClient
import br.ufc.vistoria.sync.SyncWorker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfigScreen(voltar: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    var url by remember { mutableStateOf(prefs.urlScript) }
    var token by remember { mutableStateOf(prefs.token) }
    var tecnico by remember { mutableStateOf(prefs.tecnico) }
    var soWifi by remember { mutableStateOf(prefs.soWifi) }
    var resultado by remember { mutableStateOf<String?>(null) }
    var testando by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun salvar() {
        prefs.urlScript = url
        prefs.token = token
        prefs.tecnico = tecnico
        prefs.soWifi = soWifi
    }

    Scaffold(topBar = {
        TopAppBar(
            title = { Text("Configurações") },
            navigationIcon = {
                IconButton(onClick = { salvar(); SyncWorker.agendar(ctx); voltar() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar")
                }
            },
        )
    }) { pad ->
        Column(
            Modifier.padding(pad).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Técnico", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(tecnico, { tecnico = it }, label = { Text("Seu nome (vai em cada vistoria)") }, modifier = Modifier.fillMaxWidth())

            Text("Aparência", style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("sistema" to "Automático", "claro" to "Claro", "escuro" to "Escuro").forEach { (valor, rotulo) ->
                    FilterChip(
                        selected = Aparencia.tema == valor,
                        onClick = { Aparencia.tema = valor; prefs.tema = valor },
                        label = { Text(rotulo) },
                    )
                }
            }

            Text("Sincronização com o Google Drive", style = MaterialTheme.typography.titleMedium)
            Text(
                "Cole aqui o endereço do script da planilha (termina em /exec) e a senha definida no script. " +
                    "As instruções estão no README do projeto.",
                style = MaterialTheme.typography.bodyMedium,
            )
            OutlinedTextField(
                url, { url = it }, label = { Text("Endereço do script (https://script.google.com/...)") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
            )
            OutlinedTextField(
                token, { token = it }, label = { Text("Senha de envio") },
                visualTransformation = PasswordVisualTransformation(),
                singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Enviar só pelo Wi-Fi (economiza dados móveis)", Modifier.weight(1f))
                Switch(soWifi, { soWifi = it })
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(enabled = !testando, onClick = {
                    salvar()
                    testando = true
                    resultado = "Testando…"
                    scope.launch {
                        resultado = try {
                            val nome = withContext(Dispatchers.IO) { DriveClient(prefs.urlScript, prefs.token).ping() }
                            "Conexão OK. Planilha: $nome"
                        } catch (e: Exception) {
                            "Falhou: ${e.message}"
                        }
                        testando = false
                    }
                }) { Text("Testar conexão") }
                Button(onClick = { salvar(); SyncWorker.agendar(ctx); voltar() }) { Text("Salvar") }
            }
            resultado?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }

            HorizontalDivider(Modifier.padding(top = 12.dp))
            Text("Sobre", style = MaterialTheme.typography.titleMedium)
            Text(
                "Vistoria de Lotes · versão ${BuildConfig.VERSION_NAME}\n" +
                    "Desenvolvido por Tiago Bessa Aragão\ntiago.bessaz@gmail.com",
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}
