package br.ufc.vistoria.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material.icons.filled.MoreVert
import br.ufc.vistoria.data.Transferencia
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import br.ufc.vistoria.data.AppDatabase
import br.ufc.vistoria.data.BaseParcelas
import br.ufc.vistoria.data.Dados
import br.ufc.vistoria.data.Form
import br.ufc.vistoria.data.Foto
import br.ufc.vistoria.data.Fotos
import br.ufc.vistoria.data.Historico
import br.ufc.vistoria.data.Imagens
import br.ufc.vistoria.data.Listas
import br.ufc.vistoria.data.Localizacao
import br.ufc.vistoria.data.Prefs
import br.ufc.vistoria.data.Status
import br.ufc.vistoria.data.Vistoria
import br.ufc.vistoria.pdf.PdfVistoria
import br.ufc.vistoria.sync.SyncWorker
import coil.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

/** Foto no formulário (ainda pode não estar salva no banco). */
private data class FotoEdit(
    val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val caminho: String,
    val categoria: String,
    val legenda: String = "",
    val lat: Double? = null,
    val lon: Double? = null,
    val tiradaEm: Long = System.currentTimeMillis(),
    val enviada: Boolean = false,
    val urlDrive: String? = null,
)

private val fmtData = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("pt", "BR"))

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FormScreen(id: Long, voltar: () -> Unit) {
    val ctx = LocalContext.current
    val dao = remember { AppDatabase.get(ctx).dao() }
    val prefs = remember { Prefs(ctx) }
    val scope = rememberCoroutineScope()
    val snack = remember { SnackbarHostState() }
    val assentamentosDb by dao.assentamentos().collectAsState(initial = emptyList())
    val base by dao.parcelasBase().collectAsState(initial = emptyList())

    val resp = remember { mutableStateMapOf<String, String>() }
    var original by remember { mutableStateOf<Vistoria?>(null) }
    var carregado by remember { mutableStateOf(id == 0L) }
    var lat by remember { mutableStateOf<Double?>(null) }
    var lon by remember { mutableStateOf<Double?>(null) }
    var precisao by remember { mutableStateOf<Float?>(null) }
    val fotos = remember { mutableStateListOf<FotoEdit>() }
    val fotosRemovidas = remember { mutableStateListOf<FotoEdit>() }
    val inicio = remember { System.currentTimeMillis() }

    val nEtapas = Form.ETAPAS.size
    var etapa by remember { mutableStateOf(0) } // nEtapas = revisão
    var buscandoGps by remember { mutableStateOf(false) }
    var alterado by remember { mutableStateOf(false) }
    var confirmarSaida by remember { mutableStateOf(false) }
    var confirmarExclusao by remember { mutableStateOf(false) }
    var confirmarConclusao by remember { mutableStateOf(false) }
    var cameraCategoria by remember { mutableStateOf<String?>(null) }
    var galeriaCategoria by remember { mutableStateOf("foto_entrada") }
    val rolagem = rememberScrollState()

    LaunchedEffect(id) {
        if (id != 0L) {
            val v = dao.vistoria(id)
            if (v != null) {
                original = v
                resp.clear(); resp.putAll(Dados.ler(v.dados))
                lat = v.lat; lon = v.lon; precisao = v.precisao
                fotos.clear()
                fotos.addAll(dao.fotos(id).map {
                    FotoEdit(it.id, it.uuid, it.caminho, it.categoria, it.legenda, it.lat, it.lon, it.tiradaEm, it.enviada, it.urlDrive)
                })
                etapa = nEtapas // abre na revisão
            }
        } else {
            resp["pesquisador"] = prefs.tecnico
            resp["vistoriador_id"] = prefs.vistoriadorId
            resp["uf"] = "CE"
        }
        carregado = true
    }
    LaunchedEffect(etapa) { rolagem.scrollTo(0) }

    fun set(k: String, v: String) {
        if (v.isEmpty()) resp.remove(k) else resp[k] = v
        alterado = true
    }

    fun fotosPorCategoria() = fotos.groupBy({ it.categoria }, { it.legenda })
    val pend = Form.pendencias(resp, lat != null, fotosPorCategoria())

    // ---------- GPS ----------
    fun capturarGps() {
        buscandoGps = true
        scope.launch {
            val loc = Localizacao.atual(ctx)
            buscandoGps = false
            if (loc != null) {
                lat = loc.latitude; lon = loc.longitude; precisao = loc.accuracy
                set("gps_capturado", "Sim")
            } else snack.showSnackbar("Não foi possível obter o GPS. Verifique se a localização está ligada e tente em área aberta.")
        }
    }
    val permissaoGps = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r ->
        if (r.values.any { it }) capturarGps() else scope.launch { snack.showSnackbar("Sem permissão de localização.") }
    }
    fun temPermissaoGps() = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    fun pedirGps() {
        if (temPermissaoGps()) capturarGps()
        else permissaoGps.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }
    LaunchedEffect(Unit) { if (id == 0L) pedirGps() }

    // ---------- Fotos ----------
    fun adicionarFoto(origem: Uri, apagarOrigem: File?, daCamera: Boolean, categoria: String) {
        scope.launch {
            val exif = withContext(Dispatchers.IO) { Imagens.lerExif(ctx, origem) }
            val loc = if (exif == null && daCamera && temPermissaoGps()) Localizacao.atual(ctx, timeoutMs = 8_000) else null
            val lote = resp["parcela"].orEmpty(); val ass = resp["assentamento"].orEmpty()
            val carimbo = when {
                exif != null -> Imagens.Carimbo(exif.first, exif.second, null, exif.third ?: System.currentTimeMillis(), "GPS da foto", lote, ass)
                loc != null -> Imagens.Carimbo(loc.latitude, loc.longitude, loc.accuracy, System.currentTimeMillis(), "GPS no momento da foto", lote, ass)
                lat != null -> Imagens.Carimbo(lat, lon, precisao, System.currentTimeMillis(), "coordenada da parcela", lote, ass)
                else -> Imagens.Carimbo(null, null, null, System.currentTimeMillis(), "sem GPS", lote, ass)
            }
            val final = withContext(Dispatchers.IO) { Imagens.processar(ctx, origem, carimbo).also { apagarOrigem?.delete() } }
            if (final == null) { snack.showSnackbar("Não foi possível ler a foto."); return@launch }
            fotos.add(FotoEdit(caminho = final.absolutePath, categoria = categoria, lat = carimbo.lat, lon = carimbo.lon, tiradaEm = carimbo.quando))
            alterado = true
        }
    }
    val permissaoCamera = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (!ok) scope.launch { snack.showSnackbar("Sem permissão de câmera.") }
    }
    fun abrirCamera(categoria: String) {
        if (ContextCompat.checkSelfPermission(ctx, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) cameraCategoria = categoria
        else { permissaoCamera.launch(Manifest.permission.CAMERA) }
    }
    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        uris.forEach { adicionarFoto(it, null, daCamera = false, categoria = galeriaCategoria) }
    }

    // ---------- Salvar ----------
    fun salvar(concluir: Boolean) {
        scope.launch {
            val agora = System.currentTimeMillis()
            val r = resp.toMap()
            prefs.tecnico = r["pesquisador"].orEmpty().ifBlank { prefs.tecnico }
            prefs.vistoriadorId = r["vistoriador_id"].orEmpty().ifBlank { prefs.vistoriadorId }
            val base0 = original ?: Vistoria(uuid = UUID.randomUUID().toString(), criadoEm = inicio)
            val novoStatus = when {
                concluir -> Status.PENDENTE
                base0.status == Status.RASCUNHO -> Status.RASCUNHO
                else -> Status.PENDENTE
            }
            val v = Dados.resumir(base0, r, pend.size).copy(
                lat = lat, lon = lon, precisao = precisao, atualizadoEm = agora, status = novoStatus, erroSync = null,
                terminoEm = if (concluir) (base0.terminoEm ?: agora) else base0.terminoEm,
            )
            withContext(Dispatchers.IO) {
                val vid = if (base0.id == 0L) dao.inserir(v) else { dao.atualizar(v); v.id }
                fotosRemovidas.forEach { f ->
                    if (f.id != 0L) dao.excluirFoto(Foto(id = f.id, vistoriaId = vid, uuid = f.uuid, caminho = f.caminho))
                    File(f.caminho).delete()
                }
                fotos.forEach { f ->
                    val foto = Foto(f.id, vid, f.uuid, f.caminho, f.legenda.trim(), f.lat, f.lon, f.tiradaEm, f.enviada, f.urlDrive, f.categoria)
                    if (f.id == 0L) dao.inserirFoto(foto) else dao.atualizarFoto(foto)
                }
                // Histórico de alterações (sem apagar valores anteriores).
                val usuario = r["pesquisador"].orEmpty()
                val antes = original?.let { Dados.ler(it.dados) } ?: emptyMap()
                val hist = mutableListOf<Historico>()
                if (original == null) hist += Historico(vistoriaId = vid, uuidVistoria = v.uuid, campo = "(criação)", anterior = "", novo = "vistoria criada", usuario = usuario, quando = agora)
                (antes.keys + r.keys).toSortedSet().forEach { k ->
                    val a = antes[k].orEmpty(); val n = r[k].orEmpty()
                    if (original != null && a != n) hist += Historico(vistoriaId = vid, uuidVistoria = v.uuid, campo = k, anterior = a, novo = n, usuario = usuario, quando = agora)
                }
                if (original != null && (original?.lat != lat || original?.lon != lon)) {
                    hist += Historico(vistoriaId = vid, uuidVistoria = v.uuid, campo = "gps", anterior = "${original?.lat ?: ""}, ${original?.lon ?: ""}", novo = "${lat ?: ""}, ${lon ?: ""}", usuario = usuario, quando = agora)
                }
                if (fotosRemovidas.isNotEmpty() || fotos.any { it.id == 0L }) {
                    hist += Historico(vistoriaId = vid, uuidVistoria = v.uuid, campo = "fotos", anterior = "", novo = "${fotos.count { it.id == 0L }} adicionada(s), ${fotosRemovidas.size} removida(s)", usuario = usuario, quando = agora)
                }
                if (concluir && original?.status != Status.PENDENTE) hist += Historico(vistoriaId = vid, uuidVistoria = v.uuid, campo = "status", anterior = original?.status ?: "", novo = "concluída (${pend.size} pendência(s))", usuario = usuario, quando = agora)
                if (hist.isNotEmpty()) dao.inserirHistorico(hist)
            }
            if (novoStatus == Status.PENDENTE) SyncWorker.agendar(ctx)
            voltar()
        }
    }

    fun exportarPdf() {
        if (alterado || id == 0L) { scope.launch { snack.showSnackbar("Salve a vistoria antes de gerar o PDF.") }; return }
        scope.launch {
            try {
                val arq = withContext(Dispatchers.IO) {
                    val v = dao.vistoria(id) ?: error("Vistoria não encontrada")
                    PdfVistoria.gerar(ctx, v, dao.fotos(id))
                }
                val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", arq)
                val enviar = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"; putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, arq.nameWithoutExtension.replace('_', ' '))
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val ver = Intent(Intent.ACTION_VIEW).apply { setDataAndType(uri, "application/pdf"); addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }
                ctx.startActivity(Intent.createChooser(enviar, "Abrir ou compartilhar PDF").putExtra(Intent.EXTRA_INITIAL_INTENTS, arrayOf(ver)))
            } catch (e: Exception) {
                snack.showSnackbar("Não foi possível gerar o PDF: ${e.message}")
            }
        }
    }

    fun exportarRascunho() {
        if (alterado || id == 0L) { scope.launch { snack.showSnackbar("Salve a vistoria antes de exportar.") }; return }
        scope.launch {
            try {
                val arq = withContext(Dispatchers.IO) {
                    val v = dao.vistoria(id) ?: error("Vistoria não encontrada")
                    Transferencia.exportar(ctx, v, dao.fotos(id), prefs.tecnico)
                }
                val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", arq)
                val enviar = Intent(Intent.ACTION_SEND).apply {
                    type = "application/zip"; putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, "Vistoria para continuar: " + arq.nameWithoutExtension.replace('_', ' '))
                    putExtra(Intent.EXTRA_TEXT, "Abra o app Diagnóstico Ocupacional, toque em ⋮ > Importar vistoria e escolha este arquivo.")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                ctx.startActivity(Intent.createChooser(enviar, "Enviar vistoria para outro vistoriador"))
            } catch (e: Exception) {
                snack.showSnackbar("Não foi possível exportar: ${e.message}")
            }
        }
    }

    BackHandler(enabled = cameraCategoria == null) {
        when {
            etapa in 1 until nEtapas -> etapa--
            alterado -> confirmarSaida = true
            else -> voltar()
        }
    }

    // ---------- Sugestões ----------
    fun sugestoes(k: String): List<Sugestao> = when (k) {
        "municipio" -> (base.map { it.municipio } + Form.MUNICIPIOS_SUGERIDOS).filter { it.isNotBlank() }.distinct().map { Sugestao(it, it) }
        "assentamento" -> (Listas.ASSENTAMENTOS_TED + assentamentosDb).distinct().map { Sugestao(it, it) }
        "parcela" -> base.filter { resp["assentamento"].isNullOrBlank() || it.assentamento.equals(resp["assentamento"], true) }.map { p ->
            Sugestao("${p.parcela} · ${p.beneficiario.ifBlank { p.nomeLote }} (${p.assentamento})", p.parcela) {
                BaseParcelas.respostas(p).forEach { (kk, vv) -> set(kk, vv) }
                scope.launch { snack.showSnackbar("Dados da parcela ${p.parcela} preenchidos a partir da base.") }
            }
        }
        else -> emptyList()
    }

    Box(Modifier.fillMaxSize()) {
        Scaffold(
            snackbarHost = { SnackbarHost(snack) },
            topBar = {
                Column {
                    TopAppBar(
                        title = {
                            Column {
                                Text(if (id == 0L) "Nova vistoria" else "Parcela ${resp["parcela"].orEmpty()}", maxLines = 1)
                                Text(
                                    if (etapa < nEtapas) "Etapa ${etapa + 1} de $nEtapas · ${Form.ETAPAS[etapa].titulo}" else "Revisão antes do envio",
                                    style = MaterialTheme.typography.labelMedium, maxLines = 1,
                                )
                            }
                        },
                        navigationIcon = {
                            IconButton(onClick = { if (alterado) confirmarSaida = true else voltar() }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Sair")
                            }
                        },
                        actions = {
                            if (id != 0L) {
                                var menu by remember { mutableStateOf(false) }
                                IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, "Mais opções") }
                                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                    DropdownMenuItem(text = { Text("Gerar ficha PDF") }, onClick = { menu = false; exportarPdf() })
                                    DropdownMenuItem(text = { Text("Exportar para outro vistoriador") }, onClick = { menu = false; exportarRascunho() })
                                }
                            }
                            if (id != 0L) IconButton(onClick = { confirmarExclusao = true }) { Icon(Icons.Filled.Delete, "Excluir vistoria") }
                        },
                    )
                    LinearProgressIndicator(progress = { (etapa + 1f) / (nEtapas + 1f) }, modifier = Modifier.fillMaxWidth())
                    val lista = rememberLazyListState()
                    LaunchedEffect(etapa) { lista.animateScrollToItem(maxOf(0, etapa - 1)) }
                    LazyRow(
                        state = lista, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        itemsIndexed(Form.ETAPAS.map { it.curto } + "Revisão") { i, nome ->
                            val n = pend.count { it.etapa == i }
                            val marca = if (i == nEtapas) "" else if (n == 0) " ✓" else " ($n)"
                            FilterChip(selected = etapa == i, onClick = { etapa = i }, label = { Text("${i + 1}. $nome$marca") })
                        }
                    }
                }
            },
            bottomBar = {
                Surface(tonalElevation = 3.dp) {
                    Row(Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (etapa > 0) OutlinedButton(onClick = { etapa-- }, modifier = Modifier.weight(1f)) { Text("Voltar") }
                        OutlinedButton(onClick = { salvar(false) }, modifier = Modifier.weight(1f)) { Text("Rascunho") }
                        if (etapa < nEtapas) Button(onClick = { etapa++ }, modifier = Modifier.weight(1f)) { Text(if (etapa == nEtapas - 1) "Revisar" else "Próxima") }
                        else Button(onClick = { if (pend.isEmpty()) salvar(true) else confirmarConclusao = true }, modifier = Modifier.weight(1f)) { Text("Concluir") }
                    }
                }
            },
        ) { pad ->
            if (!carregado) { CircularProgressIndicator(Modifier.padding(pad).padding(32.dp)); return@Scaffold }
            Column(
                Modifier.padding(pad).fillMaxSize().imePadding().verticalScroll(rolagem).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                original?.erroSync?.let {
                    Surface(color = MaterialTheme.colorScheme.errorContainer, shape = MaterialTheme.shapes.small) {
                        Text("Último envio falhou: $it", Modifier.padding(10.dp), style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (etapa < nEtapas) {
                    val e = Form.ETAPAS[etapa]
                    Text(e.descricao, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    CamposEtapa(
                        campos = e.campos, r = resp, set = ::set, sugestoes = ::sugestoes,
                        gps = {
                            CartaoGps(lat, lon, precisao, buscandoGps, inicio = original?.criadoEm ?: inicio) { pedirGps() }
                        },
                        fotos = { c, obrig ->
                            GrupoFotos(
                                c, obrig, fotos.filter { it.categoria == c.key },
                                aoLegenda = { f, t -> val i = fotos.indexOf(f); if (i >= 0) { fotos[i] = f.copy(legenda = t); alterado = true } },
                                aoRemover = { f -> fotosRemovidas.add(f); fotos.remove(f); alterado = true },
                                aoCamera = { abrirCamera(c.key) },
                                aoGaleria = { galeriaCategoria = c.key; galeria.launch("image/*") },
                            )
                        },
                    )
                } else {
                    Revisao(resp, pend, lat, lon, precisao, fotos, original, inicio) { etapa = it }
                }
                Spacer(Modifier.height(24.dp))
            }
        }

        cameraCategoria?.let { cat ->
            CameraCaptura(
                titulo = Form.FOTO_CATEGORIAS[cat] ?: "Foto",
                aoCapturar = { arq -> adicionarFoto(Uri.fromFile(arq), arq, daCamera = true, categoria = cat) },
                aoFechar = { cameraCategoria = null },
                aoErro = { msg -> cameraCategoria = null; scope.launch { snack.showSnackbar(msg) } },
            )
            BackHandler { cameraCategoria = null }
        }
    }

    if (confirmarConclusao) {
        AlertDialog(
            onDismissRequest = { confirmarConclusao = false },
            title = { Text("Concluir com ${pend.size} pendência(s)?") },
            text = { Text("A vistoria será enviada e aparecerá no painel de pendências até ser completada. Você pode voltar e editar depois.") },
            confirmButton = { TextButton(onClick = { confirmarConclusao = false; salvar(true) }) { Text("Concluir assim mesmo") } },
            dismissButton = { TextButton(onClick = { confirmarConclusao = false }) { Text("Revisar") } },
        )
    }
    if (confirmarExclusao) {
        AlertDialog(
            onDismissRequest = { confirmarExclusao = false },
            title = { Text("Excluir esta vistoria?") },
            text = { Text("Ela será apagada deste aparelho, com as fotos. O que já foi enviado ao Drive continua lá.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmarExclusao = false
                    scope.launch {
                        withContext(Dispatchers.IO) { dao.fotos(id).forEach { File(it.caminho).delete() }; dao.excluir(id) }
                        voltar()
                    }
                }) { Text("Excluir") }
            },
            dismissButton = { TextButton(onClick = { confirmarExclusao = false }) { Text("Cancelar") } },
        )
    }
    if (confirmarSaida) {
        AlertDialog(
            onDismissRequest = { confirmarSaida = false },
            title = { Text("Sair sem salvar?") },
            text = { Text("As alterações feitas desde a última gravação serão perdidas. Use \"Rascunho\" para guardar.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmarSaida = false
                    fotos.filter { it.id == 0L }.forEach { File(it.caminho).delete() }
                    voltar()
                }) { Text("Sair") }
            },
            dismissButton = { TextButton(onClick = { confirmarSaida = false }) { Text("Continuar") } },
        )
    }
}

