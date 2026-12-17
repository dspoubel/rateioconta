package br.com.dspoubel.rateioconta.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import br.com.dspoubel.rateioconta.R
import br.com.dspoubel.rateioconta.data.local.DespesaEntity
import br.com.dspoubel.rateioconta.data.local.PessoaParaRatearEntity
import br.com.dspoubel.rateioconta.data.local.ProdutoEntity
import java.text.NumberFormat
import java.util.Locale

/**
 * Tela de Lançamento de Despesas na mesa.
 * Permite:
 * 1. Selecionar um produto cadastrado sem abrir o teclado (ou tocar no '+' para abrir o Cadastro de Produtos);
 * 2. Preencher ou ajustar o valor do item;
 * 3. Definir se a despesa é compartilhada ou individual;
 * 4. Selecionar quem paga ou tocar no '+' ao lado para abrir o Cadastro de Pessoas;
 * 5. Visualizar e rolar todas as despesas lançadas na mesa.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LancarDespesaScreen(
    nomeMesa: String,
    produtosCadastrados: List<ProdutoEntity>,
    pessoasNaMesa: List<PessoaParaRatearEntity>,
    despesasNaMesa: List<DespesaEntity>,
    onAdicionarDespesa: (String, Double, Boolean, Long?) -> Unit,
    onRemoverDespesa: (DespesaEntity) -> Unit,
    onNavigateCadastroProdutos: () -> Unit, // Callback para abrir a tela Cadastro de Produtos
    onNavigateCadastroPessoas: () -> Unit,  // Callback para abrir a tela Cadastro de Pessoas
    onVoltar: () -> Unit
) {
    // Gerenciador de foco da tela: usado para fechar/evitar o teclado ao abrir listas suspensas
    val focusManager = LocalFocusManager.current

    // Estados locais do formulário de despesa
    var produtoTexto by remember { mutableStateOf("") }
    var produtoDropdownExpanded by remember { mutableStateOf(false) }
    var valorTexto by remember { mutableStateOf("") }
    var compartilhada by remember { mutableStateOf(true) }

    // Mantém a seleção atual se a pessoa continuar na mesa; caso contrário, seleciona a primeira
    var pessoaSelecionada by remember(pessoasNaMesa) {
        mutableStateOf(
            pessoasNaMesa.find { it.id == pessoaSelecionada?.id } ?: pessoasNaMesa.firstOrNull()
        )
    }
    var spinnerExpanded by remember { mutableStateOf(false) }

    // Formatador monetário conforme a configuração regional do aparelho (R$, $, etc.)
    val currencyFormat = remember { NumberFormat.getCurrencyInstance(Locale.getDefault()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("${stringResource(R.string.menu_add_expense)} - $nomeMesa") },
                navigationIcon = {
                    // Botão de voltar para o menu da mesa
                    IconButton(onClick = onVoltar) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
            )
        }
    ) { padding ->
        // LazyColumn única: permite rolar toda a tela (formulário + lista de despesas) sem cortes
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding(), // Ajusta o espaçamento automaticamente quando o teclado abrir no campo Valor
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // --- BLOCO 1: Formulário de lançamento de despesa ---
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Rótulo do campo Produto
                    Text(
                        text = stringResource(R.string.label_product),
                        style = MaterialTheme.typography.labelLarge
                    )

                    // Linha contendo o seletor de Produto + Botão '+' para cadastrar novo produto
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
                                    // Se não houver produtos cadastrados, abre direto o Cadastro de Produtos
                                    onNavigateCadastroProdutos()
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedTextField(
                                value = produtoTexto,
                                onValueChange = {},
                                readOnly = true, // Bloqueia o teclado virtual ao tocar no campo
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

                            // Menu suspenso exibindo todos os produtos cadastrados e seus preços padrão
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

                        // Botão '+' ao lado do campo Produto: abre a tela CadastroProdutoScreen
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

                    // Campo 2: Valor numérico da despesa
                    Text(
                        text = stringResource(R.string.label_amount),
                        style = MaterialTheme.typography.labelLarge
                    )
                    OutlinedTextField(
                        value = valorTexto,
                        onValueChange = { valorTexto = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text(stringResource(R.string.hint_amount)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )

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

                    // Campo 4: Seletor Quem Paga + Botão '+' para cadastrar/editar pessoas da mesa
                    Text(
                        text = stringResource(R.string.label_who_pays),
                        style = MaterialTheme.typography.labelLarge
                    )

                    // Linha contendo o seletor de Pessoa + Botão '+' igual ao campo Produto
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
                                        // Se não houver pessoas cadastradas na mesa, abre direto o Cadastro de Pessoas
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
                                readOnly = true,            // Bloqueia o teclado virtual ao tocar
                                enabled = !compartilhada,   // Desabilita quando a despesa é compartilhada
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
                                            pessoaSelecionada = pessoa
                                            spinnerExpanded = false
                                        }
                                    )
                                }
                            }
                        }

                        // Botão '+' ao lado de Quem Paga: abre CadastroPessoaScreen para incluir ou remover pessoas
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

                    // Botão Adicionar Despesa: grava no banco SQLite
                    Button(
                        onClick = {
                            focusManager.clearFocus()
                            val valor = valorTexto.replace(",", ".").toDoubleOrNull() ?: 0.0
                            if (produtoTexto.isNotBlank() &&
                                valor > 0.0 &&
                                (compartilhada || pessoaSelecionada != null)
                            ) {
                                onAdicionarDespesa(
                                    produtoTexto,
                                    valor,
                                    compartilhada,
                                    pessoaSelecionada?.id
                                )
                                // Limpa os campos após adicionar
                                produtoTexto = ""
                                valorTexto = ""
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.btn_add_expense))
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp))

                    // Título da lista de despesas já lançadas na mesa
                    Text(
                        text = stringResource(R.string.expenses_list_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // --- BLOCO 2: Cards de cada despesa lançada na mesa ---
            items(despesasNaMesa, key = { it.id }) { despesa ->
                val pagadorNome = if (despesa.compartilhada) {
                    stringResource(R.string.shared_label)
                } else {
                    pessoasNaMesa.find { it.id == despesa.pessoaId }?.nome ?: "-"
                }

                Card(modifier = Modifier.fillMaxWidth()) {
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
                        // Botão de lixeira para excluir a despesa lançada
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
}