package br.ufc.vistoria.data

/**
 * Definição declarativa do formulário, baseada no
 * "Questionário para cadastro de assentados e levantamento de parcelas" (INCRA)
 * e nos quadros do Diagnóstico Fundiário (situação financeira, cadastral e cláusulas resolutivas).
 *
 * As respostas ficam num mapa chave -> texto. Seleção múltipla usa "; " como separador.
 * Contadores e matrizes usam chaves compostas: <chave>_<item>.
 */
typealias Resp = Map<String, String>

enum class TipoTexto { LIVRE, CPF, DATA, TELEFONE, EMAIL, NUMERO, DECIMAL, ANO, SNCR }

sealed interface Campo {
    val key: String
    val rotulo: String
    val obrig: (Resp) -> Boolean
    val se: (Resp) -> Boolean
}

private val SEMPRE: (Resp) -> Boolean = { true }
private val NUNCA: (Resp) -> Boolean = { false }

data class Texto(
    override val key: String,
    override val rotulo: String,
    override val obrig: (Resp) -> Boolean = NUNCA,
    val tipo: TipoTexto = TipoTexto.LIVRE,
    val linhas: Int = 1,
    val dica: String = "",
    override val se: (Resp) -> Boolean = SEMPRE,
) : Campo

data class Unica(
    override val key: String,
    override val rotulo: String,
    val opcoes: List<String>,
    override val obrig: (Resp) -> Boolean = NUNCA,
    val outro: Boolean = false,
    val lista: Boolean = false,
    override val se: (Resp) -> Boolean = SEMPRE,
) : Campo

data class Multipla(
    override val key: String,
    override val rotulo: String,
    val opcoes: List<String>,
    override val obrig: (Resp) -> Boolean = NUNCA,
    val outro: Boolean = false,
    override val se: (Resp) -> Boolean = SEMPRE,
) : Campo

data class Contadores(
    override val key: String,
    override val rotulo: String,
    val itens: List<Pair<String, String>>,
    override val obrig: (Resp) -> Boolean = NUNCA,
    override val se: (Resp) -> Boolean = SEMPRE,
) : Campo

data class Matriz(
    override val key: String,
    override val rotulo: String,
    val linhas: List<Pair<String, String>>,
    val opcoes: List<String>,
    override val obrig: (Resp) -> Boolean = NUNCA,
    override val se: (Resp) -> Boolean = SEMPRE,
) : Campo

data class Info(
    override val key: String,
    override val rotulo: String,
    val texto: String = "",
    override val se: (Resp) -> Boolean = SEMPRE,
) : Campo {
    override val obrig: (Resp) -> Boolean get() = NUNCA
}

/** Captura de GPS. Valor salvo nas colunas lat/lon da vistoria. */
data class Gps(
    override val key: String = "gps",
    override val rotulo: String = "Localização GPS da parcela",
    override val obrig: (Resp) -> Boolean = SEMPRE,
    override val se: (Resp) -> Boolean = SEMPRE,
) : Campo

/** Grupo de fotos de uma categoria. */
data class Fotos(
    override val key: String,
    override val rotulo: String,
    override val obrig: (Resp) -> Boolean = NUNCA,
    val dica: String = "",
    override val se: (Resp) -> Boolean = SEMPRE,
) : Campo

data class Etapa(val id: String, val titulo: String, val curto: String, val descricao: String, val campos: List<Campo>)

object Form {
    const val OUTRO = "Outro"
    const val SEP = "; "

    // ---------- Opções ----------
    val SIM_NAO = listOf("Sim", "Não")
    val SIM_NAO_NS = listOf("Sim", "Não", "Não sabe")
    val SIM_NAO_NA = listOf("Sim", "Não", "Não se aplica")
    val UFS = listOf(
        "CE", "AC", "AL", "AM", "AP", "BA", "DF", "ES", "GO", "MA", "MG", "MS", "MT", "PA", "PB",
        "PE", "PI", "PR", "RJ", "RN", "RO", "RR", "RS", "SC", "SE", "SP", "TO",
    )
    val ESTADO_CIVIL = listOf("Solteiro(a)", "Casado(a)", "União estável", "Divorciado(a)", "Viúvo(a)", "Separado(a)")
    val SITUACAO_DOC = listOf("Apresentado", "Não apresentado", "Ilegível", "Vencido", "Pendente", "Não se aplica")
    val CLAUSULA = listOf("ok", "restrição", "N/A", "não verificado")
    val MUNICIPIOS_SUGERIDOS = listOf("Icapuí", "Santana do Cariri", "Aracati", "Beberibe", "Cascavel", "Trairi", "Itapipoca", "Canindé")

