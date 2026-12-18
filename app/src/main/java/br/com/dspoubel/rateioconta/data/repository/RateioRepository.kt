package br.com.dspoubel.rateioconta.data.repository

import br.com.dspoubel.rateioconta.data.local.*
import kotlinx.coroutines.flow.Flow

/**
 * Repositório central que isola o ViewModel das chamadas diretas ao banco de dados SQLite.
 */
class RateioRepository(
    private val mesaDao: MesaDao,
    private val pessoaDao: PessoaDao,
    private val produtoDao: ProdutoDao,
    private val despesaDao: DespesaDao

) {
    // --- Mesas ---
    fun getAllMesas(): Flow<List<MesaEntity>> = mesaDao.getAllMesas()
    suspend fun getMesaById(id: Long): MesaEntity? = mesaDao.getMesaById(id)
    suspend fun criarMesa(nome: String) = mesaDao.insertMesa(MesaEntity(nome = nome.trim()))
    suspend fun deletarMesa(mesa: MesaEntity) = mesaDao.deleteMesa(mesa)
    suspend fun limparMesa(mesa: MesaEntity) {
        despesaDao.deleteDespesasDaMesa(mesa.id)
        pessoaDao.deletePessoasDaMesa(mesa.id)
    }

    // --- Pessoas ---
    fun getTodasAsPessoas(): Flow<List<TodasAsPessoasEntity>> = pessoaDao.getTodasAsPessoas()
    fun getPessoasDaMesa(mesaId: Long): Flow<List<PessoaParaRatearEntity>> =
        pessoaDao.getPessoasDaMesa(mesaId)

    suspend fun cadastrarPessoaNaMesa(mesaId: Long, nome: String) {
        val nomeLimpo = nome.trim()
        pessoaDao.insertEmTodasAsPessoas(TodasAsPessoasEntity(nome = nomeLimpo))
        pessoaDao.insertPessoaParaRatear(PessoaParaRatearEntity(mesaId = mesaId, nome = nomeLimpo))
    }

    suspend fun removerPessoaDaMesa(pessoa: PessoaParaRatearEntity) =
        pessoaDao.deletePessoaDaMesa(pessoa)

    // --- Produtos ---
    fun getAllProdutos(): Flow<List<ProdutoEntity>> = produtoDao.getAllProdutos()

    // Insere um novo produto no catálogo global
    suspend fun cadastrarProduto(nome: String, valorPadrao: Double) {
        produtoDao.insertProduto(
            ProdutoEntity(
                nome = nome.trim(),
                valorPadrao = valorPadrao
            )
        )
    }

    // Atualiza o nome e/ou preço padrão de um produto já existente no catálogo
    suspend fun atualizarProduto(produto: ProdutoEntity, novoNome: String, novoValorPadrao: Double) {
        produtoDao.updateProduto(
            produto.copy(
                nome = novoNome.trim(),
                valorPadrao = novoValorPadrao
            )
        )
    }

    // Exclui um produto do catálogo global
    suspend fun removerProduto(produto: ProdutoEntity) = produtoDao.deleteProduto(produto)

    // --- Despesas ---
    fun getDespesasDaMesa(mesaId: Long): Flow<List<DespesaEntity>> =
        despesaDao.getDespesasDaMesa(mesaId)

    suspend fun adicionarDespesa(
        mesaId: Long,
        produto: String,
        valor: Double,
        compartilhada: Boolean,
        pessoaId: Long?
    ) {
        despesaDao.insertDespesa(
            DespesaEntity(
                mesaId = mesaId,
                produto = produto.trim(),
                valor = valor,
                compartilhada = compartilhada,
                pessoaId = if (compartilhada) null else pessoaId
            )
        )
    }

    suspend fun atualizarDespesa(
        despesa: DespesaEntity,
        novoProduto: String,
        novoValor: Double,
        novaCompartilhada: Boolean,
        novaPessoaId: Long?
    ) {
        despesaDao.updateDespesa(
            despesa.copy(
                produto = novoProduto.trim(),
                valor = novoValor,
                compartilhada = novaCompartilhada,
                pessoaId = if (novaCompartilhada) null else novaPessoaId
            )
        )
    }

    suspend fun removerDespesa(despesa: DespesaEntity) = despesaDao.deleteDespesa(despesa)

    suspend fun atualizarStatusPagamento(pessoaId: Long, pago: Boolean) {
        pessoaDao.atualizarStatusPagamento(pessoaId, pago)
    }
}