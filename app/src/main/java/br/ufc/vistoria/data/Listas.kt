package br.ufc.vistoria.data

object Listas {
    /** Assentamentos citados no TED INCRA/UFC (Projeto Pertencer), oferecidos como sugestão. */
    val ASSENTAMENTOS_TED = listOf("PA Redonda (Icapuí/CE)", "PA Suipé", "PA Guriú")

    val SITUACOES = listOf(
        "Ocupado pelo beneficiário",
        "Ocupado por terceiro",
        "Repassado / vendido",
        "Abandonado / desocupado",
        "Em litígio",
        "Outra",
    )
    val USOS = listOf(
        "Moradia", "Agricultura de sequeiro", "Agricultura irrigada", "Bovinos",
        "Caprinos / ovinos", "Aves / suínos", "Apicultura", "Extrativismo",
        "Vegetação nativa", "Comércio", "Sem uso aparente",
    )
    const val SEM_DOC = "Sem documentação"
    val DOCUMENTOS = listOf(
        "CCU (Contrato de Concessão de Uso)",
        "Título de Domínio (TD)",
        "CDRU",
        "Declaração / espelho do INCRA",
        SEM_DOC,
    )
    val BENEFICIARIO = listOf("Sim", "Não", "Não sabe")

    const val SEP = "; "
    fun split(s: String): List<String> = if (s.isBlank()) emptyList() else s.split(SEP).filter { it.isNotBlank() }
    fun join(l: Collection<String>): String = l.joinToString(SEP)
}

object Cpf {
    fun digitos(s: String) = s.filter { it.isDigit() }.take(11)

    fun formatar(d: String): String {
        val s = digitos(d)
        val b = StringBuilder()
        s.forEachIndexed { i, c ->
            if (i == 3 || i == 6) b.append('.')
            if (i == 9) b.append('-')
            b.append(c)
        }
        return b.toString()
    }

    fun valido(d: String): Boolean {
        val s = digitos(d)
        if (s.length != 11 || s.all { it == s[0] }) return false
        val n = s.map { it - '0' }
        fun dv(len: Int): Int {
            var soma = 0
            for (i in 0 until len) soma += n[i] * (len + 1 - i)
            val r = (soma * 10) % 11
            return if (r == 10) 0 else r
        }
        return dv(9) == n[9] && dv(10) == n[10]
    }
}