    // ---------- Condições ----------
    private fun eq(k: String, v: String): (Resp) -> Boolean = { (it[k] ?: "") == v }
    private fun ne(k: String, v: String): (Resp) -> Boolean = { (it[k] ?: "").isNotEmpty() && it[k] != v }
    private fun tem(k: String, v: String): (Resp) -> Boolean = { v in lista(it[k]) }
    private val ocupanteDiferente = eq("ocu_mesmo", "Não")
    private val benVivo: (Resp) -> Boolean = { (it["ben_condicao"] ?: "Vivo(a)") == "Vivo(a)" }

    fun lista(v: String?): List<String> = if (v.isNullOrBlank()) emptyList() else v.split(SEP).filter { it.isNotBlank() }

    // ---------- Blocos ----------
    private fun pessoa(p: String, obrigBase: (Resp) -> Boolean, se: (Resp) -> Boolean): List<Campo> {
        val casado: (Resp) -> Boolean = { se(it) && (it["${p}estado_civil"] == "Casado(a)" || it["${p}estado_civil"] == "União estável") }
        return listOf(
            Texto("${p}nome", "Nome completo", obrig = { se(it) }, se = se),
            Texto("${p}nome_social", "Nome social, se informado", se = se),
            Texto("${p}cpf", "CPF", obrig = { se(it) && obrigBase(it) }, tipo = TipoTexto.CPF, se = se),
            Texto("${p}rg", "RG ou outro documento de identificação (número)", se = se),
            Texto("${p}rg_orgao", "Órgão expedidor / UF", dica = "Ex.: SSP/CE", se = se),
            Texto("${p}nascimento", "Data de nascimento", obrig = { se(it) && obrigBase(it) }, tipo = TipoTexto.DATA, se = se),
            Unica("${p}estado_civil", "Estado civil", ESTADO_CIVIL, obrig = { se(it) && obrigBase(it) }, outro = true, lista = true, se = se),
            Texto("${p}conjuge_nome", "Nome do cônjuge/companheiro(a)", obrig = casado, se = casado),
            Texto("${p}conjuge_cpf", "CPF do cônjuge/companheiro(a)", tipo = TipoTexto.CPF, se = casado),
            Texto("${p}telefone", "Telefone/WhatsApp", tipo = TipoTexto.TELEFONE, se = se),
            Texto("${p}email", "E-mail", tipo = TipoTexto.EMAIL, se = se),
        )
    }

