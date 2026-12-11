package br.ufc.vistoria.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import br.ufc.vistoria.data.AppDatabase
import br.ufc.vistoria.data.Cpf
import br.ufc.vistoria.data.Foto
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
import java.util.Locale
import java.util.UUID

/** Foto no formulário (ainda pode não estar salva no banco). */
private data class FotoEdit(
    val id: Long = 0,
    val uuid: String = UUID.randomUUID().toString(),
    val caminho: String,
    val legenda: String = "",
    val lat: Double? = null,
    val lon: Double? = null,
    val tiradaEm: Long = System.currentTimeMillis(),
    val enviada: Boolean = false,
    val urlDrive: String? = null,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FormScreen(id: Long, voltar: () -> Unit) {
    val ctx = LocalContext.current
    val dao = remember { AppDatabase.get(ctx).dao() }
    val prefs = remember { Prefs(ctx) }
    val scope = rememberCoroutineScope()
    val snack = remember { SnackbarHostState() }
    val assentamentosConhecidos by dao.assentamentos().collectAsState(initial = emptyList())

    var original by remember { mutableStateOf<Vistoria?>(null) }
    var carregado by remember { mutableStateOf(id == 0L) }

    var assentamento by remember { mutableStateOf("") }
    var numero by remember { mutableStateOf("") }
    var nome by remember { mutableStateOf("") }
    var lat by remember { mutableStateOf<Double?>(null) }
    var lon by remember { mutableStateOf<Double?>(null) }
    var precisao by remember { mutableStateOf<Float?>(null) }
    var proprietario by remember { mutableStateOf("") }
    var benefOriginal by remember { mutableStateOf("") }
    var cpf by remember { mutableStateOf("") }
    var rg by remember { mutableStateOf("") }
    val documentos = remember { mutableStateListOf<String>() }
    var numDocs by remember { mutableStateOf("") }
    var situacao by remember { mutableStateOf("") }
    val usos = remember { mutableStateListOf<String>() }
    var casas by remember { mutableStateOf(0) }
    var cisternas by remember { mutableStateOf(0) }
    var pocos by remember { mutableStateOf(0) }
    var currais by remember { mutableStateOf(0) }
    var galpoes by remember { mutableStateOf(0) }
    var outras by remember { mutableStateOf(0) }
    var obs by remember { mutableStateOf("") }
    var tecnico by remember { mutableStateOf(prefs.tecnico) }
    val fotos = remember { mutableStateListOf<FotoEdit>() }
    val fotosRemovidas = remember { mutableStateListOf<FotoEdit>() }

    var buscandoGps by remember { mutableStateOf(false) }
    var erroNumero by remember { mutableStateOf(false) }
    var confirmarExclusao by remember { mutableStateOf(false) }
    var confirmarSaida by remember { mutableStateOf(false) }
    var alterado by remember { mutableStateOf(false) }
    var arquivoCamera by remember { mutableStateOf<File?>(null) }

    LaunchedEffect(id) {
        if (id != 0L) {
            val v = dao.vistoria(id)
            if (v != null) {
                original = v
                assentamento = v.assentamento; numero = v.numeroLote; nome = v.nomeLote
                lat = v.lat; lon = v.lon; precisao = v.precisao
                proprietario = v.proprietario; benefOriginal = v.beneficiarioOriginal
                cpf = v.cpf; rg = v.rg
                documentos.clear(); documentos.addAll(Listas.split(v.documentos))
                numDocs = v.numerosDocumentos; situacao = v.situacao
                usos.clear(); usos.addAll(Listas.split(v.usos))
                casas = v.casas; cisternas = v.cisternas; pocos = v.pocos
                currais = v.currais; galpoes = v.galpoes; outras = v.outrasConstrucoes
                obs = v.observacoes; tecnico = v.tecnico
                fotos.clear()
                fotos.addAll(dao.fotos(id).map {
                    FotoEdit(it.id, it.uuid, it.caminho, it.legenda, it.lat, it.lon, it.tiradaEm, it.enviada, it.urlDrive)
                })
            }
            carregado = true
        }
    }

    fun marca() { alterado = true }

    fun capturarGps() {
        buscandoGps = true
        scope.launch {
            val loc = Localizacao.atual(ctx)
            buscandoGps = false
            if (loc != null) {
                lat = loc.latitude; lon = loc.longitude; precisao = loc.accuracy; marca()
            } else {
                snack.showSnackbar("Não foi possível obter o GPS. Verifique se a localização está ligada e tente em área aberta.")
            }
        }
    }

    val permissaoGps = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { r ->
        if (r.values.any { it }) capturarGps()
        else scope.launch { snack.showSnackbar("Sem permissão de localização, não é possível registrar o GPS.") }
    }

    fun pedirGps() {
        val ok = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (ok) capturarGps()
        else permissaoGps.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }

    // Captura GPS automaticamente ao abrir uma vistoria nova.
    LaunchedEffect(Unit) { if (id == 0L) pedirGps() }

    fun adicionarFoto(origem: Uri, apagarOrigem: File?, daCamera: Boolean) {
        scope.launch {
            // Coordenada da foto: a gravada na própria imagem (galeria) ou a posição atual (câmera).
            val exif = withContext(Dispatchers.IO) { Imagens.lerExif(ctx, origem) }
            val temPermissao = ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
            val loc = if (exif == null && daCamera && temPermissao) Localizacao.atual(ctx, timeoutMs = 8_000) else null
            val carimbo = when {
                exif != null -> Imagens.Carimbo(exif.first, exif.second, null, exif.third ?: System.currentTimeMillis(), "GPS da foto", numero, assentamento)
                loc != null -> Imagens.Carimbo(loc.latitude, loc.longitude, loc.accuracy, System.currentTimeMillis(), "GPS no momento da foto", numero, assentamento)
                lat != null -> Imagens.Carimbo(lat, lon, precisao, System.currentTimeMillis(), "coordenada do lote", numero, assentamento)
                else -> Imagens.Carimbo(null, null, null, System.currentTimeMillis(), "sem GPS", numero, assentamento)
            }
            val final = withContext(Dispatchers.IO) { Imagens.processar(ctx, origem, carimbo).also { apagarOrigem?.delete() } }
            if (final == null) {
                snack.showSnackbar("Não foi possível ler a foto.")
                return@launch
            }
            fotos.add(FotoEdit(caminho = final.absolutePath, lat = carimbo.lat, lon = carimbo.lon, tiradaEm = carimbo.quando))
            marca()
        }
    }

    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val f = arquivoCamera
        if (ok && f != null && f.length() > 0) adicionarFoto(Uri.fromFile(f), f, daCamera = true) else f?.delete()
        arquivoCamera = null
    }
    val galeria = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        uris.forEach { adicionarFoto(it, null, daCamera = false) }
    }

    fun abrirCamera() {
        val f = Imagens.novoArquivoTemporario(ctx)
        arquivoCamera = f
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", f)
        try {
            camera.launch(uri)
        } catch (e: Exception) {
            scope.launch { snack.showSnackbar("Nenhum app de câmera encontrado.") }
        }
    }

    fun salvar(concluir: Boolean) {
        if (numero.isBlank()) {
            erroNumero = true
            scope.launch { snack.showSnackbar("Informe o número do lote.") }
            return
        }
        if (tecnico.isNotBlank() && tecnico != prefs.tecnico) prefs.tecnico = tecnico
        scope.launch {
            val agora = System.currentTimeMillis()
            val base = original ?: Vistoria(uuid = UUID.randomUUID().toString(), criadoEm = agora)
            val novoStatus = when {
                concluir -> Status.PENDENTE
                base.status == Status.RASCUNHO -> Status.RASCUNHO
                else -> Status.PENDENTE // vistoria já enviada e editada: reenviar
            }
            val v = base.copy(
                assentamento = assentamento.trim(), numeroLote = numero.trim(), nomeLote = nome.trim(),
                lat = lat, lon = lon, precisao = precisao,
                proprietario = proprietario.trim(), beneficiarioOriginal = benefOriginal,
                cpf = Cpf.digitos(cpf), rg = rg.trim(),
                documentos = Listas.join(documentos), numerosDocumentos = numDocs.trim(),
                situacao = situacao, usos = Listas.join(usos),
                casas = casas, cisternas = cisternas, pocos = pocos, currais = currais,
                galpoes = galpoes, outrasConstrucoes = outras,
                observacoes = obs.trim(), tecnico = tecnico.trim(),
                atualizadoEm = agora, status = novoStatus, erroSync = null,
            )
            withContext(Dispatchers.IO) {
                val vid = if (base.id == 0L) dao.inserir(v) else { dao.atualizar(v); v.id }
                fotosRemovidas.forEach { f ->
                    if (f.id != 0L) dao.excluirFoto(Foto(id = f.id, vistoriaId = vid, uuid = f.uuid, caminho = f.caminho))
                    File(f.caminho).delete()
                }
                fotos.forEach { f ->
                    val foto = Foto(f.id, vid, f.uuid, f.caminho, f.legenda.trim(), f.lat, f.lon, f.tiradaEm, f.enviada, f.urlDrive)
                    if (f.id == 0L) dao.inserirFoto(foto) else dao.atualizarFoto(foto)
                }
            }
            if (novoStatus == Status.PENDENTE) SyncWorker.agendar(ctx)
            voltar()
        }
    }

    fun exportarPdf() {
        if (alterado) {
            scope.launch { snack.showSnackbar("Salve a vistoria antes de gerar o PDF.") }
            return
        }
        scope.launch {
            try {
                val arq = withContext(Dispatchers.IO) {
                    val v = dao.vistoria(id) ?: error("Vistoria não encontrada")
                    PdfVistoria.gerar(ctx, v, dao.fotos(id))
                }
                val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", arq)
                val enviar = Intent(Intent.ACTION_SEND).apply {
                    type = "application/pdf"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, arq.nameWithoutExtension.replace('_', ' '))
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val ver = Intent(Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, "application/pdf")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                ctx.startActivity(
                    Intent.createChooser(enviar, "Abrir ou compartilhar PDF")
                        .putExtra(Intent.EXTRA_INITIAL_INTENTS, arrayOf(ver))
                )
            } catch (e: Exception) {
                snack.showSnackbar("Não foi possível gerar o PDF: ${e.message}")
            }
        }
    }

    BackHandler(enabled = alterado) { confirmarSaida = true }

    Scaffold(
        snackbarHost = { SnackbarHost(snack) },
        topBar = {
            TopAppBar(
                title = { Text(if (id == 0L) "Nova vistoria" else "Lote ${original?.numeroLote ?: ""}") },
                navigationIcon = {
                    IconButton(onClick = { if (alterado) confirmarSaida = true else voltar() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Voltar")
                    }
                },
                actions = {
                    if (id != 0L) TextButton(onClick = { exportarPdf() }) { Text("PDF") }
                    if (id != 0L) IconButton(onClick = { confirmarExclusao = true }) {
                        Icon(Icons.Filled.Delete, "Excluir vistoria")
                    }
                },
            )
        },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { salvar(false) }, modifier = Modifier.weight(1f)) { Text("Salvar rascunho") }
                    Button(onClick = { salvar(true) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Filled.Check, null); Spacer(Modifier.width(4.dp)); Text("Concluir")
                    }
                }
            }
        },
    ) { pad ->
        if (!carregado) {
            CircularProgressIndicator(Modifier.padding(pad).padding(32.dp))
            return@Scaffold
        }
        Column(
            Modifier.padding(pad).fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            original?.erroSync?.let {
                Surface(color = MaterialTheme.colorScheme.errorContainer, shape = MaterialTheme.shapes.small) {
                    Text("Último envio falhou: $it", Modifier.padding(10.dp), style = MaterialTheme.typography.bodySmall)
                }
            }

            // ---------- Localização ----------
            Secao("Localização do lote")
            Card(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.LocationOn, null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        when {
                            buscandoGps -> Text("Buscando satélites… mantenha o aparelho parado.")
                            lat != null -> {
                                Text(String.format(Locale.US, "%.6f, %.6f", lat, lon), fontWeight = FontWeight.SemiBold)
                                precisao?.let {
                                    val q = if (it <= 10) "boa" else if (it <= 30) "razoável" else "fraca"
                                    Text("Precisão: ±${it.toInt()} m ($q)", style = MaterialTheme.typography.bodySmall)
                                }
                            }
                            else -> Text("Sem coordenadas")
                        }
                    }
                    if (buscandoGps) CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                    else TextButton(onClick = { pedirGps() }) { Text(if (lat == null) "Capturar" else "Atualizar") }
                }
            }

            // ---------- Identificação ----------
            Secao("Identificação")
            CampoComSugestoes("Assentamento", assentamento, (Listas.ASSENTAMENTOS_TED + assentamentosConhecidos).distinct()) { assentamento = it; marca() }
            OutlinedTextField(
                numero, { numero = it; erroNumero = false; marca() },
                label = { Text("Número do lote *") }, isError = erroNumero, singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(nome, { nome = it; marca() }, label = { Text("Nome do lote (se houver)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            // ---------- Fotos ----------
            Secao("Fotos (${fotos.size})")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { abrirCamera() }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.Add, null); Spacer(Modifier.width(4.dp)); Text("Tirar foto")
                }
                OutlinedButton(onClick = { galeria.launch("image/*") }, modifier = Modifier.weight(1f)) { Text("Da galeria") }
            }
            fotos.forEachIndexed { i, f ->
                Card(Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        AsyncImage(
                            model = File(f.caminho), contentDescription = "Foto ${i + 1}",
                            contentScale = ContentScale.Crop, modifier = Modifier.size(88.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            OutlinedTextField(
                                f.legenda, { fotos[i] = f.copy(legenda = it); marca() },
                                label = { Text("O que mostra? (ex.: casa 1)") },
                                modifier = Modifier.fillMaxWidth(),
                            )
                            if (f.enviada) Text("Enviada ao Drive", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = { fotosRemovidas.add(f); fotos.removeAt(i); marca() }) {
                            Icon(Icons.Filled.Delete, "Remover foto")
                        }
                    }
                }
            }

            // ---------- Proprietário ----------
            Secao("Proprietário / ocupante")
            OutlinedTextField(proprietario, { proprietario = it; marca() }, label = { Text("Nome completo") }, modifier = Modifier.fillMaxWidth())
            Text("É o beneficiário original?", style = MaterialTheme.typography.bodyMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Listas.BENEFICIARIO.forEach { op ->
                    FilterChip(selected = benefOriginal == op, onClick = { benefOriginal = if (benefOriginal == op) "" else op; marca() }, label = { Text(op) })
                }
            }
            val cpfInvalido = cpf.length == 11 && !Cpf.valido(cpf)
            OutlinedTextField(
                cpf, { cpf = Cpf.digitos(it); marca() },
                label = { Text("CPF") },
                isError = cpfInvalido,
                supportingText = { if (cpfInvalido) Text("CPF não confere. Verifique os números.") },
                visualTransformation = MascaraCpf,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true, modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(rg, { rg = it; marca() }, label = { Text("RG") }, singleLine = true, modifier = Modifier.fillMaxWidth())

            // ---------- Documentação ----------
            Secao("Documentação do lote")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Listas.DOCUMENTOS.forEach { d ->
                    FilterChip(
                        selected = d in documentos,
                        onClick = {
                            if (d in documentos) documentos.remove(d)
                            else if (d == Listas.SEM_DOC) { documentos.clear(); documentos.add(d) }
                            else { documentos.remove(Listas.SEM_DOC); documentos.add(d) }
                            marca()
                        },
                        label = { Text(d) },
                    )
                }
            }
            OutlinedTextField(numDocs, { numDocs = it; marca() }, label = { Text("Número(s) dos documentos") }, placeholder = { Text("Ex.: CCU nº 0123/2019") }, modifier = Modifier.fillMaxWidth())

            // ---------- Situação e uso ----------
            Secao("Situação e uso")
            Selecao("Situação da ocupação", situacao, Listas.SITUACOES) { situacao = it; marca() }
            Text("Usos encontrados no lote (pode marcar vários)", style = MaterialTheme.typography.bodyMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Listas.USOS.forEach { u ->
                    FilterChip(selected = u in usos, onClick = { if (u in usos) usos.remove(u) else usos.add(u); marca() }, label = { Text(u) })
                }
            }

            // ---------- Benfeitorias ----------
            Secao("Benfeitorias")
            Contador("Casas", casas) { casas = it; marca() }
            Contador("Cisternas", cisternas) { cisternas = it; marca() }
            Contador("Poços / cacimbas", pocos) { pocos = it; marca() }
            Contador("Currais / apriscos", currais) { currais = it; marca() }
            Contador("Galpões / depósitos", galpoes) { galpoes = it; marca() }
            Contador("Outras construções", outras) { outras = it; marca() }

            // ---------- Observações ----------
            Secao("Observações")
            OutlinedTextField(obs, { obs = it; marca() }, placeholder = { Text("Conflitos, pedidos do ocupante, pontos a verificar…") }, minLines = 3, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(tecnico, { tecnico = it; marca() }, label = { Text("Técnico responsável") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(24.dp))
        }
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
                        withContext(Dispatchers.IO) {
                            dao.fotos(id).forEach { File(it.caminho).delete() }
                            dao.excluir(id)
                        }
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
            text = { Text("As alterações feitas nesta tela serão perdidas.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmarSaida = false
                    // Fotos novas que não foram salvas são apagadas do aparelho.
                    fotos.filter { it.id == 0L }.forEach { File(it.caminho).delete() }
                    voltar()
                }) { Text("Sair") }
            },
            dismissButton = { TextButton(onClick = { confirmarSaida = false }) { Text("Continuar editando") } },
        )
    }
}

