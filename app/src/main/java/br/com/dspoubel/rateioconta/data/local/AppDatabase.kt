package br.com.dspoubel.rateioconta.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * Configuração central do banco de dados SQLite via Room.
 * Inclui as 5 entidades do sistema (Mesas, todasAsPessoas, pessoaParaRatear, Produtos e Despesas).
 */
@Database(
    entities = [
        MesaEntity::class,
        TodasAsPessoasEntity::class,
        PessoaParaRatearEntity::class,
        ProdutoEntity::class,
        DespesaEntity::class
    ],
    version = 4,          // Incrementado para 3 após a criação da tabela Produtos
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun mesaDao(): MesaDao
    abstract fun pessoaDao(): PessoaDao
    abstract fun produtoDao(): ProdutoDao
    abstract fun despesaDao(): DespesaDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "rateio_conta_db"
                )
                    // Recria o banco automaticamente se a versão mudar durante o desenvolvimento
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}