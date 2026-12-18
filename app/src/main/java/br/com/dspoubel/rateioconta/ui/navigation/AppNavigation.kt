package br.com.dspoubel.rateioconta.ui.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import br.com.dspoubel.rateioconta.ui.screens.*
import br.com.dspoubel.rateioconta.ui.viewmodel.RateioViewModel

/**
 * Gerenciador central de rotas do aplicativo (Navigation Compose).
 * Conecta as 6 telas ao RateioViewModel compartilhado.
 */
@Composable
fun AppNavigation(viewModel: RateioViewModel = viewModel()) {
    // Controlador da pilha de navegação
    val navController = rememberNavController()

    // Coleta os StateFlows do ViewModel como estados observáveis do Compose
    val mesas by viewModel.mesas.collectAsState()
    val mesaIdAtual by viewModel.mesaSelecionadaId.collectAsState()
    val todasAsPessoas by viewModel.todasAsPessoasHistorico.collectAsState()
    val produtosCadastrados by viewModel.produtosCadastrados.collectAsState()
    val pessoasNaMesa by viewModel.pessoasDaMesaAtual.collectAsState()
    val despesasNaMesa by viewModel.despesasDaMesaAtual.collectAsState()
    val resultadoRateio by viewModel.resultadoRateio.collectAsState()

    // Obtém o nome da mesa selecionada para exibir no topo das telas
    val nomeMesaAtual = mesas.find { it.id == mesaIdAtual }?.nome ?: ""

    NavHost(navController = navController, startDestination = "mesas") {
        // Rota 1: Listagem e criação de Mesas
        composable("mesas") {
            MesasScreen(
                mesas = mesas,
                onCriarMesa = { nome -> viewModel.criarMesa(nome) },
                onAbrirMesa = { mesa ->
                    viewModel.selecionarMesa(mesa.id)
                    navController.navigate("menu_mesa")
                },
                onLimparMesa = { mesa -> viewModel.limparMesa(mesa) },
                onDeletarMesa = { mesa -> viewModel.deletarMesa(mesa) }
            )
        }

        // Rota 2: Menu Principal da mesa
        composable("menu_mesa") {
            MenuMesaScreen(
                nomeMesa = nomeMesaAtual,
                onVoltar = { navController.popBackStack() },
                onNavigateCadastroPessoas = { navController.navigate("cadastro_pessoas") },
                onNavigateCadastroProdutos = { navController.navigate("cadastro_produtos") },
                onNavigateLancarDespesas = { navController.navigate("lancar_despesas") },
                onNavigateRatearConta = { navController.navigate("ratear_conta") }
            )
        }

        // Rota 3: Cadastro de Pessoas com Autocomplete e validação de exclusão
        composable("cadastro_pessoas") {
            CadastroPessoaScreen(
                nomeMesa = nomeMesaAtual,
                todasAsPessoas = todasAsPessoas,
                pessoasNaMesa = pessoasNaMesa,
                despesasNaMesa = despesasNaMesa,
                onCadastrar = viewModel::cadastrarPessoa,
                onRemover = viewModel::removerPessoa,
                onVoltar = { navController.popBackStack() }
            )
        }

        // Rota 4: Cadastro e Edição de Produtos no catálogo global
        composable("cadastro_produtos") {
            CadastroProdutoScreen(
                produtos = produtosCadastrados,
                onCadastrarProduto = viewModel::cadastrarProduto,
                onAtualizarProduto = viewModel::atualizarProduto,
                onRemoverProduto = viewModel::removerProduto,
                onVoltar = { navController.popBackStack() }
            )
        }

        // Rota 5: Lançamento de Despesas (com botões '+' para Produtos e Pessoas)
        composable("lancar_despesas") {
            LancarDespesaScreen(
                nomeMesa = nomeMesaAtual,
                produtosCadastrados = produtosCadastrados,
                pessoasNaMesa = pessoasNaMesa,
                despesasNaMesa = despesasNaMesa,
                onAdicionarDespesa = viewModel::adicionarDespesa,
                onAtualizarDespesa = viewModel::atualizarDespesa,
                onRemoverDespesa = viewModel::removerDespesa,
                onNavigateCadastroProdutos = { navController.navigate("cadastro_produtos") },
                onNavigateCadastroPessoas = { navController.navigate("cadastro_pessoas") },
                onVoltar = { navController.popBackStack() }
            )
        }

        // Rota 6: Rateio da Conta e Detalhamento por Produto
        composable("ratear_conta") {
            RatearContaScreen(
                nomeMesa = nomeMesaAtual,
                itensRateio = resultadoRateio,
                pessoasNaMesa = pessoasNaMesa,
                despesasNaMesa = despesasNaMesa,
                onAlternarPagamento = viewModel::alternarStatusPagamento,
                onVoltar = { navController.popBackStack() }
            )
        }
    }
}