    // ---------- Etapas ----------
    val ETAPAS: List<Etapa> = listOf(
        Etapa(
            "parcela", "Gleba/assentamento e parcela", "Parcela",
            "Vincule a vistoria a um assentamento e a uma parcela identificável.",
            listOf(
                Texto("pesquisador", "Pesquisador / vistoriador responsável", obrig = SEMPRE),
                Unica("uf", "UF", UFS, obrig = SEMPRE, lista = true),
                Texto("municipio", "Município", obrig = SEMPRE),
                Texto("assentamento", "Nome do assentamento (PA) ou gleba", obrig = SEMPRE),
                Texto("cod_gleba", "Código do PA / gleba (SIPRA), se houver"),
                Texto("parcela", "Número da parcela / lote", obrig = SEMPRE),
                Unica("fracionamento", "Houve fracionamento?", SIM_NAO, obrig = SEMPRE),
                Texto(
                    "fracionamento_id", "Identificação do fracionamento (números ou letras)",
                    obrig = eq("fracionamento", "Sim"), dica = "Ex.: 127-A, 127-B ou 2", se = eq("fracionamento", "Sim"),
                ),
                Texto("nome_lote", "Nome da parcela / lote, se houver"),
                Unica("id_provisoria", "A parcela é de identificação provisória (não consta na base)?", SIM_NAO),
            ),
        ),
        Etapa(
            "local", "Localização", "GPS",
            "Registre a localização da parcela. O GPS funciona sem internet.",
            listOf(
                Gps(),
                Unica("gps_capturado", "A localização foi capturada pelo GPS?", SIM_NAO, obrig = SEMPRE),
                Texto("gps_motivo", "Motivo de não ter capturado / observação", se = eq("gps_capturado", "Não")),
            ),
        ),
        Etapa(
            "beneficiario", "Beneficiário original", "Beneficiário",
            "Dados do beneficiário original (titular do instrumento de titulação).",
            listOf(Unica("ben_condicao", "Condição do beneficiário original", listOf("Vivo(a)", "Falecido(a)", "Desistente", "Não localizado"), obrig = SEMPRE)) +
                pessoa("ben_", benVivo, SEMPRE),
        ),
        Etapa(
            "ocupante", "Ocupante atual", "Ocupante",
            "Não presuma que o ocupante é o beneficiário original. Cadastre separadamente.",
            listOf(
                Unica("ocu_mesmo", "O ocupante atual é o próprio beneficiário original?", SIM_NAO, obrig = SEMPRE),
                Info("ocu_repetir", "Dados repetidos do beneficiário original", "Os dados pessoais serão os mesmos da etapa anterior.", se = eq("ocu_mesmo", "Sim")),
                Unica(
                    "ocu_vinculo", "Vínculo com o beneficiário original",
                    listOf("Herdeiro(a) / sucessor(a)", "Cônjuge, companheiro(a) ou viúvo(a)", "Meeiro(a)", "Comprador(a) / terceiro", "Cessionário(a)"),
                    obrig = ocupanteDiferente, outro = true, se = ocupanteDiferente,
                ),
            ) + pessoa("ocu_", SEMPRE, ocupanteDiferente) + listOf(
                Unica("reside", "O ocupante reside na parcela?", listOf("Sim", "Não", "Parte do tempo"), obrig = SEMPRE),
                Texto("reside_onde", "Se não reside, onde mora atualmente? (endereço/município)", obrig = ne("reside", "Sim"), se = ne("reside", "Sim")),
                Unica("compareceu", "A pessoa compareceu pessoalmente à vistoria?", SIM_NAO, obrig = SEMPRE),
                Texto("informante_nome", "Quem prestou as informações? (nome)", obrig = eq("compareceu", "Não"), se = eq("compareceu", "Não")),
                Texto("informante_cpf", "CPF de quem prestou as informações", tipo = TipoTexto.CPF, se = eq("compareceu", "Não")),
                Texto("informante_vinculo", "Vínculo com o ocupante", se = eq("compareceu", "Não")),
                Unica("procurador", "A pessoa está sendo representada por procurador(a)?", SIM_NAO, obrig = SEMPRE),
                Texto("procurador_nome", "Nome do(a) procurador(a)", obrig = eq("procurador", "Sim"), se = eq("procurador", "Sim")),
                Texto("procurador_cpf", "CPF do(a) procurador(a)", tipo = TipoTexto.CPF, se = eq("procurador", "Sim")),
                Texto("procurador_doc", "Documento que comprova os poderes", dica = "Ex.: procuração pública, livro/folha", se = eq("procurador", "Sim")),
                Fotos("foto_procuracao", "Foto da procuração", se = eq("procurador", "Sim")),
            ),
        ),
        Etapa(
            "historico", "Parcela e histórico da ocupação", "Histórico",
            "Dados do título e de como o ocupante atual chegou à parcela.",
            listOf(
                Texto("area_ha", "Área titulada / medida (ha)", tipo = TipoTexto.DECIMAL),
                Texto("processo_titulacao", "Nº do processo original de titulação"),
                Unica(
                    "instrumento", "Instrumento de titulação",
                    listOf("Título de Domínio (TD)", "TD sob condição resolutiva", "CCU", "CDRU", "Não titulada", "Não sabe"),
                    lista = true,
                ),
                Texto("titulo_numero", "Nº do título (TD/CCU/CDRU)"),
                Texto("matricula_parcela", "Nº da matrícula / registro da parcela"),
                Texto("ocupa_desde", "Desde quando o ocupante atual está na parcela? (ano)", obrig = SEMPRE, tipo = TipoTexto.ANO),
                Info("bloco_transf", "Sucessão / transferência", "O ocupante é diferente do beneficiário original: descreva como ocorreu a transferência.", se = ocupanteDiferente),
                Unica(
                    "transf_tipo", "Como a parcela passou ao ocupante atual?",
                    listOf("Herança / sucessão", "Compra e venda", "Cessão de direitos", "Doação", "Permuta", "Ocupação sem documento"),
                    obrig = ocupanteDiferente, outro = true, se = ocupanteDiferente,
                ),
                Texto("transf_data", "Data ou ano da transferência", se = ocupanteDiferente),
                Unica("transf_doc", "Há documento da transferência?", SIM_NAO, obrig = ocupanteDiferente, se = ocupanteDiferente),
                Texto("transf_doc_desc", "Qual documento? (tipo, número, data)", se = { ocupanteDiferente(it) && it["transf_doc"] == "Sim" }),
                Texto("historico_ocupacao", "Histórico da ocupação (relato)", linhas = 3),
            ),
        ),
        Etapa(
            "documentos", "Documentação apresentada", "Documentos",
            "Registre a existência, a situação e a imagem dos documentos.",
            listOf(
                Unica("doc_parcela", "Foi apresentado documento referente à parcela?", SIM_NAO, obrig = SEMPRE),
                Multipla(
                    "doc_tipo", "Tipo de documento da parcela",
                    listOf("TD", "CCU", "Contrato", "Escritura", "Matrícula/registro", "Formal de partilha", "Contrato de compra e venda", "Cessão de direitos"),
                    obrig = eq("doc_parcela", "Sim"), outro = true, se = eq("doc_parcela", "Sim"),
                ),
                Unica("doc_situacao", "Situação do documento", SITUACAO_DOC, lista = true, se = eq("doc_parcela", "Sim")),
                Texto("doc_numero", "Número do documento", se = eq("doc_parcela", "Sim")),
                Texto("doc_livro", "Livro", se = eq("doc_parcela", "Sim")),
                Texto("doc_folha", "Folha", se = eq("doc_parcela", "Sim")),
                Texto("doc_matricula", "Matrícula", se = eq("doc_parcela", "Sim")),
                Texto("doc_cartorio", "Cartório", se = eq("doc_parcela", "Sim")),
                Texto("doc_data", "Data do documento", tipo = TipoTexto.DATA, se = eq("doc_parcela", "Sim")),
                Unica("comp_endereco", "Foi apresentado comprovante de endereço?", SIM_NAO),
                Unica("car", "Foi apresentado comprovante de inscrição no CAR?", SIM_NAO_NS, obrig = SEMPRE),
                Texto("car_numero", "Número do recibo/registro do CAR", obrig = eq("car", "Sim"), se = eq("car", "Sim")),
                Unica("ccir", "Foi apresentado CCIR ou código do imóvel no SNCR?", SIM_NAO, obrig = SEMPRE),
                Texto("ccir_codigo", "Código do imóvel no SNCR/CCIR", obrig = eq("ccir", "Sim"), tipo = TipoTexto.SNCR, se = eq("ccir", "Sim")),
                Unica("comp_pagamento", "Foram apresentados comprovantes de pagamento das prestações do título?", SIM_NAO_NA, obrig = SEMPRE),
                Texto("comp_pagamento_desc", "Quais comprovantes e a quais períodos se referem?", obrig = eq("comp_pagamento", "Sim"), linhas = 2, se = eq("comp_pagamento", "Sim")),
                Unica(
                    "sucessao_doc", "Há procuração, inventário, formal de partilha ou documento de sucessão?", SIM_NAO_NA,
                    obrig = { ocupanteDiferente(it) || it["ben_condicao"] == "Falecido(a)" },
                ),
                Unica("outros_docs", "Há outros documentos relevantes?", SIM_NAO),
                Texto("outros_docs_desc", "Descrição dos outros documentos", se = eq("outros_docs", "Sim")),
                Fotos("foto_documentos", "Fotos dos documentos (frente e verso)", dica = "Fotografe cada documento apresentado, frente e verso."),
            ),
        ),
        Etapa(
            "uso", "Uso e exploração atual", "Uso",
            "Formas de uso, produção, criação, mão de obra e edificações.",
            listOf(
                Multipla(
                    "usos", "Formas de uso identificadas na parcela",
                    listOf("Moradia", "Agricultura", "Pecuária", "Comércio", "Agroindústria", "Reserva / vegetação nativa", "Área sem uso"),
                    obrig = SEMPRE, outro = true,
                ),
                Unica("prod_agricola", "A parcela é utilizada para produção agrícola?", SIM_NAO, obrig = SEMPRE),
                Texto("culturas", "Quais culturas são cultivadas?", obrig = eq("prod_agricola", "Sim"), dica = "Ex.: milho, feijão, fava, mandioca", se = eq("prod_agricola", "Sim")),
                Unica("criacao", "Há criação de animais?", SIM_NAO, obrig = SEMPRE),
                Contadores(
                    "animais", "Quais animais e quantidade aproximada",
                    listOf("bovinos" to "Bovinos", "ovinos" to "Ovinos", "caprinos" to "Caprinos", "aves" to "Aves", "suinos" to "Suínos", "equinos" to "Equinos", "outros" to "Outros"),
                    obrig = eq("criacao", "Sim"), se = eq("criacao", "Sim"),
                ),
                Texto("animais_outros_desc", "Quais outros animais?", se = { it["criacao"] == "Sim" && (it["animais_outros"]?.toIntOrNull() ?: 0) > 0 }),
                Unica("destinacao", "A produção é destinada a quê?", listOf("Consumo familiar", "Venda", "Ambos"), obrig = SEMPRE, outro = true),
                Unica("atividade_familia", "A atividade é realizada pelo próprio ocupante e sua família?", listOf("Sim", "Não", "Parcialmente"), obrig = SEMPRE),
                Multipla("trabalhadores", "Há contratação de trabalhadores?", listOf("Não", "Temporários", "Permanentes", "Diaristas", "Parceria"), obrig = SEMPRE, outro = true),
                Texto("pessoas_familia", "Quantas pessoas da família trabalham regularmente na parcela?", tipo = TipoTexto.NUMERO),
                Unica("moradia", "Há moradia na parcela?", SIM_NAO, obrig = SEMPRE),
                Contadores(
                    "edificacoes", "Edificações existentes e quantidade",
                    listOf("casas" to "Casas", "galpoes" to "Galpões", "currais" to "Currais / apriscos", "depositos" to "Depósitos", "estabulos" to "Estábulos", "cisternas" to "Cisternas", "pocos" to "Poços / cacimbas", "outras" to "Outras"),
                ),
                Texto("edificacoes_outras_desc", "Quais outras edificações?", se = { (it["edificacoes_outras"]?.toIntOrNull() ?: 0) > 0 }),
                Unica("vegetacao_nativa", "Existe área de vegetação nativa na parcela?", SIM_NAO_NS, obrig = SEMPRE),
                Multipla("hidrico", "Há curso d'água, nascente, açude, barragem ou outra estrutura hídrica?", listOf("Curso d'água", "Nascente", "Açude", "Barragem", "Cisterna", "Poço / cacimba", "Nenhuma"), outro = true),
                Texto("hidrico_desc", "Descrição das estruturas hídricas"),
                Texto("condicoes_uso", "Condições atuais de uso e exploração da parcela", linhas = 3),
            ),
        ),
        Etapa(
            "cadastral", "Situação cadastral, financeira e cláusulas do título", "Cláusulas",
            "Preencha por consulta documental/sistêmica ou pela equipe técnica. Esta etapa fica marcada para conferência até ser confirmada.",
            listOf(
                Unica("sncr_ativo", "A parcela possui cadastro ativo no SNCR?", SIM_NAO_NS),
                Unica("sncr_atualizado", "O cadastro do SNCR está atualizado?", SIM_NAO_NS),
                Texto("sncr_codigo", "Código do imóvel rural no SNCR", tipo = TipoTexto.SNCR),
                Unica("ocu_no_cadastro", "O ocupante atual consta no cadastro?", listOf("Sim", "Não", "Parcialmente", "Não consultado")),
                Unica("titulo_registrado", "O título está registrado em cartório?", listOf("Sim", "Não", "Não sei"), obrig = SEMPRE),
                Texto("reg_cartorio", "Cartório (serventia)", se = eq("titulo_registrado", "Sim")),
                Texto("reg_matricula", "Matrícula", se = eq("titulo_registrado", "Sim")),
                Texto("reg_registro", "Registro (R-/Av.)", se = eq("titulo_registrado", "Sim")),
                Texto("reg_data", "Data do registro", tipo = TipoTexto.DATA, se = eq("titulo_registrado", "Sim")),
                Unica("debitos", "Situação financeira (prestações/débitos do título)", listOf("Quitado / adimplente", "Inadimplente", "Sem informação", "Não se aplica")),
                Unica("quitacao_comprovada", "Foram apresentados comprovantes de quitação?", listOf("Sim", "Não", "Parcialmente", "Não se aplica")),
                Unica("gravame", "Há hipoteca, penhora, gravame ou outra restrição?", listOf("Sim", "Não", "Não consultado")),
                Texto("gravame_desc", "Descrição da restrição", se = eq("gravame", "Sim")),
                Unica("alienada", "A parcela foi alienada, vendida ou transferida?", SIM_NAO_NS, obrig = SEMPRE),
                Unica("anuencia", "Houve anuência/autorização do INCRA para a transferência?", listOf("Sim", "Não", "Não se aplica", "Não verificado"), obrig = eq("alienada", "Sim"), se = eq("alienada", "Sim")),
                Texto("anuencia_doc", "Documento que comprova a anuência (número/data)", se = { it["alienada"] == "Sim" && it["anuencia"] == "Sim" }),
                Unica("destinacao_observada", "A destinação agrária prevista no instrumento está sendo observada?", listOf("Sim", "Não", "Parcialmente", "Não verificado")),
                Unica("liquidacao", "Há elementos para liquidação ou liberação das cláusulas resolutivas?", listOf("Sim", "Não", "Pendente de análise")),
                Matriz(
                    "clausula", "Quadro de cláusulas resolutivas (arts. 18 a 35 da IN INCRA nº 124/2022)",
                    listOf(
                        "registro" to "Registro cartorial", "pagamento" to "Pagamento das prestações", "destinacao" to "Destinação agrária",
                        "hipoteca" to "Hipoteca", "liquidacao" to "Liquidação", "resolucao" to "Resolução", "anuencia" to "Anuência de alienação",
                    ),
                    CLAUSULA,
                ),
                Multipla(
                    "pendencias", "Pendências identificadas",
                    listOf("Documentação", "Pagamento", "Georreferenciamento", "CAR", "Transferência", "Cadastro", "Registro", "Nenhuma"),
                    obrig = SEMPRE, outro = true,
                ),
                Multipla(
                    "encaminhamento", "Encaminhamento técnico sugerido",
                    listOf("Atualizar cadastro", "Solicitar documento", "Notificar", "Encaminhar para análise jurídica/técnica", "Realizar nova vistoria"),
                    outro = true,
                ),
                Texto("encaminhamento_desc", "Detalhe do encaminhamento", dica = "Ex.: notificação p/ apresentar comprovantes de quitação, o GEO e o CAR da parcela", linhas = 2),
                Unica("cadastral_conferida", "Esta etapa já foi conferida pela equipe técnica?", listOf("Sim", "Não, conferir depois"), obrig = SEMPRE),
            ),
        ),
        Etapa(
            "fotos", "Registro fotográfico e evidências", "Fotos",
            "Cada foto recebe data, hora e coordenadas automaticamente. A legenda é obrigatória.",
            listOf(
                Fotos("foto_entrada", "Entrada / acesso à parcela", obrig = SEMPRE),
                Fotos("foto_residencia", "Residência principal", obrig = eq("moradia", "Sim")),
                Fotos("foto_cultivo", "Áreas de cultivo", obrig = eq("prod_agricola", "Sim")),
                Fotos("foto_criacao", "Criações / instalações pecuárias", obrig = eq("criacao", "Sim")),
                Fotos("foto_edificacoes", "Galpões e demais edificações"),
                Fotos("foto_ambiental", "Vegetação nativa, reserva ou recursos hídricos"),
                Fotos("foto_irregularidades", "Situações relevantes ou possíveis irregularidades"),
            ),
        ),
        Etapa(
            "final", "Declarações e conferência final", "Final",
            "Observações, conclusão da vistoria e identificação do vistoriador.",
            listOf(
                Unica("confirma", "O entrevistado confirma que as informações correspondem ao que declarou?", SIM_NAO, obrig = SEMPRE),
                Texto("obs_entrevistado", "Observações adicionais do entrevistado", linhas = 3),
                Texto("obs_tecnicas", "Observações técnicas do vistoriador", linhas = 3),
                Unica("concluida", "A vistoria foi concluída?", listOf("Sim", "Não", "Parcialmente"), obrig = SEMPRE),
                Multipla(
                    "motivo_nao_concluida", "Motivo de não ter sido concluída",
                    listOf("Ausência do ocupante", "Acesso impedido", "Falta de documentos", "Problema técnico"),
                    obrig = ne("concluida", "Sim"), outro = true, se = ne("concluida", "Sim"),
                ),
                Multipla(
                    "retorno_etapas", "Etapas que precisam de retorno ou complementação",
                    listOf("Parcela", "Localização", "Beneficiário", "Ocupante", "Histórico", "Documentos", "Uso", "Cláusulas", "Fotos"),
                    se = ne("concluida", "Sim"),
                ),
                Texto("retorno_desc", "Descrição do que falta", linhas = 2, se = ne("concluida", "Sim")),
                Texto("vistoriador_id", "Identificação funcional do vistoriador (matrícula)", obrig = SEMPRE),
            ),
        ),
    )

