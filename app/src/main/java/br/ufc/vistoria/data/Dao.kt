package br.ufc.vistoria.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface VistoriaDao {
    @Query(
        """SELECT v.id, v.assentamento, v.numeroLote, v.nomeLote, v.proprietario, v.status,
           v.atualizadoEm, v.lat, (SELECT COUNT(*) FROM fotos f WHERE f.vistoriaId = v.id) AS nFotos
           FROM vistorias v ORDER BY v.atualizadoEm DESC"""
    )
    fun resumos(): Flow<List<VistoriaResumo>>

    @Query("SELECT DISTINCT assentamento FROM vistorias WHERE assentamento <> '' ORDER BY assentamento")
    fun assentamentos(): Flow<List<String>>

    @Query("SELECT * FROM vistorias WHERE id = :id")
    suspend fun vistoria(id: Long): Vistoria?

    @Query("SELECT * FROM vistorias WHERE status = :status")
    suspend fun porStatus(status: String): List<Vistoria>

    @Insert
    suspend fun inserir(v: Vistoria): Long

    @Update
    suspend fun atualizar(v: Vistoria)

    @Query("DELETE FROM vistorias WHERE id = :id")
    suspend fun excluir(id: Long)

    @Query("UPDATE vistorias SET status = :status, sincronizadoEm = :quando, erroSync = NULL WHERE id = :id AND atualizadoEm = :versao")
    suspend fun marcarSincronizada(id: Long, versao: Long, status: String, quando: Long): Int

    @Query("UPDATE vistorias SET erroSync = :erro WHERE id = :id")
    suspend fun registrarErro(id: Long, erro: String?)

    // Fotos
    @Query("SELECT * FROM fotos WHERE vistoriaId = :vistoriaId ORDER BY tiradaEm")
    suspend fun fotos(vistoriaId: Long): List<Foto>

    @Insert
    suspend fun inserirFoto(f: Foto): Long

    @Update
    suspend fun atualizarFoto(f: Foto)

    @Delete
    suspend fun excluirFoto(f: Foto)

    @Query("UPDATE fotos SET enviada = 1, urlDrive = :url WHERE id = :id")
    suspend fun marcarFotoEnviada(id: Long, url: String?)

    @Query("SELECT COUNT(*) FROM vistorias WHERE status = 'pendente'")
    fun contarPendentes(): Flow<Int>
}
