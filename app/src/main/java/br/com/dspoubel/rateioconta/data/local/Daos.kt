package br.com.dspoubel.rateioconta.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

/**
 * DAO responsável pelas operações SQL na tabela "Mesas".
 */
@Dao
interface MesaDao {
    // Retorna todas as mesas cadastradas ordenadas da mais recente para a mais antiga
    @Query("SELECT * FROM Mesas ORDER BY dataCriacao DESC")
    fun getAllMesas(): Flow<List<MesaEntity>>

    // Busca uma mesa específica pelo seu ID
    @Query("SELECT * FROM Mesas WHERE id = :mesaId")
    suspend fun getMesaById(mesaId: Long): MesaEntity?

    // Insere uma nova mesa e retorna o ID gerado
    @Insert
    suspend fun insertMesa(mesa: MesaEntity): Long

    // Remove uma mesa do banco de dados
    @Delete
    suspend fun deleteMesa(mesa: MesaEntity)
}

/**
 * DAO responsável pelas operações SQL nas tabelas "todasAsPessoas" e "pessoaParaRatear".
 */
@Dao
interface PessoaDao {
    // Recupera o histórico global de clientes em ordem alfabética
    @Query("SELECT * FROM todasAsPessoas ORDER BY nome ASC")
    fun getTodasAsPessoas(): Flow<List<TodasAsPessoasEntity>>

    // Insere no histórico global ignorando caso o nome já exista
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertEmTodasAsPessoas(pessoa: TodasAsPessoasEntity)

    // Recupera apenas os clientes vinculados à mesa selecionada
    @Query("SELECT * FROM pessoaParaRatear WHERE mesaId = :mesaId ORDER BY nome ASC")
    fun getPessoasDaMesa(mesaId: Long): Flow<List<PessoaParaRatearEntity>>

    // Insere um cliente na mesa selecionada
    @Insert
    suspend fun insertPessoaParaRatear(pessoa: PessoaParaRatearEntity)

    // Remove um cliente da mesa selecionada
    @Delete
    suspend fun deletePessoaDaMesa(pessoa: PessoaParaRatearEntity)

    // Remove todas as pessoas vinculadas a uma mesa (usado em "Limpar mesa")
    @Query("DELETE FROM pessoaParaRatear WHERE mesaId = :mesaId")
    suspend fun deletePessoasDaMesa(mesaId: Long)

    // Atualização do status de pagamento da pessoa na mesa
    @Query("UPDATE pessoaParaRatear SET pago = :pago WHERE id = :pessoaId")
    suspend fun atualizarStatusPagamento(pessoaId: Long, pago: Boolean)
}

/**
 * DAO responsável pelas operações SQL na tabela "Produtos".
 */
@Dao
interface ProdutoDao {
    // Retorna todos os produtos cadastrados em ordem alfabética em tempo real
    @Query("SELECT * FROM Produtos ORDER BY nome ASC")
    fun getAllProdutos(): Flow<List<ProdutoEntity>>

    // Insere um novo produto; se já existir com o mesmo nome, substitui
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduto(produto: ProdutoEntity)

    // Atualiza um produto existente localizando-o pela sua chave primária (id)
    @Update
    suspend fun updateProduto(produto: ProdutoEntity)

    // Remove um produto do catálogo
    @Delete
    suspend fun deleteProduto(produto: ProdutoEntity)
}

/**
 * DAO responsável pelas operações SQL na tabela "Despesas".
 */
@Dao
interface DespesaDao {
    // Retorna todas as despesas da mesa selecionada
    @Query("SELECT * FROM Despesas WHERE mesaId = :mesaId ORDER BY id DESC")
    fun getDespesasDaMesa(mesaId: Long): Flow<List<DespesaEntity>>

    // Insere uma nova despesa na mesa
    @Insert
    suspend fun insertDespesa(despesa: DespesaEntity)

    // Atualiza uma despesa existente localizando-a pela sua chave primária (id)
    @Update
    suspend fun updateDespesa(despesa: DespesaEntity)

    // Remove uma despesa da mesa
    @Delete
    suspend fun deleteDespesa(despesa: DespesaEntity)

    // Remove todas as despesas vinculadas a uma mesa (usado em "Limpar mesa")
    @Query("DELETE FROM Despesas WHERE mesaId = :mesaId")
    suspend fun deleteDespesasDaMesa(mesaId: Long)
}