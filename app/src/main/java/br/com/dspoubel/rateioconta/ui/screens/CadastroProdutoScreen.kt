package br.com.dspoubel.rateioconta.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import br.com.dspoubel.rateioconta.R
import br.com.dspoubel.rateioconta.data.local.ProdutoEntity
import java.text.NumberFormat
import java.util.Locale

/**
 * Tela de Cadastro e Edição de Produtos no catálogo global (SQLite).
 * Permite:
 * 1. Cadastrar novos produtos com nome e preço padrão;
 * 2. Editar produtos existentes tocando no ícone de lápis;
 * 3. Excluir produtos tocando no ícone de lixeira.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CadastroProdutoScreen(
    produtos: List<ProdutoEntity>,
    onCadastrarProduto: (String, Double) -> Unit,
    onAtualizarProduto: (ProdutoEntity, String, Double) -> Unit,
    onRemoverProduto: (ProdutoEntity) -> Unit,
    onVoltar: () -> Unit
) {
    // Gerenciador de foco para fechar o teclado virtual após salvar ou cancelar
    val focusManager = LocalFocusManager.current

    // Estados dos campos de texto do formulário
    var nomeProduto by remember { mutableStateOf("") }
    var precoTexto by remember { mutableStateOf("") }

    // Guarda o produto que está sendo editado no momento (null = modo de novo cadastro)
    var produtoEmEdicao by remember { mutableStateOf<ProdutoEntity?>(null) }

    // Formatador monetário adaptado à localidade do aparelho
    val currencyFormat = remember { NumberFormat.getCurrencyInstance(Locale.getDefault()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    // Altera o título da barra superior caso esteja editando um produto
                    Text(
                        text = if (produtoEmEdicao != null) {
                            stringResource(R.string.edit_product)
                        } else {
                            stringResource(R.string.menu_register_products)
                        }
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onVoltar) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
            )
        }
    ) { padding ->
        // LazyColumn única para rolar o formulário e a lista juntos sem cortes
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // --- BLOCO 1: Formulário de Cadastro / Edição ---
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    // Campo 1: Nome do Produto
                    Text(
                        text = stringResource(R.string.label_product_name),
                        style = MaterialTheme.typography.labelLarge
                    )
                    OutlinedTextField(
                        value = nomeProduto,
                        onValueChange = { nomeProduto = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text(stringResource(R.string.hint_product_name)) },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences
                        ),
                        singleLine = true
                    )

                    // Campo 2: Preço Padrão
                    Text(
                        text = stringResource(R.string.label_product_price),
                        style = MaterialTheme.typography.labelLarge
                    )
                    OutlinedTextField(
                        value = precoTexto,
                        onValueChange = { precoTexto = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text(stringResource(R.string.hint_amount)) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )

                    // Botões de Ação (Cadastrar ou Salvar Alterações + Cancelar)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Se estiver editando, exibe o botão "Cancelar" ao lado
                        if (produtoEmEdicao != null) {
                            OutlinedButton(
                                onClick = {
                                    focusManager.clearFocus()
                                    produtoEmEdicao = null
                                    nomeProduto = ""
                                    precoTexto = ""
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(stringResource(R.string.btn_cancel))
                            }
                        }

                        // Botão principal: salva a edição ou cria um novo registro
                        Button(
                            onClick = {
                                if (nomeProduto.isNotBlank()) {
                                    focusManager.clearFocus()
                                    val preco = precoTexto.replace(",", ".").toDoubleOrNull() ?: 0.0
                                    val alvoEdicao = produtoEmEdicao

                                    if (alvoEdicao != null) {
                                        // Atualiza o produto existente no SQLite
                                        onAtualizarProduto(alvoEdicao, nomeProduto, preco)
                                        produtoEmEdicao = null
                                    } else {
                                        // Cadastra um novo produto no SQLite
                                        onCadastrarProduto(nomeProduto, preco)
                                    }

                                    // Limpa os campos após confirmar
                                    nomeProduto = ""
                                    precoTexto = ""
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = if (produtoEmEdicao != null) {
                                    stringResource(R.string.btn_save_changes)
                                } else {
                                    stringResource(R.string.btn_register)
                                }
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                    Text(
                        text = stringResource(R.string.registered_products_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // --- BLOCO 2: Lista de Produtos Cadastrados ---
            if (produtos.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.empty_products),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(produtos, key = { it.id }) { produto ->
                    // Destaca visualmente o card caso ele esteja selecionado para edição
                    val estaSendoEditado = produtoEmEdicao?.id == produto.id

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = if (estaSendoEditado) {
                            CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer
                            )
                        } else {
                            CardDefaults.cardColors()
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(horizontal = 16.dp, vertical = 10.dp)
                                .fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Fastfood,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = produto.nome,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    if (produto.valorPadrao > 0.0) {
                                        Text(
                                            text = currencyFormat.format(produto.valorPadrao),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            // Botões de ação do item: Editar (lápis) e Excluir (lixeira)
                            Row {
                                IconButton(
                                    onClick = {
                                        // Carrega os dados do produto no formulário superior para edição
                                        produtoEmEdicao = produto
                                        nomeProduto = produto.nome
                                        precoTexto = if (produto.valorPadrao > 0.0) {
                                            String.format(Locale.US, "%.2f", produto.valorPadrao)
                                        } else {
                                            ""
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = stringResource(R.string.edit_product),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }

                                IconButton(
                                    onClick = {
                                        // Se o item excluído estava em edição, cancela a edição
                                        if (produtoEmEdicao?.id == produto.id) {
                                            produtoEmEdicao = null
                                            nomeProduto = ""
                                            precoTexto = ""
                                        }
                                        onRemoverProduto(produto)
                                    }
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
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
    }
}