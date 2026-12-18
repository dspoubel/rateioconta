package br.com.dspoubel.rateioconta.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.dspoubel.rateioconta.R
import br.com.dspoubel.rateioconta.data.local.DespesaEntity
import br.com.dspoubel.rateioconta.data.local.PessoaParaRatearEntity
import br.com.dspoubel.rateioconta.ui.viewmodel.ResultadoRateioItem
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToLong

private data class ItemExtratoPessoa(
    val id: Long,
    val descricao: String,
    val valor: Double,
    val compartilhada: Boolean
)

/**
 * Arredonda um valor monetário para 2 casas decimais (centavos).
 */
private fun Double.arredondarCentavos(): Double {
    return (this * 100.0).roundToLong() / 100.0
}

/**
 * Tela de Fechamento e Rateio da Conta.
 * - Salva o switch e o percentual da taxa de serviço em SharedPreferences
 *   com chave individual por mesa/local (mantém os valores ao sair ou fechar o app);
 * - Edição da taxa via AlertDialog ao tocar no chip de percentual, evitando
 *   qualquer retenção de foco ou teclado preso na tela principal;
 * - Checkbox por pessoa para marcar quem já pagou a sua parte, com resumo "X de Y pagaram";
 * - Os itens exibem seu valor original e, se a taxa estiver ativa,
 *   o percentual aparece em uma linha separada no card de cada pessoa;
 * - Botão na TopAppBar para compartilhar o resumo formatado (WhatsApp, etc.).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RatearContaScreen(
    nomeMesa: String,
    itensRateio: List<ResultadoRateioItem>,
    pessoasNaMesa: List<PessoaParaRatearEntity>,
    despesasNaMesa: List<DespesaEntity>,
    onAlternarPagamento: (PessoaParaRatearEntity, Boolean) -> Unit,
    onVoltar: () -> Unit
) {
    val context = LocalContext.current
    val currencyFormat = remember { NumberFormat.getCurrencyInstance(Locale.getDefault()) }

    // SharedPreferences com chave única por mesa/local
    val prefs = remember {
        context.getSharedPreferences("conta_justa_prefs", Context.MODE_PRIVATE)
    }
    val mesaKey = remember(nomeMesa) {
        nomeMesa.trim().lowercase(Locale.getDefault())
    }
    val keyIncluirTaxa = "incluir_taxa_servico_$mesaKey"
    val keyTaxaPercentual = "taxa_percentual_$mesaKey"

    var incluirTaxaServico by remember(mesaKey) {
        mutableStateOf(prefs.getBoolean(keyIncluirTaxa, false))
    }
    var taxaPercentualTexto by remember(mesaKey) {
        mutableStateOf(prefs.getString(keyTaxaPercentual, "10") ?: "10")
    }
    var mostrarDialogoTaxa by remember { mutableStateOf(false) }

    val taxaPercentual = taxaPercentualTexto
        .replace(",", ".")
        .toDoubleOrNull()
        ?.coerceAtLeast(0.0) ?: 0.0

    val taxaExibicao = remember(taxaPercentualTexto, taxaPercentual) {
        if (taxaPercentualTexto.isBlank()) "0" else taxaPercentualTexto
    }

    val subtotalGeral = remember(itensRateio) {
        itensRateio.sumOf { it.valorTotalPagar }.arredondarCentavos()
    }
    val valorTaxaGeral = if (incluirTaxaServico) {
        (subtotalGeral * (taxaPercentual / 100.0)).arredondarCentavos()
    } else {
        0.0
    }
    val totalFinalGeral = (subtotalGeral + valorTaxaGeral).arredondarCentavos()

    val totalPessoas = itensRateio.size
    val totalPagos = remember(itensRateio) {
        itensRateio.count { it.pessoa.pago }
    }

    // Strings pré-carregadas para montar a tela e o texto de compartilhamento
    val tituloShare = stringResource(R.string.share_split_title, nomeMesa)
    val chooserShare = stringResource(R.string.share_split_chooser)
    val templateRateio = stringResource(R.string.split_item_shared)
    val templateIndividual = stringResource(R.string.split_item_individual)
    val labelItemTaxa = stringResource(R.string.split_item_service_fee, taxaExibicao)
    val labelSubtotal = stringResource(R.string.label_subtotal_bill, currencyFormat.format(subtotalGeral))
    val labelTaxa = stringResource(
        R.string.label_service_fee_value,
        taxaExibicao,
        currencyFormat.format(valorTaxaGeral)
    )
    val labelTotal = stringResource(R.string.total_bill, currencyFormat.format(totalFinalGeral))
    val labelPaid = stringResource(R.string.label_paid)

    fun compartilharRateio() {
        val sb = StringBuilder()
        sb.appendLine("*$tituloShare*")
        if (incluirTaxaServico && taxaPercentual > 0.0) {
            sb.appendLine(labelSubtotal)
            sb.appendLine(labelTaxa)
        }
        sb.appendLine("*$labelTotal*")
        sb.appendLine("────────────────")

        itensRateio.forEach { item ->
            val subtotalPessoa = item.valorTotalPagar.arredondarCentavos()
            val taxaPessoa = if (incluirTaxaServico) {
                (subtotalPessoa * (taxaPercentual / 100.0)).arredondarCentavos()
            } else {
                0.0
            }
            val totalPessoa = (subtotalPessoa + taxaPessoa).arredondarCentavos()
            val statusPago = if (item.pessoa.pago) " (✅ $labelPaid)" else ""

            sb.appendLine("*${item.pessoa.nome}*: ${currencyFormat.format(totalPessoa)}$statusPago")

            if (pessoasNaMesa.isNotEmpty()) {
                despesasNaMesa.forEach { despesa ->
                    if (despesa.compartilhada) {
                        val cota = (despesa.valor / pessoasNaMesa.size).arredondarCentavos()
                        val desc = String.format(templateRateio, despesa.produto)
                        sb.appendLine("  • $desc: ${currencyFormat.format(cota)}")
                    } else if (despesa.pessoaId == item.pessoa.id) {
                        val desc = String.format(templateIndividual, despesa.produto)
                        sb.appendLine("  • $desc: ${currencyFormat.format(despesa.valor.arredondarCentavos())}")
                    }
                }
            }

            if (incluirTaxaServico && taxaPessoa > 0.0) {
                sb.appendLine("  • $labelItemTaxa: ${currencyFormat.format(taxaPessoa)}")
            }

            sb.appendLine()
        }

        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, sb.toString().trim())
        }
        context.startActivity(Intent.createChooser(sendIntent, chooserShare))
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("${stringResource(R.string.menu_split_bill)} - $nomeMesa") },
                navigationIcon = {
                    IconButton(onClick = onVoltar) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                },
                actions = {
                    if (itensRateio.isNotEmpty()) {
                        IconButton(onClick = { compartilharRateio() }) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = stringResource(R.string.action_share_split)
                            )
                        }
                    }
                }
            )
        }
    ) { padding ->
        if (itensRateio.isEmpty()) {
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
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // --- BLOCO 1: Card do Total Geral + Switch + Chip da Taxa + Progresso Pago ---
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (incluirTaxaServico && taxaPercentual > 0.0) {
                                Text(
                                    text = labelSubtotal,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = labelTaxa,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = labelTotal,
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )

                                Text(
                                    text = stringResource(
                                        R.string.summary_paid_progress,
                                        totalPagos,
                                        totalPessoas
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                            }

                            HorizontalDivider(
                                thickness = 0.6.dp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.25f)
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = stringResource(R.string.label_service_fee),
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium
                                    )

                                    if (incluirTaxaServico) {
                                        AssistChip(
                                            onClick = { mostrarDialogoTaxa = true },
                                            label = {
                                                Text(
                                                    text = "$taxaExibicao${stringResource(R.string.label_service_fee_percent)}",
                                                    fontWeight = FontWeight.Bold
                                                )
                                            },
                                            trailingIcon = {
                                                Icon(
                                                    imageVector = Icons.Default.Edit,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        )
                                    }
                                }

                                Switch(
                                    checked = incluirTaxaServico,
                                    onCheckedChange = {
                                        incluirTaxaServico = it
                                        prefs.edit()
                                            .putBoolean(keyIncluirTaxa, it)
                                            .apply()
                                    }
                                )
                            }
                        }
                    }
                }

                // --- BLOCO 2: Card individual de cada pessoa ---
                items(itensRateio, key = { "rateio_${it.pessoa.id}" }) { item ->
                    PessoaExtratoCard(
                        itemRateio = item,
                        totalPessoasNaMesa = pessoasNaMesa.size,
                        despesasNaMesa = despesasNaMesa,
                        incluirTaxaServico = incluirTaxaServico,
                        taxaPercentual = taxaPercentual,
                        taxaExibicao = taxaExibicao,
                        currencyFormat = currencyFormat,
                        onAlternarPagamento = { pago ->
                            onAlternarPagamento(item.pessoa, pago)
                        }
                    )
                }
            }
        }
    }

    // --- Diálogo para edição da taxa de serviço ---
    if (mostrarDialogoTaxa) {
        var taxaTemp by remember(mostrarDialogoTaxa) { mutableStateOf(taxaPercentualTexto) }

        fun salvarTaxa() {
            taxaPercentualTexto = taxaTemp
            prefs.edit().putString(keyTaxaPercentual, taxaTemp).apply()
            mostrarDialogoTaxa = false
        }

        AlertDialog(
            onDismissRequest = { mostrarDialogoTaxa = false },
            title = { Text(stringResource(R.string.label_service_fee)) },
            text = {
                OutlinedTextField(
                    value = taxaTemp,
                    onValueChange = { input ->
                        val filtrado = buildString {
                            var separadorUsado = false
                            for (ch in input) {
                                if (ch.isDigit()) {
                                    append(ch)
                                } else if ((ch == '.' || ch == ',') && !separadorUsado) {
                                    append(ch)
                                    separadorUsado = true
                                }
                            }
                        }.take(6)
                        taxaTemp = filtrado
                    },
                    singleLine = true,
                    suffix = { Text(stringResource(R.string.label_service_fee_percent)) },
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { salvarTaxa() }
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = { salvarTaxa() }) {
                    Text(stringResource(R.string.btn_save_changes))
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDialogoTaxa = false }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        )
    }
}

@Composable
private fun PessoaExtratoCard(
    itemRateio: ResultadoRateioItem,
    totalPessoasNaMesa: Int,
    despesasNaMesa: List<DespesaEntity>,
    incluirTaxaServico: Boolean,
    taxaPercentual: Double,
    taxaExibicao: String,
    currencyFormat: NumberFormat,
    onAlternarPagamento: (Boolean) -> Unit
) {
    val templateRateio = stringResource(R.string.split_item_shared)
    val templateIndividual = stringResource(R.string.split_item_individual)
    val labelItemTaxa = stringResource(R.string.split_item_service_fee, taxaExibicao)

    val jaPagou = itemRateio.pessoa.pago
    val subtotalPessoa = itemRateio.valorTotalPagar.arredondarCentavos()
    val taxaPessoa = if (incluirTaxaServico) {
        (subtotalPessoa * (taxaPercentual / 100.0)).arredondarCentavos()
    } else {
        0.0
    }
    val totalPessoaFinal = (subtotalPessoa + taxaPessoa).arredondarCentavos()

    val itensDaPessoa = remember(
        itemRateio,
        totalPessoasNaMesa,
        despesasNaMesa,
        templateRateio,
        templateIndividual
    ) {
        if (totalPessoasNaMesa <= 0) return@remember emptyList()

        despesasNaMesa.mapNotNull { despesa ->
            if (despesa.compartilhada) {
                val cota = (despesa.valor / totalPessoasNaMesa).arredondarCentavos()
                ItemExtratoPessoa(
                    id = despesa.id,
                    descricao = String.format(templateRateio, despesa.produto),
                    valor = cota,
                    compartilhada = true
                )
            } else if (despesa.pessoaId == itemRateio.pessoa.id) {
                ItemExtratoPessoa(
                    id = despesa.id,
                    descricao = String.format(templateIndividual, despesa.produto),
                    valor = despesa.valor.arredondarCentavos(),
                    compartilhada = false
                )
            } else {
                null
            }
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (jaPagou) {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            }
        )
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onAlternarPagamento(!jaPagou) },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = jaPagou,
                        onCheckedChange = { onAlternarPagamento(it) }
                    )

                    Spacer(modifier = Modifier.width(4.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = itemRateio.pessoa.nome,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textDecoration = if (jaPagou) TextDecoration.LineThrough else null,
                            color = if (jaPagou) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                        if (jaPagou) {
                            Text(
                                text = stringResource(R.string.label_paid),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Text(
                    text = currencyFormat.format(totalPessoaFinal),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textDecoration = if (jaPagou) TextDecoration.LineThrough else null,
                    color = if (jaPagou) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.primary
                    }
                )
            }

            HorizontalDivider(thickness = 0.8.dp)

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

                        Text(
                            text = currencyFormat.format(linha.valor),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                if (incluirTaxaServico && taxaPessoa > 0.0) {
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = MaterialTheme.colorScheme.outlineVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Percent,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = labelItemTaxa,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Spacer(Modifier.width(8.dp))

                        Text(
                            text = currencyFormat.format(taxaPessoa),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}