@Composable
private fun Secao(titulo: String) {
    Column {
        Spacer(Modifier.height(4.dp))
        Text(titulo, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
        HorizontalDivider(Modifier.padding(top = 4.dp))
    }
}

@Composable
private fun Contador(rotulo: String, valor: Int, onChange: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(rotulo, Modifier.weight(1f))
        OutlinedButton(onClick = { if (valor > 0) onChange(valor - 1) }, modifier = Modifier.size(44.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) { Text("−") }
        Text("$valor", Modifier.width(40.dp), style = MaterialTheme.typography.titleMedium, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        OutlinedButton(onClick = { onChange(valor + 1) }, modifier = Modifier.size(44.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)) { Text("+") }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Selecao(rotulo: String, valor: String, opcoes: List<String>, onChange: (String) -> Unit) {
    var aberto by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(expanded = aberto, onExpandedChange = { aberto = it }) {
        OutlinedTextField(
            value = valor, onValueChange = {}, readOnly = true,
            label = { Text(rotulo) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = aberto) },
            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(expanded = aberto, onDismissRequest = { aberto = false }) {
            opcoes.forEach { op ->
                DropdownMenuItem(text = { Text(op) }, onClick = { onChange(op); aberto = false })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CampoComSugestoes(rotulo: String, valor: String, sugestoes: List<String>, onChange: (String) -> Unit) {
    var aberto by remember { mutableStateOf(false) }
    val filtradas = sugestoes.filter { it != valor && (valor.isBlank() || it.contains(valor, ignoreCase = true)) }
    ExposedDropdownMenuBox(expanded = aberto && filtradas.isNotEmpty(), onExpandedChange = { aberto = it }) {
        OutlinedTextField(
            value = valor, onValueChange = { onChange(it); aberto = true },
            label = { Text(rotulo) }, singleLine = true,
            modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryEditable),
        )
        ExposedDropdownMenu(expanded = aberto && filtradas.isNotEmpty(), onDismissRequest = { aberto = false }) {
            filtradas.forEach { op ->
                DropdownMenuItem(text = { Text(op) }, onClick = { onChange(op); aberto = false })
            }
        }
    }
}

/** Mostra 00000000000 como 000.000.000-00, guardando só os dígitos. */
private object MascaraCpf : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val d = text.text
        val out = Cpf.formatar(d)
        val map = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int = when {
                offset <= 3 -> offset
                offset <= 6 -> offset + 1
                offset <= 9 -> offset + 2
                else -> offset + 3
            }.coerceAtMost(out.length)

            override fun transformedToOriginal(offset: Int): Int = when {
                offset <= 3 -> offset
                offset <= 7 -> offset - 1
                offset <= 11 -> offset - 2
                else -> offset - 3
            }.coerceIn(0, d.length)
        }
        return TransformedText(AnnotatedString(out), map)
    }
}
