package br.ufc.vistoria.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.ufc.vistoria.data.Campo
import br.ufc.vistoria.data.Contadores
import br.ufc.vistoria.data.Form
import br.ufc.vistoria.data.Fotos
import br.ufc.vistoria.data.Gps
import br.ufc.vistoria.data.Info
import br.ufc.vistoria.data.Matriz
import br.ufc.vistoria.data.Multipla
import br.ufc.vistoria.data.Resp
import br.ufc.vistoria.data.Texto
import br.ufc.vistoria.data.TipoTexto
import br.ufc.vistoria.data.Unica

/** Sugestão exibida num campo de texto: o que aparece na lista e o que acontece ao escolher. */
data class Sugestao(val rotulo: String, val valor: String, val aoEscolher: (() -> Unit)? = null)

/** Desenha os campos visíveis de uma etapa. */
@Composable
fun CamposEtapa(
    campos: List<Campo>,
    r: Resp,
    set: (String, String) -> Unit,
    sugestoes: (String) -> List<Sugestao>,
    gps: @Composable () -> Unit,
    fotos: @Composable (Fotos, Boolean) -> Unit,
) {
    campos.forEach { c ->
        if (!c.se(r)) return@forEach
        val obrig = c.obrig(r)
        when (c) {
            is Texto -> CampoTexto(c, obrig, r[c.key].orEmpty(), sugestoes(c.key)) { set(c.key, it) }
            is Unica -> CampoUnica(c, obrig, r, set)
            is Multipla -> CampoMultipla(c, obrig, r, set)
            is Contadores -> CampoContadores(c, obrig, r, set)
            is Matriz -> CampoMatriz(c, r, set)
            is Info -> Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.small, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(10.dp)) {
                    Text(c.rotulo, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                    if (c.texto.isNotBlank()) Text(c.texto, style = MaterialTheme.typography.bodySmall)
                }
            }
            is Gps -> gps()
            is Fotos -> fotos(c, obrig)
        }
    }
}

@Composable
private fun Rotulo(texto: String, obrig: Boolean) {
    Text(
        texto + if (obrig) " *" else "",
        style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(top = 4.dp),
    )
}

