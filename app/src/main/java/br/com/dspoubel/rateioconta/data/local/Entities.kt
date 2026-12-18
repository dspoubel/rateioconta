package br.com.dspoubel.rateioconta.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Representa a tabela "Mesas" no banco de dados SQLite.
 */
@Entity(tableName = "Mesas")
data class MesaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0, // ID único da mesa
    val nome: String,                                  // Nome da mesa (ex: "Mesa 01")
    val dataCriacao: Long = System.currentTimeMillis() // Data/hora de criação
)

/**
 * Representa a tabela "todasAsPessoas" (histórico global para Autocomplete de clientes).
 */
@Entity(
    tableName = "todasAsPessoas",
    indices = [Index(value = ["nome"], unique = true)] // Impede nomes duplicados no histórico
)
data class TodasAsPessoasEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val nome: String
)

/**
 * Representa a tabela "pessoaParaRatear" (clientes ativos na mesa selecionada).
 */
@Entity(
    tableName = "pessoaParaRatear",
    foreignKeys = [
        ForeignKey(
            entity = MesaEntity::class,
            parentColumns = ["id"],
            childColumns = ["mesaId"],
            onDelete = ForeignKey.CASCADE // Apaga as pessoas da mesa se a mesa for removida
        )
    ],
    indices = [Index("mesaId")]
)
data class PessoaParaRatearEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mesaId: Long, // Chave estrangeira vinculando à mesa
    val nome: String,  // Nome do cliente
    val pago: Boolean = false
)

/**
 * Representa a tabela "Produtos" (catálogo global de produtos/itens do estabelecimento).
 * Permite cadastrar produtos uma única vez e selecioná-los rapidamente ao lançar despesas.
 */
@Entity(
    tableName = "Produtos",
    indices = [Index(value = ["nome"], unique = true)] // Evita duplicidade de produto com mesmo nome
)
data class ProdutoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0, // ID único do produto
    val nome: String,                                  // Nome do produto (ex: "Jantar", "Suco")
    val valorPadrao: Double = 0.0                      // Preço padrão sugerido ao lançar na mesa
)

/**
 * Representa a tabela "Despesas" vinculadas a uma mesa específica.
 */
@Entity(
    tableName = "Despesas",
    foreignKeys = [
        ForeignKey(
            entity = MesaEntity::class,
            parentColumns = ["id"],
            childColumns = ["mesaId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = PessoaParaRatearEntity::class,
            parentColumns = ["id"],
            childColumns = ["pessoaId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("mesaId"), Index("pessoaId")]
)
data class DespesaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mesaId: Long,           // Mesa onde o consumo ocorreu
    val produto: String,        // Nome do produto consumido
    val valor: Double,          // Valor cobrado nesta despesa
    val compartilhada: Boolean, // true = rateado por todos; false = pago por um cliente
    val pessoaId: Long? = null  // ID do pagador quando compartilhada == false
)