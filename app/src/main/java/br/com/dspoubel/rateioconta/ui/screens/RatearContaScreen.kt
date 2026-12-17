package br.com.dspoubel.rateioconta.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import br.com.dspoubel.rateioconta.R
import br.com.dspoubel.rateioconta.data.local.DespesaEntity
import br.com.dspoubel.rateioconta.data.local.PessoaParaRatearEntity
import br.com.dspoubel.rateioconta.ui.viewmodel.ResultadoRateioItem
import java.text.NumberFormat
import java.util.Locale

/**
 * Modelo auxiliar interno que representa uma linha de item dentro do extrato de uma pessoa.
 * Exemplo:
 * - descricao = "Rateio Calzone", valor = 50.00, compartilhada = true
 * - descricao = "Coca cola", valor = 10.00, compartilhada = false
 */
private data class ItemExtratoPessoa(
    val id: Long,
    val descricao: String,
    val valor: Double,
    val compartilhada: Boolean
)

/**
 * Tela de Fechamento e Rateio da Conta.
 * Exibe:
 * 1. O card superior com o Total Geral da Mesa;
 * 2. Um card por cliente mostrando seu Nome, o Valor Total a pagar e, logo na sequência,
 *    a lista detalhada de todos os itens (rateios compartilhados + consumos individuais)
 *    que compõem o total daquela pessoa.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RatearContaScreen(
    nomeMesa: String,
    itensRateio: List<ResultadoRateioItem>,
    pessoasNaMesa: List<PessoaParaRatearEntity>,
    despesasNaMesa: List<DespesaEntity>,
    onVoltar: () -> Unit
) {
    // Formatador de moeda conforme o idioma/região do aparelho (R$, $, etc.)
    val currencyFormat = remember { NumberFormat.getCurrencyInstance(Locale.getDefault()) }

    // Calcula o valor total geral da mesa somando o total individual de cada participante
    val totalGeral = remember(itensRateio) { itensRateio.sumOf { it.valorTotalPagar } }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("${stringResource(R.string.menu_split_bill)} - $nomeMesa") },
                navigationIcon = {
                    // Botão de voltar para o menu principal da mesa
                    IconButton(onClick = onVoltar) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
            )
        }
    ) { padding ->
        if (itensRateio.isEmpty()) {
            // Caso não existam pessoas cadastradas na mesa, exibe mensagem orientativa
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(stringResource(R.string.empty_split))
            }
        } else {
            // Lista rolável principal contendo o Total Geral no topo e um Card detalhado por pessoa
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // --- BLOCO 1: Card em destaque com o Total Geral da Mesa ---
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = stringResource(
                                R.string.total_bill,
                                currencyFormat.format(totalGeral)
                            ),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }

                // --- BLOCO 2: Card individual de cada pessoa com seu total e seus itens ---
                items(itensRateio, key = { "rateio_${it.pessoa.id}" }) { item ->
                    PessoaExtratoCard(
                        itemRateio = item,
                        totalPessoasNaMesa = pessoasNaMesa.size,
                        despesasNaMesa = despesasNaMesa,
                        currencyFormat = currencyFormat
                    )
                }
            }
        }
    }
}

/**
 * Card que apresenta o fechamento completo de um único cliente:
 * - Cabeçalho: Nome do cliente + Valor Total que ele deve pagar;
 * - Corpo: Lista de cada item pago por ele (rateios compartilhados e itens individuais).
 */
@Composable
private fun PessoaExtratoCard(
    itemRateio: ResultadoRateioItem,
    totalPessoasNaMesa: Int,
    despesasNaMesa: List<DespesaEntity>,
    currencyFormat: NumberFormat
) {
    // Pré-carrega os templates internacionalizados para formatar os itens
    val templateRateio = stringResource(R.string.split_item_shared)
    val templateIndividual = stringResource(R.string.split_item_individual)

    // Monta a lista de despesas que esta pessoa está pagando:
    // 1. Todas as despesas compartilhadas (divididas pelo número de pessoas na mesa)
    // 2. Todas as despesas individuais atribuídas exclusivamente a este cliente
    val itensDaPessoa = remember(itemRateio, totalPessoasNaMesa, despesasNaMesa) {
        if (totalPessoasNaMesa <= 0) return@remember emptyList()

        despesasNaMesa.mapNotNull { despesa ->
            if (despesa.compartilhada) {
                // Despesa compartilhada: calcula a cota desta pessoa
                val cota = despesa.valor / totalPessoasNaMesa
                ItemExtratoPessoa(
                    id = despesa.id,
                    descricao = String.format(templateRateio, despesa.produto),
                    valor = cota,
                    compartilhada = true
                )
            } else if (despesa.pessoaId == itemRateio.pessoa.id) {
                // Despesa individual desta pessoa: atribui o valor integral do produto
                ItemExtratoPessoa(
                    id = despesa.id,
                    descricao = String.format(templateIndividual, despesa.produto),
                    valor = despesa.valor,
                    compartilhada = false
                )
            } else {
                // Despesa individual de outra pessoa: não entra na lista deste cliente
                null
            }
        }
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Cabeçalho do Card: Nome da Pessoa à esquerda e Valor Total à direita
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = itemRateio.pessoa.nome,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = currencyFormat.format(itemRateio.valorTotalPagar),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            HorizontalDivider(thickness = 0.8.dp)

            // Lista sequencial de cada despesa que esta pessoa está pagando
            if (itensDaPessoa.isEmpty()) {
                Text(
                    text = stringResource(R.string.split_no_expenses_for_person),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                itensDaPessoa.forEach { linha ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Ícone diferenciando Rateio (grupo) de Consumo Individual (pessoa) + Nome do item
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (linha.compartilhada) Icons.Default.Group else Icons.Default.Person,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = if (linha.compartilhada) {
                                    MaterialTheme.colorScheme.secondary
                                } else {
                                    MaterialTheme.colorScheme.tertiary
                                }
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = linha.descricao,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Spacer(Modifier.width(8.dp))

                        // Valor pago por esta pessoa neste item específico
                        Text(
                            text = currencyFormat.format(linha.valor),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}