@Composable
private fun CartaoGps(lat: Double?, lon: Double?, precisao: Float?, buscando: Boolean, inicio: Long, aoCapturar: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.LocationOn, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                when {
                    buscando -> Text("Buscando satélites… mantenha o aparelho parado.")
                    lat != null -> {
                        Text(String.format(Locale.US, "%.6f, %.6f", lat, lon), fontWeight = FontWeight.SemiBold)
                        precisao?.let {
                            val q = if (it <= 10) "boa" else if (it <= 30) "razoável" else "fraca"
                            Text("Precisão: ±${it.toInt()} m ($q)", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    else -> Text("Sem coordenadas")
                }
                Text("Início da vistoria: ${fmtData.format(Date(inicio))}", style = MaterialTheme.typography.bodySmall)
            }
            if (buscando) CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
            else TextButton(onClick = aoCapturar) { Text(if (lat == null) "Marcar localização" else "Nova captura") }
        }
    }
}

@Composable
private fun GrupoFotos(
    c: Fotos, obrig: Boolean, lista: List<FotoEdit>,
    aoLegenda: (FotoEdit, String) -> Unit, aoRemover: (FotoEdit) -> Unit, aoCamera: () -> Unit, aoGaleria: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("${c.rotulo}${if (obrig) " *" else ""} (${lista.size})", fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
        if (c.dica.isNotBlank()) Text(c.dica, style = MaterialTheme.typography.bodySmall)
        lista.forEach { f ->
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    AsyncImage(model = File(f.caminho), contentDescription = f.legenda, contentScale = ContentScale.Crop, modifier = Modifier.size(80.dp))
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        OutlinedTextField(
                            f.legenda, { aoLegenda(f, it) }, label = { Text("Legenda *") },
                            isError = f.legenda.isBlank(), modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            fmtData.format(Date(f.tiradaEm)) + (f.lat?.let { String.format(Locale.US, " · %.5f, %.5f", it, f.lon) } ?: " · sem GPS") +
                                if (f.enviada) " · enviada" else "",
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                    IconButton(onClick = { aoRemover(f) }) { Icon(Icons.Filled.Delete, "Remover foto") }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = aoCamera, modifier = Modifier.weight(1f)) { Text("Câmera") }
            OutlinedButton(onClick = aoGaleria, modifier = Modifier.weight(1f)) { Text("Galeria") }
        }
        HorizontalDivider(Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun Revisao(
    r: Map<String, String>, pend: List<Form.Pendencia>, lat: Double?, lon: Double?, precisao: Float?,
    fotos: List<FotoEdit>, original: Vistoria?, inicio: Long, editar: (Int) -> Unit,
) {
    Surface(
        color = if (pend.isEmpty()) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,
        shape = MaterialTheme.shapes.medium, modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(
                if (pend.isEmpty()) "Tudo preenchido. Confira o resumo e toque em Concluir." else "${pend.size} pendência(s) encontradas",
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                "Início: ${fmtData.format(Date(original?.criadoEm ?: inicio))}" +
                    (original?.terminoEm?.let { " · Término: ${fmtData.format(Date(it))}" } ?: ""),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
    Form.ETAPAS.forEachIndexed { i, e ->
        val pe = pend.filter { it.etapa == i }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${i + 1}. ${e.titulo}", fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.primary)
                    TextButton(onClick = { editar(i) }) { Text("Editar") }
                }
                pe.forEach { Text("• ${it.texto}", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                e.campos.forEach { c ->
                    if (!c.se(r)) return@forEach
                    when (c) {
                        is br.ufc.vistoria.data.Gps -> Linha("Coordenadas", lat?.let { String.format(Locale.US, "%.6f, %.6f (±%d m)", it, lon, (precisao ?: 0f).toInt()) } ?: "")
                        is Fotos -> { val n = fotos.count { it.categoria == c.key }; if (n > 0) Linha(c.rotulo, "$n foto(s)") }
                        else -> Linha(c.rotulo, Form.valorTexto(c, r))
                    }
                }
            }
        }
    }
}

@Composable
private fun Linha(rotulo: String, valor: String) {
    if (valor.isBlank()) return
    Column {
        Text(rotulo, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(valor, style = MaterialTheme.typography.bodyMedium)
    }
}