    val TODOS: List<Campo> = ETAPAS.flatMap { it.campos }
    val FOTO_CATEGORIAS: Map<String, String> = TODOS.filterIsInstance<Fotos>().associate { it.key to it.rotulo }

    /** Chaves "folha" que existem no mapa de respostas, na ordem do formulário. */
    fun chaves(): List<String> = TODOS.flatMap { c ->
        when (c) {
            is Contadores -> c.itens.map { "${c.key}_${it.first}" }
            is Matriz -> c.linhas.map { "${c.key}_${it.first}" }
            is Unica -> if (c.outro) listOf(c.key, "${c.key}_outro") else listOf(c.key)
            is Multipla -> if (c.outro) listOf(c.key, "${c.key}_outro") else listOf(c.key)
            is Info, is Gps, is Fotos -> emptyList()
            is Texto -> listOf(c.key)
        }
    }

    /** Respostas efetivas: copia os dados do beneficiário para o ocupante quando são a mesma pessoa. */
    fun efetivas(r: Resp): Resp {
        if (r["ocu_mesmo"] != "Sim") return r
        val m = r.toMutableMap()
        r.filterKeys { it.startsWith("ben_") && it != "ben_condicao" }.forEach { (k, v) -> m["ocu_" + k.removePrefix("ben_")] = v }
        return m
    }

