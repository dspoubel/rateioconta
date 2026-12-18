package br.com.dspoubel.rateioconta.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.dspoubel.rateioconta.R
import br.com.dspoubel.rateioconta.data.local.DespesaEntity
import br.com.dspoubel.rateioconta.data.local.PessoaParaRatearEntity
import br.com.dspoubel.rateioconta.data.local.ProdutoEntity
import java.text.NumberFormat
import java.util.Locale

/**
 * Tela de Lançamento de Despesas na mesa.
 * Inclui:
 * - Seletor de Produto com botão '+' para cadastrar novo;
 * - Valor unitário + Quantidade (com botões '-' e '+') calculando o total automaticamente;
 * - Opção de despesa compartilhada ou individual com botão '+' para cadastrar pessoa;
 * - Toque no card da despesa lançada para editar descrição, valor e pagador;
 * - Preservação dos dados do formulário via rememberSaveable ao navegar para cadastros.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LancarDespesaScreen(
    nomeMesa: String,
    produtosCadastrados: List<ProdutoEntity>,
    pessoasNaMesa: List<PessoaParaRatearEntity>,
    despesasNaMesa: List<DespesaEntity>,
    onAdicionarDespesa: (String, Double, Boolean, Long?) -> Unit,
    onAtualizarDespesa: (DespesaEntity, String, Double, Boolean, Long?) -> Unit,
    onRemoverDespesa: (DespesaEntity) -> Unit,
    onNavigateCadastroProdutos: () -> Unit,
    onNavigateCadastroPessoas: () -> Unit,
    onVoltar: () -> Unit
) {
    val focusManager = LocalFocusManager.current

    // Estados persistidos na pilha de navegação (rememberSaveable)
    var produtoTexto by rememberSaveable { mutableStateOf("") }
    var produtoDropdownExpanded by remember { mutableStateOf(false) }
    var valorTexto by rememberSaveable { mutableStateOf("") }
    var quantidadeTexto by rememberSaveable { mutableStateOf("1") }
    var compartilhada by rememberSaveable { mutableStateOf(true) }

    var pessoaSelecionadaId by rememberSaveable { mutableStateOf<Long?>(null) }
    val pessoaSelecionada = remember(pessoasNaMesa, pessoaSelecionadaId) {
        pessoasNaMesa.find { it.id == pessoaSelecionadaId } ?: pessoasNaMesa.firstOrNull()
    }
    var spinnerExpanded by remember { mutableStateOf(false) }

    // Estado da despesa aberta para edição
    var despesaParaEditar by remember { mutableStateOf<DespesaEntity?>(null) }

    val currencyFormat = remember { NumberFormat.getCurrencyInstance(Locale.getDefault()) }

    // Cálculos dinâmicos de valor unitário, quantidade e total do item
    val valorUnitario = valorTexto.replace(",", ".").toDoubleOrNull() ?: 0.0
    val quantidade = quantidadeTexto.toIntOrNull()?.coerceAtLeast(1) ?: 1
    val totalItem = valorUnitario * quantidade

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("${stringResource(R.string.menu_add_expense)} - $nomeMesa") },
                navigationIcon = {
                    IconButton(onClick = onVoltar) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // --- BLOCO 1: Formulário ---
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Campo 1: Produto + botão '+'
                    Text(
                        text = stringResource(R.string.label_product),
                        style = MaterialTheme.typography.labelLarge
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ExposedDropdownMenuBox(
                            expanded = produtoDropdownExpanded && produtosCadastrados.isNotEmpty(),
                            onExpandedChange = {
                                focusManager.clearFocus()
                                if (produtosCadastrados.isNotEmpty()) {
                                    produtoDropdownExpanded = it
                                } else {
                                    onNavigateCadastroProdutos()
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = produtoTexto,
                                onValueChange = {},
                                readOnly = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                                placeholder = {
                                    Text(
                                        text = if (produtosCadastrados.isEmpty()) {
                                            stringResource(R.string.empty_products)
                                        } else {
                                            stringResource(R.string.hint_product)
                                        }
                                    )
                                },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(
                                        expanded = produtoDropdownExpanded && produtosCadastrados.isNotEmpty()
                                    )
                                },
                                singleLine = true
                            )

                            ExposedDropdownMenu(
                                expanded = produtoDropdownExpanded && produtosCadastrados.isNotEmpty(),
                                onDismissRequest = { produtoDropdownExpanded = false }
                            ) {
                                produtosCadastrados.forEach { prod ->
                                    DropdownMenuItem(
                                        text = {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(prod.nome)
                                                if (prod.valorPadrao > 0.0) {
                                                    Text(
                                                        text = currencyFormat.format(prod.valorPadrao),
                                                        color = MaterialTheme.colorScheme.primary,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                }
                                            }
                                        },
                                        onClick = {
                                            produtoTexto = prod.nome
                                            if (prod.valorPadrao > 0.0) {
                                                valorTexto = String.format(
                                                    Locale.US,
                                                    "%.2f",
                                                    prod.valorPadrao
                                                )
                                            }
                                            produtoDropdownExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        FilledTonalIconButton(
                            onClick = {
                                focusManager.clearFocus()
                                onNavigateCadastroProdutos()
                            },
                            modifier = Modifier.size(56.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = stringResource(R.string.menu_register_products)
                            )
                        }
                    }

                    // Campo 2: Valor unitário + Quantidade lado a lado
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.label_unit_price),
                                style = MaterialTheme.typography.labelLarge
                            )
                            Spacer(Modifier.height(4.dp))
                            OutlinedTextField(
                                value = valorTexto,
                                onValueChange = { valorTexto = it },
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = { Text(stringResource(R.string.hint_amount)) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true
                            )
                        }

                        Column(modifier = Modifier.width(152.dp)) {
                            Text(
                                text = stringResource(R.string.label_quantity),
                                style = MaterialTheme.typography.labelLarge
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                FilledTonalIconButton(
                                    onClick = {
                                        val novaQtd = (quantidade - 1).coerceAtLeast(1)
                                        quantidadeTexto = novaQtd.toString()
                                    },
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = null)
                                }

                                OutlinedTextField(
                                    value = quantidadeTexto,
                                    onValueChange = { input ->
                                        // Aceita apenas dígitos
                                        quantidadeTexto = input.filter { it.isDigit() }
                                    },
                                    modifier = Modifier.width(56.dp),
                                    textStyle = LocalTextStyle.current.copy(
                                        textAlign = TextAlign.Center,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true
                                )

                                FilledTonalIconButton(
                                    onClick = {
                                        quantidadeTexto = (quantidade + 1).toString()
                                    },
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null)
                                }
                            }
                        }
                    }

                    // Prévia do valor total do item quando houver valor > 0 e quantidade > 1
                    if (totalItem > 0.0 && quantidade > 1) {
                        Text(
                            text = stringResource(
                                R.string.label_subtotal_expense,
                                currencyFormat.format(totalItem)
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    // Campo 3: CheckBox Despesa Compartilhada
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = compartilhada,
                            onCheckedChange = {
                                focusManager.clearFocus()
                                compartilhada = it
                            }
                        )
                        Text(stringResource(R.string.label_shared_expense))
                    }

                    // Campo 4: Quem Paga + botão '+'
                    Text(
                        text = stringResource(R.string.label_who_pays),
                        style = MaterialTheme.typography.labelLarge
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ExposedDropdownMenuBox(
                            expanded = spinnerExpanded && !compartilhada && pessoasNaMesa.isNotEmpty(),
                            onExpandedChange = {
                                if (!compartilhada) {
                                    focusManager.clearFocus()
                                    if (pessoasNaMesa.isNotEmpty()) {
                                        spinnerExpanded = it
                                    } else {
                                        onNavigateCadastroPessoas()
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = pessoaSelecionada?.nome
                                    ?: stringResource(R.string.error_no_person_selected),
                                onValueChange = {},
                                readOnly = true,
                                enabled = !compartilhada,
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(
                                        expanded = spinnerExpanded && !compartilhada
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                                singleLine = true
                            )

                            ExposedDropdownMenu(
                                expanded = spinnerExpanded && !compartilhada && pessoasNaMesa.isNotEmpty(),
                                onDismissRequest = { spinnerExpanded = false }
                            ) {
                                pessoasNaMesa.forEach { pessoa ->
                                    DropdownMenuItem(
                                        text = { Text(pessoa.nome) },
                                        onClick = {
                                            pessoaSelecionadaId = pessoa.id
                                            spinnerExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        FilledTonalIconButton(
                            onClick = {
                                focusManager.clearFocus()
                                onNavigateCadastroPessoas()
                            },
                            modifier = Modifier.size(56.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = stringResource(R.string.menu_register_people)
                            )
                        }
                    }

                    // Botão Adicionar Despesa
                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            if (produtoTexto.isNotBlank() &&
                                totalItem > 0.0 &&
                                (compartilhada || pessoaSelecionada != null)
                            ) {
                                // Se quantidade > 1, prefixa no nome do produto (ex: "3x Coca-Cola")
                                val descricaoFinal = if (quantidade > 1) {
                                    "${quantidade}x $produtoTexto"
                                } else {
                                    produtoTexto
                                }

                                onAdicionarDespesa(
                                    descricaoFinal,
                                    totalItem,
                                    compartilhada,
                                    pessoaSelecionada?.id
                                )
                                // Limpa os campos após adicionar
                                produtoTexto = ""
                                valorTexto = ""
                                quantidadeTexto = "1"
                                compartilhada = true
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.btn_add_expense))
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))

                    Text(
                        text = stringResource(R.string.expenses_list_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // --- BLOCO 2: Lista de despesas lançadas ---
            items(despesasNaMesa, key = { it.id }) { despesa ->
                val pagadorNome = if (despesa.compartilhada) {
                    stringResource(R.string.shared_label)
                } else {
                    pessoasNaMesa.find { it.id == despesa.pessoaId }?.nome ?: "-"
                }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { despesaParaEditar = despesa }
                ) {
                    Row(
                        modifier = Modifier
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                            .fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = despesa.produto,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "${currencyFormat.format(despesa.valor)} • $pagadorNome",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                        IconButton(onClick = { onRemoverDespesa(despesa) }) {
                            Icon(
                                Icons.Default.Delete,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }

    // --- Diálogo de edição de despesa (com quantidade e valor unitário) ---
    despesaParaEditar?.let { despesa ->
        // Separa "3x Coca-Cola" em quantidade = 3 e produto = "Coca-Cola"
        val matchQtd = remember(despesa.id) {
            Regex("""^(\d+)x\s+(.+)$""").find(despesa.produto)
        }
        val qtdInicial = matchQtd?.groupValues?.get(1)?.toIntOrNull()?.coerceAtLeast(1) ?: 1
        val nomeInicial = matchQtd?.groupValues?.get(2) ?: despesa.produto
        val unitarioInicial = if (qtdInicial > 0) despesa.valor / qtdInicial else despesa.valor

        var editProduto by remember(despesa.id) { mutableStateOf(nomeInicial) }
        var editValorTexto by remember(despesa.id) {
            mutableStateOf(String.format(Locale.US, "%.2f", unitarioInicial))
        }
        var editQuantidadeTexto by remember(despesa.id) { mutableStateOf(qtdInicial.toString()) }
        var editCompartilhada by remember(despesa.id) { mutableStateOf(despesa.compartilhada) }
        var editPessoaId by remember(despesa.id) {
            mutableStateOf(despesa.pessoaId ?: pessoasNaMesa.firstOrNull()?.id)
        }
        var editSpinnerExpanded by remember { mutableStateOf(false) }

        val editPessoaSelecionada = pessoasNaMesa.find { it.id == editPessoaId }
            ?: pessoasNaMesa.firstOrNull()
        val editValorUnitario = editValorTexto.replace(",", ".").toDoubleOrNull() ?: 0.0
        val editQuantidade = editQuantidadeTexto.toIntOrNull()?.coerceAtLeast(1) ?: 1
        val editTotal = editValorUnitario * editQuantidade

        AlertDialog(
            onDismissRequest = { despesaParaEditar = null },
            title = { Text(stringResource(R.string.edit_expense)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editProduto,
                        onValueChange = { editProduto = it },
                        label = { Text(stringResource(R.string.label_product)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = editValorTexto,
                            onValueChange = { editValorTexto = it },
                            label = { Text(stringResource(R.string.label_unit_price)) },
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true
                        )

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = stringResource(R.string.label_quantity),
                                style = MaterialTheme.typography.labelSmall
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                FilledTonalIconButton(
                                    onClick = {
                                        val novaQtd = (editQuantidade - 1).coerceAtLeast(1)
                                        editQuantidadeTexto = novaQtd.toString()
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Default.Remove, contentDescription = null)
                                }

                                OutlinedTextField(
                                    value = editQuantidadeTexto,
                                    onValueChange = { input ->
                                        editQuantidadeTexto = input.filter { it.isDigit() }
                                    },
                                    modifier = Modifier.width(48.dp),
                                    textStyle = LocalTextStyle.current.copy(
                                        textAlign = TextAlign.Center,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true
                                )

                                FilledTonalIconButton(
                                    onClick = {
                                        editQuantidadeTexto = (editQuantidade + 1).toString()
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null)
                                }
                            }
                        }
                    }

                    if (editTotal > 0.0) {
                        Text(
                            text = stringResource(
                                R.string.label_subtotal_expense,
                                currencyFormat.format(editTotal)
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = editCompartilhada,
                            onCheckedChange = { editCompartilhada = it }
                        )
                        Text(stringResource(R.string.label_shared_expense))
                    }

                    if (!editCompartilhada) {
                        ExposedDropdownMenuBox(
                            expanded = editSpinnerExpanded && pessoasNaMesa.isNotEmpty(),
                            onExpandedChange = {
                                if (pessoasNaMesa.isNotEmpty()) {
                                    editSpinnerExpanded = it
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = editPessoaSelecionada?.nome
                                    ?: stringResource(R.string.error_no_person_selected),
                                onValueChange = {},
                                readOnly = true,
                                label = { Text(stringResource(R.string.label_who_pays)) },
                                trailingIcon = {
                                    ExposedDropdownMenuDefaults.TrailingIcon(
                                        expanded = editSpinnerExpanded
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .menuAnchor(MenuAnchorType.PrimaryNotEditable),
                                singleLine = true
                            )

                            ExposedDropdownMenu(
                                expanded = editSpinnerExpanded && pessoasNaMesa.isNotEmpty(),
                                onDismissRequest = { editSpinnerExpanded = false }
                            ) {
                                pessoasNaMesa.forEach { pessoa ->
                                    DropdownMenuItem(
                                        text = { Text(pessoa.nome) },
                                        onClick = {
                                            editPessoaId = pessoa.id
                                            editSpinnerExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val descricaoFinal = if (editQuantidade > 1) {
                            "${editQuantidade}x ${editProduto.trim()}"
                        } else {
                            editProduto.trim()
                        }

                        onAtualizarDespesa(
                            despesa,
                            descricaoFinal,
                            editTotal,
                            editCompartilhada,
                            editPessoaSelecionada?.id
                        )
                        despesaParaEditar = null
                    },
                    enabled = editProduto.isNotBlank() &&
                            editTotal > 0.0 &&
                            (editCompartilhada || editPessoaSelecionada != null)
                ) {
                    Text(stringResource(R.string.btn_save_changes))
                }
            },
            dismissButton = {
                TextButton(onClick = { despesaParaEditar = null }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        )
    }
}