package br.ufc.vistoria.data

import android.content.Context
import android.net.Uri
import java.text.Normalizer

/**
 * Importa uma base de parcelas em CSV (separador ; ou ,), por exemplo a relação de
 * beneficiários originais do Diagnóstico Fundiário. Colunas reconhecidas (nomes flexíveis):
 * uf, municipio, assentamento|gleba|pa, cod_gleba|codigo, parcela|lote, nome_lote,
 * beneficiario|beneficiario_original|nome, cpf, processo, area|area_ha, titulo|td, matricula.
 */
object BaseParcelas {
    private fun norm(s: String) = Normalizer.normalize(s.trim().lowercase(), Normalizer.Form.NFD)
        .replace(Regex("\\p{M}"), "").replace(Regex("[^a-z0-9]+"), "_").trim('_')

    private val ALIASES = mapOf(
        "uf" to listOf("uf", "estado"),
        "municipio" to listOf("municipio", "cidade"),
        "assentamento" to listOf("assentamento", "gleba", "pa", "projeto_de_assentamento", "nome_do_assentamento"),
        "cod_gleba" to listOf("cod_gleba", "codigo_gleba", "codigo", "cod_pa", "sipra", "codigo_sipra"),
        "parcela" to listOf("parcela", "lote", "numero_parcela", "n_parcela", "numero_lote"),
        "nome_lote" to listOf("nome_lote", "nome_parcela", "denominacao"),
        "beneficiario" to listOf("beneficiario", "beneficiario_original", "nome", "titular"),
        "cpf" to listOf("cpf", "cpf_beneficiario"),
        "processo" to listOf("processo", "n_processo", "processo_titulacao", "no_processo_original_de_titulacao"),
        "area" to listOf("area", "area_ha", "area_titulada", "area_titulada_ha"),
        "titulo" to listOf("titulo", "td", "td_n", "titulo_n", "n_titulo"),
        "matricula" to listOf("matricula", "registro", "matricula_n", "registro_de_matricula_n"),
    )

    private fun partes(linha: String, sep: Char): List<String> {
        val out = mutableListOf<String>(); val b = StringBuilder(); var aspas = false
        for (c in linha) {
            when {
                c == '"' -> aspas = !aspas
                c == sep && !aspas -> { out += b.toString().trim(); b.clear() }
                else -> b.append(c)
            }
        }
        out += b.toString().trim()
        return out
    }

    /** Retorna as parcelas lidas, ou lança exceção com mensagem amigável. */
    fun ler(context: Context, uri: Uri): List<ParcelaBase> {
        val texto = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?.let { b -> String(b, Charsets.UTF_8).let { if (it.contains('�')) String(b, Charsets.ISO_8859_1) else it } }
            ?.removePrefix("﻿")
            ?: error("Não foi possível abrir o arquivo")
        val linhas = texto.lines().filter { it.isNotBlank() }
        if (linhas.size < 2) error("O arquivo precisa ter cabeçalho e ao menos uma linha")
        val sep = if (linhas[0].count { it == ';' } >= linhas[0].count { it == ',' }) ';' else ','
        val cab = partes(linhas[0], sep).map { norm(it) }
        val idx = ALIASES.mapValues { (_, nomes) -> cab.indexOfFirst { it in nomes } }
        if (idx["assentamento"]!! < 0 || idx["parcela"]!! < 0) error("Faltam as colunas \"assentamento\" e \"parcela\"")
        return linhas.drop(1).map { partes(it, sep) }.filter { it.any { c -> c.isNotBlank() } }.map { c ->
            fun col(k: String) = idx[k]!!.let { if (it in c.indices) c[it] else "" }
            ParcelaBase(
                uf = col("uf").ifBlank { "CE" }, municipio = col("municipio"), assentamento = col("assentamento"),
                codGleba = col("cod_gleba"), parcela = col("parcela"), nomeLote = col("nome_lote"),
                beneficiario = col("beneficiario"), cpf = col("cpf").filter { it.isDigit() }, processo = col("processo"),
                areaHa = col("area"), titulo = col("titulo"), matricula = col("matricula"),
            )
        }
    }

    /** Respostas preenchidas automaticamente ao escolher uma parcela da base. */
    fun respostas(p: ParcelaBase): Map<String, String> = buildMap {
        fun put(k: String, v: String) { if (v.isNotBlank()) this[k] = v }
        put("uf", p.uf); put("municipio", p.municipio); put("assentamento", p.assentamento); put("cod_gleba", p.codGleba)
        put("parcela", p.parcela); put("nome_lote", p.nomeLote); put("ben_nome", p.beneficiario); put("ben_cpf", p.cpf)
        put("processo_titulacao", p.processo); put("area_ha", p.areaHa); put("titulo_numero", p.titulo); put("matricula_parcela", p.matricula)
        put("id_provisoria", "Não")
    }
}
