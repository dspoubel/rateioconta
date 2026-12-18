package br.com.dspoubel.rateioconta.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import br.com.dspoubel.rateioconta.data.local.*
import br.com.dspoubel.rateioconta.data.repository.RateioRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

/**
 * Modelo de dados que representa o valor consolidado a pagar de cada cliente na mesa.
 */
data class ResultadoRateioItem(
    val pessoa: PessoaParaRatearEntity,
    val valorTotalPagar: Double
)

/**
 * ViewModel responsável por manter o estado reativo da interface e executar as regras de negócio.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class RateioViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: RateioRepository

    init {
        val db = AppDatabase.getDatabase(application)
        repository = RateioRepository(
            db.mesaDao(),
            db.pessoaDao(),
            db.produtoDao(),
            db.despesaDao()
        )
    }

    // Fluxos globais
    val mesas: StateFlow<List<MesaEntity>> = repository.getAllMesas()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val todasAsPessoasHistorico: StateFlow<List<TodasAsPessoasEntity>> =
        repository.getTodasAsPessoas()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val produtosCadastrados: StateFlow<List<ProdutoEntity>> =
        repository.getAllProdutos()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Mesa atualmente aberta
    private val _mesaSelecionadaId = MutableStateFlow<Long?>(null)
    val mesaSelecionadaId: StateFlow<Long?> = _mesaSelecionadaId.asStateFlow()

    val pessoasDaMesaAtual: StateFlow<List<PessoaParaRatearEntity>> = _mesaSelecionadaId
        .filterNotNull()
        .flatMapLatest { id -> repository.getPessoasDaMesa(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val despesasDaMesaAtual: StateFlow<List<DespesaEntity>> = _mesaSelecionadaId
        .filterNotNull()
        .flatMapLatest { id -> repository.getDespesasDaMesa(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Cálculo automático do rateio da conta
    val resultadoRateio: StateFlow<List<ResultadoRateioItem>> = combine(
        pessoasDaMesaAtual,
        despesasDaMesaAtual
    ) { pessoas, despesas ->
        if (pessoas.isEmpty()) return@combine emptyList()

        val totalCompartilhado = despesas.filter { it.compartilhada }.sumOf { it.valor }
        val cotaCompartilhadaPorPessoa = totalCompartilhado / pessoas.size

        pessoas.map { pessoa ->
            val despesasIndividuais = despesas
                .filter { !it.compartilhada && it.pessoaId == pessoa.id }
                .sumOf { it.valor }

            ResultadoRateioItem(
                pessoa = pessoa,
                valorTotalPagar = cotaCompartilhadaPorPessoa + despesasIndividuais
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Ações de Mesa ---
    fun selecionarMesa(mesaId: Long) {
        _mesaSelecionadaId.value = mesaId
    }

    fun criarMesa(nome: String) {
        if (nome.isBlank()) return
        viewModelScope.launch { repository.criarMesa(nome) }
    }

    fun deletarMesa(mesa: MesaEntity) {
        viewModelScope.launch { repository.deletarMesa(mesa) }
    }

    fun limparMesa(mesa: MesaEntity) {
        viewModelScope.launch { repository.limparMesa(mesa) }
    }

    // --- Ações de Pessoa ---
    fun cadastrarPessoa(nome: String) {
        val mesaId = _mesaSelecionadaId.value ?: return
        if (nome.isBlank()) return
        viewModelScope.launch { repository.cadastrarPessoaNaMesa(mesaId, nome) }
    }

    fun removerPessoa(pessoa: PessoaParaRatearEntity) {
        viewModelScope.launch { repository.removerPessoaDaMesa(pessoa) }
    }

    // --- Ações de Produto ---
    fun cadastrarProduto(nome: String, valorPadrao: Double) {
        if (nome.isBlank()) return
        viewModelScope.launch { repository.cadastrarProduto(nome, valorPadrao) }
    }

    // Atualiza os dados de um produto existente no banco de dados
    fun atualizarProduto(produto: ProdutoEntity, novoNome: String, novoValorPadrao: Double) {
        if (novoNome.isBlank()) return
        viewModelScope.launch { repository.atualizarProduto(produto, novoNome, novoValorPadrao) }
    }

    fun removerProduto(produto: ProdutoEntity) {
        viewModelScope.launch { repository.removerProduto(produto) }
    }

    // --- Ações de Despesa ---
    fun adicionarDespesa(produto: String, valor: Double, compartilhada: Boolean, pessoaId: Long?) {
        val mesaId = _mesaSelecionadaId.value ?: return
        if (produto.isBlank() || valor <= 0.0) return
        if (!compartilhada && pessoaId == null) return

        viewModelScope.launch {
            repository.adicionarDespesa(mesaId, produto, valor, compartilhada, pessoaId)
        }
    }

    fun atualizarDespesa(
        despesa: DespesaEntity,
        novoProduto: String,
        novoValor: Double,
        novaCompartilhada: Boolean,
        novaPessoaId: Long?
    ) {
        if (novoProduto.isBlank() || novoValor <= 0.0) return
        if (!novaCompartilhada && novaPessoaId == null) return

        viewModelScope.launch {
            repository.atualizarDespesa(
                despesa = despesa,
                novoProduto = novoProduto,
                novoValor = novoValor,
                novaCompartilhada = novaCompartilhada,
                novaPessoaId = novaPessoaId
            )
        }
    }

    fun alternarStatusPagamento(pessoa: PessoaParaRatearEntity, pago: Boolean) {
        viewModelScope.launch {
            repository.atualizarStatusPagamento(pessoa.id, pago)
        }
    }

    fun removerDespesa(despesa: DespesaEntity) {
        viewModelScope.launch { repository.removerDespesa(despesa) }
    }
}