private fun maxDigitos(t: TipoTexto) = when (t) {
    TipoTexto.CPF -> 11; TipoTexto.DATA -> 8; TipoTexto.TELEFONE -> 11; TipoTexto.SNCR -> 13; TipoTexto.ANO -> 4
    else -> Int.MAX_VALUE
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CampoTexto(c: Texto, obrig: Boolean, valor: String, sug: List<Sugestao>, onChange: (String) -> Unit) {
    val erro = if (valor.isNotBlank()) Form.validar(c.tipo, valor) else null
    val completo = when (c.tipo) {
        TipoTexto.CPF, TipoTexto.DATA, TipoTexto.SNCR -> valor.length >= maxDigitos(c.tipo)
        TipoTexto.TELEFONE -> valor.length >= 10
        else -> true
    }
    val mostrarErro = erro != null && completo
    val teclado = when (c.tipo) {
        TipoTexto.CPF, TipoTexto.DATA, TipoTexto.SNCR, TipoTexto.NUMERO, TipoTexto.ANO -> KeyboardType.Number
        TipoTexto.TELEFONE -> KeyboardType.Phone
        TipoTexto.EMAIL -> KeyboardType.Email
        TipoTexto.DECIMAL -> KeyboardType.Decimal
        TipoTexto.LIVRE -> KeyboardType.Text
    }
    val filtrar: (String) -> String = { s ->
        when {
            Form.soDigitos(c.tipo) || c.tipo == TipoTexto.NUMERO || c.tipo == TipoTexto.ANO -> s.filter { it.isDigit() }.take(maxDigitos(c.tipo))
            c.tipo == TipoTexto.DECIMAL -> s.filter { it.isDigit() || it == ',' || it == '.' }
            else -> s
        }
    }
    val campo: @Composable (Modifier) -> Unit = { mod ->
        OutlinedTextField(
            value = valor, onValueChange = { onChange(filtrar(it)) },
            label = { Text(c.rotulo + if (obrig) " *" else "") },
            placeholder = if (c.dica.isNotBlank()) ({ Text(c.dica) }) else null,
            isError = mostrarErro,
            supportingText = if (mostrarErro) ({ Text(erro!!) }) else null,
            singleLine = c.linhas == 1, minLines = c.linhas,
            visualTransformation = if (Form.soDigitos(c.tipo)) Mascara(c.tipo) else VisualTransformation.None,
            keyboardOptions = KeyboardOptions(keyboardType = teclado),
            modifier = mod.fillMaxWidth(),
        )
    }
    if (sug.isEmpty()) { campo(Modifier); return }
    var aberto by remember { mutableStateOf(false) }
    val filtradas = sug.filter { it.valor != valor && (valor.isBlank() || it.rotulo.contains(valor, ignoreCase = true)) }.take(30)
    ExposedDropdownMenuBox(expanded = aberto && filtradas.isNotEmpty(), onExpandedChange = { aberto = it }) {
        campo(Modifier.menuAnchor(MenuAnchorType.PrimaryEditable))
        ExposedDropdownMenu(expanded = aberto && filtradas.isNotEmpty(), onDismissRequest = { aberto = false }) {
            filtradas.forEach { s ->
                DropdownMenuItem(text = { Text(s.rotulo) }, onClick = {
                    onChange(s.valor); s.aoEscolher?.invoke(); aberto = false
                })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CampoUnica(c: Unica, obrig: Boolean, r: Resp, set: (String, String) -> Unit) {
    val valor = r[c.key].orEmpty()
    val opcoes = if (c.outro) c.opcoes + Form.OUTRO else c.opcoes
    if (c.lista || opcoes.size > 5) {
        var aberto by remember { mutableStateOf(false) }
        ExposedDropdownMenuBox(expanded = aberto, onExpandedChange = { aberto = it }) {
            OutlinedTextField(
                value = valor, onValueChange = {}, readOnly = true,
                label = { Text(c.rotulo + if (obrig) " *" else "") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = aberto) },
                modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable),
            )
            ExposedDropdownMenu(expanded = aberto, onDismissRequest = { aberto = false }) {
                if (!obrig && valor.isNotEmpty()) DropdownMenuItem(text = { Text("(limpar)") }, onClick = { set(c.key, ""); aberto = false })
                opcoes.forEach { op -> DropdownMenuItem(text = { Text(op) }, onClick = { set(c.key, op); aberto = false }) }
            }
        }
    } else {
        Rotulo(c.rotulo, obrig)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            opcoes.forEach { op ->
                FilterChip(selected = valor == op, onClick = { set(c.key, if (valor == op) "" else op) }, label = { Text(op) })
            }
        }
    }
    if (c.outro && valor == Form.OUTRO) {
        OutlinedTextField(
            r["${c.key}_outro"].orEmpty(), { set("${c.key}_outro", it) },
            label = { Text("Qual?") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
        )
    }
}

private val EXCLUSIVAS = setOf("Não", "Nenhuma")

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CampoMultipla(c: Multipla, obrig: Boolean, r: Resp, set: (String, String) -> Unit) {
    val sel = Form.lista(r[c.key])
    val opcoes = if (c.outro) c.opcoes + Form.OUTRO else c.opcoes
    Rotulo(c.rotulo + " (pode marcar vários)", obrig)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        opcoes.forEach { op ->
            FilterChip(selected = op in sel, onClick = {
                val novo = when {
                    op in sel -> sel - op
                    op in EXCLUSIVAS -> listOf(op)
                    else -> sel.filter { it !in EXCLUSIVAS } + op
                }
                set(c.key, novo.joinToString(Form.SEP))
            }, label = { Text(op) })
        }
    }
    if (c.outro && Form.OUTRO in sel) {
        OutlinedTextField(
            r["${c.key}_outro"].orEmpty(), { set("${c.key}_outro", it) },
            label = { Text("Qual(is)?") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun CampoContadores(c: Contadores, obrig: Boolean, r: Resp, set: (String, String) -> Unit) {
    Rotulo(c.rotulo, obrig)
    c.itens.forEach { (k, nome) ->
        val chave = "${c.key}_$k"
        val v = r[chave]?.toIntOrNull() ?: 0
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(nome, Modifier.weight(1f))
            OutlinedButton(
                onClick = { if (v > 0) set(chave, if (v - 1 == 0) "" else (v - 1).toString()) },
                modifier = Modifier.size(44.dp), contentPadding = PaddingValues(0.dp),
            ) { Text("−") }
            Text("$v", Modifier.width(44.dp), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            OutlinedButton(
                onClick = { set(chave, (v + 1).toString()) },
                modifier = Modifier.size(44.dp), contentPadding = PaddingValues(0.dp),
            ) { Text("+") }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CampoMatriz(c: Matriz, r: Resp, set: (String, String) -> Unit) {
    Rotulo(c.rotulo, false)
    c.linhas.forEach { (k, nome) ->
        val chave = "${c.key}_$k"
        val v = r[chave].orEmpty()
        Column(Modifier.fillMaxWidth().padding(top = 4.dp)) {
            Text(nome, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                c.opcoes.forEach { op ->
                    FilterChip(selected = v == op, onClick = { set(chave, if (v == op) "" else op) }, label = { Text(op) })
                }
            }
        }
    }
}

/** Máscara genérica: guarda só dígitos e exibe formatado (CPF, data, telefone, SNCR). */
class Mascara(private val tipo: TipoTexto) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val d = text.text
        val out = Form.formatar(tipo, d)
        val mapa = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                if (offset <= 0) return 0
                var dig = 0
                out.forEachIndexed { i, ch ->
                    if (ch.isDigit()) { dig++; if (dig == offset) return i + 1 }
                }
                return out.length
            }

            override fun transformedToOriginal(offset: Int): Int =
                out.take(offset.coerceIn(0, out.length)).count { it.isDigit() }.coerceAtMost(d.length)
        }
        return TransformedText(AnnotatedString(out), mapa)
    }
}
