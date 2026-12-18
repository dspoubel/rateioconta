package br.com.dspoubel.rateioconta.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import br.com.dspoubel.rateioconta.R
import br.com.dspoubel.rateioconta.data.local.ProdutoEntity
import java.text.Normalizer
import java.text.NumberFormat
import java.util.Locale

/**
 * Remove acentos e converte para minúsculas para permitir busca insensível a acentuação.
 */
private fun String.semAcento(): String =
    Normalizer.normalize(this, Normalizer.Form.NFD)
        .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
        .lowercase()

/**
 * Tela de Cadastro e Edição de Produtos no catálogo global.
 * - O campo de nome também atua como filtro em tempo real da lista (ignorando acentos);
 * - Formulário compacto (Valor + Adicionar lado a lado) para manter a lista visível;
 * - Recolhe o teclado automaticamente ao rolar a lista ou tocar em Adicionar.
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
    val focusManager = LocalFocusManager.current
    val listState = rememberLazyListState()
    val currencyFormat = remember { NumberFormat.getCurrencyInstance(Locale.getDefault()) }

    var nomeTexto by remember { mutableStateOf("") }
    var valorTexto by remember { mutableStateOf("") }
    var produtoParaEditar by remember { mutableStateOf<ProdutoEntity?>(null) }

    // Fecha o teclado automaticamente ao começar a rolar a lista
    LaunchedEffect(listState.isScrollInProgress) {
        if (listState.isScrollInProgress) {
            focusManager.clearFocus()
        }
    }

    val produtosFiltrados = remember(produtos, nomeTexto) {
        val termo = nomeTexto.trim().semAcento()
        if (termo.isEmpty()) {
            produtos
        } else {
            produtos.filter { it.nome.semAcento().contains(termo) }
        }
    }

    fun confirmarCadastro() {
        val nome = nomeTexto.trim()
        val valor = valorTexto.replace(",", ".").toDoubleOrNull() ?: 0.0
        if (nome.isNotEmpty()) {
            focusManager.clearFocus()
            onCadastrarProduto(nome, valor)
            nomeTexto = ""
            valorTexto = ""
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.menu_register_products)) },
                navigationIcon = {
                    IconButton(onClick = {
                        focusManager.clearFocus()
                        onVoltar()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // --- BLOCO 1: Formulário compacto (nome também filtra a lista abaixo) ---
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = nomeTexto,
                        onValueChange = { nomeTexto = it },
                        label = { Text(stringResource(R.string.label_product)) },
                        placeholder = { Text(stringResource(R.string.hint_product)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        trailingIcon = {
                            if (nomeTexto.isNotEmpty()) {
                                IconButton(onClick = { nomeTexto = "" }) {
                                    Icon(imageVector = Icons.Default.Close, contentDescription = null)
                                }
                            }
                        },
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            keyboardType = KeyboardType.Text,
                            imeAction = ImeAction.Next
                        )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = valorTexto,
                            onValueChange = { valorTexto = it },
                            label = { Text(stringResource(R.string.label_unit_price)) },
                            placeholder = { Text(stringResource(R.string.hint_amount)) },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Decimal,
                                imeAction = ImeAction.Done
                            ),
                            keyboardActions = KeyboardActions(
                                onDone = { confirmarCadastro() }
                            )
                        )

                        Button(
                            onClick = { confirmarCadastro() },
                            enabled = nomeTexto.isNotBlank(),
                            modifier = Modifier.height(56.dp)
                        ) {
                            Text(stringResource(R.string.btn_add))
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                }
            }

            // --- BLOCO 2: Estado vazio, aviso de novo produto ou lista filtrada ---
            if (produtos.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.empty_products),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else if (produtosFiltrados.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.hint_new_product_add, nomeTexto.trim()),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                items(produtosFiltrados, key = { it.id }) { produto ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                focusManager.clearFocus()
                                produtoParaEditar = produto
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = produto.nome,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (produto.valorPadrao > 0.0) {
                                    Text(
                                        text = currencyFormat.format(produto.valorPadrao),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }

                            IconButton(onClick = { onRemoverProduto(produto) }) {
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

    // --- Diálogo de edição de produto ---
    produtoParaEditar?.let { produto ->
        var editNome by remember(produto.id) { mutableStateOf(produto.nome) }
        var editValorTexto by remember(produto.id) {
            mutableStateOf(
                if (produto.valorPadrao > 0.0) {
                    String.format(Locale.US, "%.2f", produto.valorPadrao)
                } else {
                    ""
                }
            )
        }

        val editValor = editValorTexto.replace(",", ".").toDoubleOrNull() ?: 0.0

        AlertDialog(
            onDismissRequest = { produtoParaEditar = null },
            title = { Text(stringResource(R.string.menu_register_products)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editNome,
                        onValueChange = { editNome = it },
                        label = { Text(stringResource(R.string.label_product)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            keyboardType = KeyboardType.Text
                        )
                    )

                    OutlinedTextField(
                        value = editValorTexto,
                        onValueChange = { editValorTexto = it },
                        label = { Text(stringResource(R.string.label_unit_price)) },
                        placeholder = { Text(stringResource(R.string.hint_amount)) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onAtualizarProduto(produto, editNome.trim(), editValor)
                        produtoParaEditar = null
                    },
                    enabled = editNome.isNotBlank()
                ) {
                    Text(stringResource(R.string.btn_save_changes))
                }
            },
            dismissButton = {
                TextButton(onClick = { produtoParaEditar = null }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        )
    }
}