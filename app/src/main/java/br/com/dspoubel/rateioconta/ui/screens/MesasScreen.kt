package br.com.dspoubel.rateioconta.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.TableRestaurant
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.com.dspoubel.rateioconta.R
import br.com.dspoubel.rateioconta.data.local.MesaEntity

/**
 * Tela inicial do aplicativo que lista todas as mesas cadastradas
 * e permite criar ou excluir mesas.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MesasScreen(
    mesas: List<MesaEntity>,
    onCriarMesa: (String) -> Unit,
    onDeletarMesa: (MesaEntity) -> Unit,
    onAbrirMesa: (MesaEntity) -> Unit
) {
    // Controla a exibição da caixa de diálogo para criar uma nova mesa
    var showDialog by remember { mutableStateOf(false) }
    // Armazena o texto digitado no campo de nome da nova mesa
    var nomeMesa by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            // Barra superior com título internacionalizado
            TopAppBar(title = { Text(stringResource(R.string.title_tables)) })
        },
        floatingActionButton = {
            // Botão flutuante (+) para adicionar uma nova mesa
            FloatingActionButton(onClick = { showDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.new_table))
            }
        }
    ) { padding ->
        if (mesas.isEmpty()) {
            // Exibe mensagem orientativa caso nenhuma mesa tenha sido cadastrada ainda
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.empty_tables),
                    style = MaterialTheme.typography.bodyLarge
                )
            }
        } else {
            // Lista rolável eficiente (recicla itens fora da tela) com as mesas cadastradas
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(mesas, key = { it.id }) { mesa ->
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            // Ao tocar no card, abre o menu principal daquela mesa
                            .clickable { onAbrirMesa(mesa) }
                    ) {
                        Row(
                            modifier = Modifier
                                .padding(16.dp)
                                .fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.TableRestaurant, contentDescription = null)
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = mesa.nome,
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            // Botão de lixeira para excluir a mesa
                            IconButton(onClick = { onDeletarMesa(mesa) }) {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = stringResource(R.string.delete_table),
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }

        // Modal (AlertDialog) para digitar o nome da nova mesa
        if (showDialog) {
            AlertDialog(
                onDismissRequest = { showDialog = false },
                title = { Text(stringResource(R.string.new_table)) },
                text = {
                    OutlinedTextField(
                        value = nomeMesa,
                        onValueChange = { nomeMesa = it },
                        label = { Text(stringResource(R.string.table_name_hint)) },
                        singleLine = true
                    )
                },
                confirmButton = {
                    Button(onClick = {
                        if (nomeMesa.isNotBlank()) {
                            onCriarMesa(nomeMesa)
                            nomeMesa = ""
                            showDialog = false
                        }
                    }) {
                        Text(stringResource(R.string.btn_create))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDialog = false }) {
                        Text(stringResource(R.string.btn_cancel))
                    }
                }
            )
        }
    }
}