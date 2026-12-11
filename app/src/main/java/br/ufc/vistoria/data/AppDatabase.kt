package br.ufc.vistoria.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [Vistoria::class, Foto::class, Historico::class, ParcelaBase::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun dao(): VistoriaDao

    companion object {
        @Volatile private var instance: AppDatabase? = null

        /** v1 -> v2: questionário INCRA (respostas em JSON), categorias de foto, histórico e base de parcelas. */
        private val MIGRACAO_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE vistorias ADD COLUMN dados TEXT NOT NULL DEFAULT '{}'")
                db.execSQL("ALTER TABLE vistorias ADD COLUMN municipio TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE vistorias ADD COLUMN pendencias INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE vistorias ADD COLUMN terminoEm INTEGER")
                db.execSQL("ALTER TABLE fotos ADD COLUMN categoria TEXT NOT NULL DEFAULT 'foto_entrada'")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `historico` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`vistoriaId` INTEGER NOT NULL, `uuidVistoria` TEXT NOT NULL, `campo` TEXT NOT NULL, `anterior` TEXT NOT NULL, " +
                        "`novo` TEXT NOT NULL, `usuario` TEXT NOT NULL, `quando` INTEGER NOT NULL, `enviado` INTEGER NOT NULL)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_historico_vistoriaId` ON `historico` (`vistoriaId`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `parcelas_base` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`uf` TEXT NOT NULL, `municipio` TEXT NOT NULL, `assentamento` TEXT NOT NULL, `codGleba` TEXT NOT NULL, " +
                        "`parcela` TEXT NOT NULL, `nomeLote` TEXT NOT NULL, `beneficiario` TEXT NOT NULL, `cpf` TEXT NOT NULL, " +
                        "`processo` TEXT NOT NULL, `areaHa` TEXT NOT NULL, `titulo` TEXT NOT NULL, `matricula` TEXT NOT NULL)"
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_parcelas_base_assentamento` ON `parcelas_base` (`assentamento`)")
            }
        }

        fun get(context: Context): AppDatabase = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, "vistorias.db")
                .addMigrations(MIGRACAO_1_2)
                .build().also { instance = it }
        }
    }
}