    fun nomeOcupante(r: Resp): String = efetivas(r)["ocu_nome"].orEmpty()

    /** Pendência = campo obrigatório visível sem resposta, ou dado inválido. */
    data class Pendencia(val etapa: Int, val texto: String)

    fun pendencias(r: Resp, temGps: Boolean, fotosPorCategoria: Map<String, List<String>>): List<Pendencia> {
        val out = mutableListOf<Pendencia>()
        ETAPAS.forEachIndexed { i, e ->
            e.campos.forEach { c ->
                if (!c.se(r)) return@forEach
                val obrig = c.obrig(r)
                when (c) {
                    is Gps -> if (obrig && !temGps) out += Pendencia(i, "Localização GPS não capturada")
                    is Fotos -> {
                        val legendas = fotosPorCategoria[c.key].orEmpty()
                        if (obrig && legendas.isEmpty()) out += Pendencia(i, "Foto: ${c.rotulo}")
                        if (legendas.any { it.isBlank() }) out += Pendencia(i, "Foto sem legenda em \"${c.rotulo}\"")
                    }
                    is Contadores -> if (obrig && c.itens.none { (r["${c.key}_${it.first}"]?.toIntOrNull() ?: 0) > 0 }) out += Pendencia(i, c.rotulo)
                    is Matriz, is Info -> {}
                    is Texto -> {
                        val v = r[c.key].orEmpty()
                        if (obrig && v.isBlank()) out += Pendencia(i, c.rotulo)
                        else if (v.isNotBlank()) validar(c.tipo, v)?.let { out += Pendencia(i, "${c.rotulo}: $it") }
                    }
                    is Unica -> {
                        if (obrig && r[c.key].isNullOrBlank()) out += Pendencia(i, c.rotulo)
                        if (c.outro && r[c.key] == OUTRO && r["${c.key}_outro"].isNullOrBlank()) out += Pendencia(i, "${c.rotulo}: especificar \"outro\"")
                    }
                    is Multipla -> {
                        if (obrig && r[c.key].isNullOrBlank()) out += Pendencia(i, c.rotulo)
                        if (c.outro && OUTRO in lista(r[c.key]) && r["${c.key}_outro"].isNullOrBlank()) out += Pendencia(i, "${c.rotulo}: especificar \"outro\"")
                    }
                }
            }
        }
        if (r["cadastral_conferida"] == "Não, conferir depois") out += Pendencia(ETAPAS.indexOfFirst { it.id == "cadastral" }, "Situação cadastral aguardando conferência da equipe técnica")
        return out
    }

