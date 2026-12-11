package br.ufc.vistoria.data

import org.json.JSONObject

/** Conversões entre as respostas do formulário, o JSON guardado no banco e os campos de resumo. */
object Dados {
    fun ler(json: String): MutableMap<String, String> {
        val m = LinkedHashMap<String, String>()
        try {
            val o = JSONObject(json.ifBlank { "{}" })
            o.keys().forEach { k -> m[k] = o.optString(k, "") }
        } catch (_: Exception) {
        }
        return m
    }

    fun escrever(r: Map<String, String>): String {
        val o = JSONObject()
        val ordem = Form.chaves()
        ordem.forEach { k -> r[k]?.takeIf { it.isNotEmpty() }?.let { o.put(k, it) } }
        r.forEach { (k, v) -> if (k !in ordem && v.isNotEmpty()) o.put(k, v) }
        return o.toString()
    }

    /** Atualiza as colunas de resumo da vistoria a partir das respostas. */
    fun resumir(v: Vistoria, r: Map<String, String>, nPendencias: Int): Vistoria {
        val e = Form.efetivas(r)
        return v.copy(
            dados = escrever(r),
            assentamento = r["assentamento"].orEmpty().trim(),
            municipio = r["municipio"].orEmpty().trim(),
            numeroLote = r["parcela"].orEmpty().trim(),
            nomeLote = r["nome_lote"].orEmpty().trim(),
            proprietario = e["ocu_nome"].orEmpty().ifBlank { r["ben_nome"].orEmpty() }.trim(),
            cpf = e["ocu_cpf"].orEmpty(),
            tecnico = r["pesquisador"].orEmpty().trim(),
            observacoes = r["obs_tecnicas"].orEmpty(),
            pendencias = nPendencias,
        )
    }

    /** Converte vistorias da versão 1 (campos fixos) para o novo formulário. */
    fun daVersao1(v: Vistoria): Map<String, String> {
        val m = LinkedHashMap<String, String>()
        fun put(k: String, x: String?) { if (!x.isNullOrBlank()) m[k] = x }
        put("pesquisador", v.tecnico); put("uf", "CE"); put("assentamento", v.assentamento)
        put("parcela", v.numeroLote); put("nome_lote", v.nomeLote)
        if (v.lat != null) m["gps_capturado"] = "Sim"
        when (v.beneficiarioOriginal) {
            "Sim" -> { m["ocu_mesmo"] = "Sim"; put("ben_nome", v.proprietario); put("ben_cpf", v.cpf); put("ben_rg", v.rg) }
            else -> { m["ocu_mesmo"] = "Não"; put("ocu_nome", v.proprietario); put("ocu_cpf", v.cpf); put("ocu_rg", v.rg) }
        }
        if (v.documentos.isNotBlank()) {
            val docs = Listas.split(v.documentos)
            if (docs == listOf(Listas.SEM_DOC)) m["doc_parcela"] = "Não" else m["doc_parcela"] = "Sim"
        }
        put("doc_numero", v.numerosDocumentos)
        val usos = Listas.split(v.usos)
        if (usos.isNotEmpty()) {
            val novos = usos.map {
                when (it) {
                    "Moradia" -> "Moradia"; "Comércio" -> "Comércio"; "Vegetação nativa" -> "Reserva / vegetação nativa"
                    "Sem uso aparente" -> "Área sem uso"; "Bovinos", "Caprinos / ovinos", "Aves / suínos" -> "Pecuária"
                    else -> "Agricultura"
                }
            }.distinct()
            m["usos"] = novos.joinToString(Form.SEP)
        }
        if (v.casas > 0) m["edificacoes_casas"] = v.casas.toString()
        if (v.cisternas > 0) m["edificacoes_cisternas"] = v.cisternas.toString()
        if (v.pocos > 0) m["edificacoes_pocos"] = v.pocos.toString()
        if (v.currais > 0) m["edificacoes_currais"] = v.currais.toString()
        if (v.galpoes > 0) m["edificacoes_galpoes"] = v.galpoes.toString()
        if (v.outrasConstrucoes > 0) m["edificacoes_outras"] = v.outrasConstrucoes.toString()
        put("obs_tecnicas", v.observacoes)
        put("historico_ocupacao", v.situacao.takeIf { it.isNotBlank() }?.let { "Situação registrada na versão anterior: $it" })
        return m
    }
}
