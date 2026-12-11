package br.ufc.vistoria.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

object Status {
    const val RASCUNHO = "rascunho"
    const val PENDENTE = "pendente"
    const val SINCRONIZADO = "sincronizado"
}

@Entity(tableName = "vistorias")
data class Vistoria(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uuid: String,
    val assentamento: String = "",
    val numeroLote: String = "",
    val nomeLote: String = "",
    val lat: Double? = null,
    val lon: Double? = null,
    val precisao: Float? = null,
    val proprietario: String = "",
    val beneficiarioOriginal: String = "",
    val cpf: String = "",
    val rg: String = "",
    val documentos: String = "",
    val numerosDocumentos: String = "",
    val situacao: String = "",
    val usos: String = "",
    val casas: Int = 0,
    val cisternas: Int = 0,
    val pocos: Int = 0,
    val currais: Int = 0,
    val galpoes: Int = 0,
    val outrasConstrucoes: Int = 0,
    val observacoes: String = "",
    val tecnico: String = "",
    val criadoEm: Long = System.currentTimeMillis(),
    val atualizadoEm: Long = System.currentTimeMillis(),
    val status: String = Status.RASCUNHO,
    val sincronizadoEm: Long? = null,
    val erroSync: String? = null,
    // Versão 2 (questionário INCRA): respostas em JSON e resumos para listas/filtros.
    val dados: String = "{}",
    val municipio: String = "",
    val pendencias: Int = 0,
    val terminoEm: Long? = null,
)

@Entity(
    tableName = "fotos",
    foreignKeys = [ForeignKey(
        entity = Vistoria::class,
        parentColumns = ["id"],
        childColumns = ["vistoriaId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("vistoriaId")],
)
data class Foto(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val vistoriaId: Long,
    val uuid: String,
    val caminho: String,
    val legenda: String = "",
    val lat: Double? = null,
    val lon: Double? = null,
    val tiradaEm: Long = System.currentTimeMillis(),
    val enviada: Boolean = false,
    val urlDrive: String? = null,
    val categoria: String = "foto_entrada",
)

/** Histórico de alterações: quem mudou o quê, quando e o valor anterior. */
@Entity(tableName = "historico", indices = [Index("vistoriaId")])
data class Historico(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val vistoriaId: Long,
    val uuidVistoria: String,
    val campo: String,
    val anterior: String,
    val novo: String,
    val usuario: String,
    val quando: Long,
    val enviado: Boolean = false,
)

/** Base prévia de parcelas (ex.: relação de beneficiários originais), importada de CSV. */
@Entity(tableName = "parcelas_base", indices = [Index("assentamento")])
data class ParcelaBase(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val uf: String,
    val municipio: String,
    val assentamento: String,
    val codGleba: String,
    val parcela: String,
    val nomeLote: String,
    val beneficiario: String,
    val cpf: String,
    val processo: String,
    val areaHa: String,
    val titulo: String,
    val matricula: String,
)

data class VistoriaResumo(
    val id: Long,
    val assentamento: String,
    val numeroLote: String,
    val nomeLote: String,
    val proprietario: String,
    val status: String,
    val atualizadoEm: Long,
    val lat: Double?,
    val nFotos: Int,
    val municipio: String,
    val pendencias: Int,
)
