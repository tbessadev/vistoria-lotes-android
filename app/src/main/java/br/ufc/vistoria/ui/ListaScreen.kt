package br.ufc.vistoria.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.runtime.rememberCoroutineScope
import br.ufc.vistoria.data.Transferencia
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.ufc.vistoria.BarraApp
import br.ufc.vistoria.data.AppDatabase
import br.ufc.vistoria.data.Prefs
import br.ufc.vistoria.data.Status
import br.ufc.vistoria.data.VistoriaResumo
import br.ufc.vistoria.sync.SyncWorker
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListaScreen(abrir: (Long) -> Unit, config: () -> Unit, sobre: () -> Unit) {
    val ctx = LocalContext.current
    val dao = remember { AppDatabase.get(ctx).dao() }
    val escopo = rememberCoroutineScope()
    val importar = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        escopo.launch {
            try {
                val r = withContext(Dispatchers.IO) { Transferencia.importar(ctx, uri, Prefs(ctx).tecnico) }
                Toast.makeText(
                    ctx,
                    "Parcela ${r.parcela} ${if (r.atualizada) "atualizada" else "importada"} com ${r.nFotos} foto(s). Continue o preenchimento.",
                    Toast.LENGTH_LONG,
                ).show()
                abrir(r.vistoriaId)
            } catch (e: Exception) {
                Toast.makeText(ctx, "Não foi possível importar: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
    val lista by dao.resumos().collectAsState(initial = emptyList())
    val pendentes by dao.contarPendentes().collectAsState(initial = 0)
    val sincronizando by remember { SyncWorker.emAndamento(ctx) }.collectAsState(initial = false)
    var busca by rememberSaveable { mutableStateOf("") }
    var filtro by rememberSaveable { mutableStateOf("todas") }
    val prefs = remember { Prefs(ctx) }

    val filtrada = lista.filter {
        (busca.isBlank() || "${it.numeroLote} ${it.nomeLote} ${it.proprietario} ${it.assentamento} ${it.municipio}"
            .contains(busca, ignoreCase = true)) &&
            when (filtro) {
                "rascunho" -> it.status == Status.RASCUNHO
                "pendente" -> it.status == Status.PENDENTE
                "enviada" -> it.status == Status.SINCRONIZADO
                "incompleta" -> it.pendencias > 0
                else -> true
            }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Diagnóstico Ocupacional")
                        Text("Projeto Pertencer · TED INCRA/UFC", style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.8f))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.BarraApp,
                    titleContentColor = Color.White,
                    actionIconContentColor = Color.White,
                ),
                actions = {
                    if (sincronizando) {
                        CircularProgressIndicator(Modifier.size(22.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(Modifier.width(12.dp))
                    } else {
                        IconButton(onClick = { SyncWorker.agendar(ctx) }) {
                            Icon(Icons.Filled.Refresh, contentDescription = "Sincronizar agora")
                        }
                    }
                    var menu by remember { mutableStateOf(false) }
                    IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, contentDescription = "Mais opções") }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(
                            text = { Text("Importar vistoria de outro vistoriador") },
                            onClick = { menu = false; importar.launch(arrayOf("application/zip", "application/octet-stream", "application/x-zip-compressed", "*/*")) },
                        )
                        DropdownMenuItem(text = { Text("Sobre o Projeto Pertencer") }, onClick = { menu = false; sobre() })
                    }
                    IconButton(onClick = config) { Icon(Icons.Filled.Settings, contentDescription = "Configurações") }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { abrir(0L) },
                icon = { Icon(Icons.Filled.Add, null) },
                text = { Text("Nova vistoria") },
            )
        },
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
            val aviso = when {
                !prefs.configurado -> "Sincronização não configurada. Toque na engrenagem para informar o endereço do Google Drive."
                pendentes > 0 -> "$pendentes vistoria(s) aguardando envio. Elas serão enviadas automaticamente quando houver internet."
                else -> null
            }
            if (aviso != null) {
                Surface(color = MaterialTheme.colorScheme.secondaryContainer, modifier = Modifier.fillMaxWidth()) {
                    Text(aviso, Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
                }
            }
            OutlinedTextField(
                value = busca, onValueChange = { busca = it },
                leadingIcon = { Icon(Icons.Filled.Search, null) },
                placeholder = { Text("Buscar lote, nome ou ocupante") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 12.dp),
            )
            // Filtros e painel de pendências
            LazyRow(
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                val opcoes = listOf(
                    "todas" to "Todas (${lista.size})",
                    "incompleta" to "Com pendências (${lista.count { it.pendencias > 0 }})",
                    "rascunho" to "Rascunhos (${lista.count { it.status == Status.RASCUNHO }})",
                    "pendente" to "A enviar (${lista.count { it.status == Status.PENDENTE }})",
                    "enviada" to "Enviadas (${lista.count { it.status == Status.SINCRONIZADO }})",
                )
                items(opcoes) { (k, rot) -> FilterChip(selected = filtro == k, onClick = { filtro = k }, label = { Text(rot) }) }
            }
            if (filtrada.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(
                        if (lista.isEmpty()) "Nenhuma vistoria ainda.\nToque em \"Nova vistoria\" para começar." else "Nada encontrado.",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(32.dp),
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(filtrada, key = { it.id }) { ItemVistoria(it) { abrir(it.id) } }
                }
            }
        }
    }
}

private val fmt = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("pt", "BR"))

@Composable
private fun ItemVistoria(r: VistoriaResumo, onClick: () -> Unit) {
    Card(Modifier.fillMaxWidth().clickable(onClick = onClick)) {
        Column(Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Parcela ${r.numeroLote}" + if (r.nomeLote.isNotBlank()) " · ${r.nomeLote}" else "",
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                StatusChip(r.status)
            }
            if (r.assentamento.isNotBlank()) Text(r.assentamento + if (r.municipio.isNotBlank()) " · ${r.municipio}" else "", style = MaterialTheme.typography.bodyMedium)
            if (r.proprietario.isNotBlank()) Text("Ocupante: ${r.proprietario}", style = MaterialTheme.typography.bodyMedium)
            if (r.pendencias > 0) Text(
                "${r.pendencias} pendência(s) a completar",
                style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.error,
            )
            Text(
                "${r.nFotos} foto(s) · ${if (r.lat != null) "com GPS" else "sem GPS"} · ${fmt.format(Date(r.atualizadoEm))}",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun StatusChip(status: String) {
    val (txt, cor) = when (status) {
        Status.SINCRONIZADO -> "Enviada" to Color(0xFF2E7D32)
        Status.PENDENTE -> "Aguardando envio" to Color(0xFFB26A00)
        else -> "Rascunho" to Color(0xFF616161)
    }
    Surface(color = cor.copy(alpha = 0.15f), shape = MaterialTheme.shapes.small) {
        Text(txt, color = cor, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
    }
}