    fun validar(tipo: TipoTexto, v: String): String? = when (tipo) {
        TipoTexto.CPF -> if (!Cpf.valido(v)) "CPF inválido" else null
        TipoTexto.DATA -> if (!dataValida(v)) "data inválida (use dd/mm/aaaa)" else null
        TipoTexto.TELEFONE -> if (v.filter { it.isDigit() }.length !in 10..11) "telefone incompleto" else null
        TipoTexto.EMAIL -> if (!Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(v.trim())) "e-mail inválido" else null
        TipoTexto.ANO -> v.toIntOrNull()?.let { if (it < 1900 || it > 2100) "ano inválido" else null } ?: "ano inválido"
        TipoTexto.SNCR -> if (v.filter { it.isDigit() }.length != 13) "código deve ter 13 dígitos" else null
        TipoTexto.DECIMAL -> if (v.replace(',', '.').toDoubleOrNull() == null) "número inválido" else null
        TipoTexto.NUMERO -> if (v.toIntOrNull() == null) "número inválido" else null
        TipoTexto.LIVRE -> null
    }

    fun dataValida(v: String): Boolean {
        val d = v.filter { it.isDigit() }
        if (d.length != 8) return false
        val dia = d.substring(0, 2).toInt(); val mes = d.substring(2, 4).toInt(); val ano = d.substring(4).toInt()
        if (mes !in 1..12 || ano !in 1900..2100) return false
        val dias = intArrayOf(31, if (ano % 4 == 0 && (ano % 100 != 0 || ano % 400 == 0)) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
        return dia in 1..dias[mes - 1]
    }

    /** Formata dígitos conforme o tipo, para exibição e exportação. */
    fun formatar(tipo: TipoTexto, v: String): String {
        val d = v.filter { it.isDigit() }
        fun mascara(m: String): String {
            val b = StringBuilder(); var i = 0
            for (c in m) { if (i >= d.length) break; if (c == '#') { b.append(d[i]); i++ } else b.append(c) }
            return b.toString()
        }
        return when (tipo) {
            TipoTexto.CPF -> Cpf.formatar(d)
            TipoTexto.DATA -> mascara("##/##/####")
            TipoTexto.TELEFONE -> if (d.length <= 10) mascara("(##) ####-####") else mascara("(##) #####-####")
            TipoTexto.SNCR -> mascara("###.###.###.###-#")
            else -> v
        }
    }

    /** Texto legível de um campo para revisão, PDF e planilha. */
    fun valorTexto(c: Campo, r: Resp): String = when (c) {
        is Texto -> r[c.key].orEmpty().let { if (it.isBlank()) "" else formatar(c.tipo, it) }
        is Unica -> r[c.key].orEmpty().let { if (it == OUTRO) "Outro: ${r["${c.key}_outro"].orEmpty()}" else it }
        is Multipla -> lista(r[c.key]).joinToString(", ") { if (it == OUTRO) "Outro: ${r["${c.key}_outro"].orEmpty()}" else it }
        is Contadores -> c.itens.mapNotNull { (k, n) -> r["${c.key}_$k"]?.toIntOrNull()?.takeIf { it > 0 }?.let { "$n: $it" } }.joinToString(" · ")
        is Matriz -> c.linhas.mapNotNull { (k, n) -> r["${c.key}_$k"]?.takeIf { it.isNotBlank() }?.let { "$n: $it" } }.joinToString(" · ")
        is Info, is Gps, is Fotos -> ""
    }

    /** Tipos de texto guardam só dígitos. */
    fun soDigitos(tipo: TipoTexto) = tipo in setOf(TipoTexto.CPF, TipoTexto.DATA, TipoTexto.TELEFONE, TipoTexto.SNCR)
}
