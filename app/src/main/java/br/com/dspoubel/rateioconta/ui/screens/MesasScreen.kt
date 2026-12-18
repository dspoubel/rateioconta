package br.com.dspoubel.rateioconta.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import br.com.dspoubel.rateioconta.R
import br.com.dspoubel.rateioconta.data.local.MesaEntity
import java.text.Normalizer
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.material.icons.filled.Info
import androidx.compose.ui.platform.LocalContext

/**
 * Remove acentos e converte para minúsculas para permitir busca insensível a acentuação.
 */
private fun String.semAcento(): String =
    Normalizer.normalize(this, Normalizer.Form.NFD)
        .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
        .lowercase()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MesasScreen(
    mesas: List<MesaEntity>,
    onCriarMesa: (String) -> Unit,
    onAbrirMesa: (MesaEntity) -> Unit,
    onLimparMesa: (MesaEntity) -> Unit,
    onDeletarMesa: (MesaEntity) -> Unit
) {
    var mostrarDialogNovaMesa by remember { mutableStateOf(false) }
    var nomeNovaMesa by remember { mutableStateOf("") }
    var mesaSelecionadaParaAcao by remember { mutableStateOf<MesaEntity?>(null) }
    var busca by remember { mutableStateOf("") }

    val mesasFiltradas = remember(mesas, busca) {
        val termo = busca.trim().semAcento()
        if (termo.isEmpty()) {
            mesas
        } else {
            mesas.filter { it.nome.semAcento().contains(termo) }
        }
    }

    val context = LocalContext.current
    var mostrarDialogSobre by remember { mutableStateOf(false) }

    // Obtém a versão do app dinamicamente sem precisar de BuildConfig
    val appVersion = remember(context) {
        try {
            val packageInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                context.packageManager.getPackageInfo(
                    context.packageName,
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                context.packageManager.getPackageInfo(context.packageName, 0)
            }
            packageInfo.versionName ?: "1.0"
        } catch (e: Exception) {
            "1.0"
        }
    }

    fun confirmarCriacao() {
        val nome = nomeNovaMesa.trim()
        if (nome.isNotEmpty()) {
            onCriarMesa(nome)
            nomeNovaMesa = ""
            mostrarDialogNovaMesa = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.title_tables),
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    IconButton(onClick = { mostrarDialogSobre = true }) {
                        Icon(
                            imageVector = Icons.Default.Info,
                            contentDescription = stringResource(R.string.action_about)
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    nomeNovaMesa = ""
                    mostrarDialogNovaMesa = true
                }
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(R.string.new_table)
                )
            }
        }
    ) { padding ->
        if (mesas.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(R.string.empty_tables),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                OutlinedTextField(
                    value = busca,
                    onValueChange = { busca = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    placeholder = { Text(stringResource(R.string.search_tables_hint)) },
                    leadingIcon = {
                        Icon(imageVector = Icons.Default.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        if (busca.isNotEmpty()) {
                            IconButton(onClick = { busca = "" }) {
                                Icon(imageVector = Icons.Default.Close, contentDescription = null)
                            }
                        }
                    },
                    singleLine = true
                )

                if (mesasFiltradas.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.empty_search_results, busca.trim()),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(mesasFiltradas, key = { it.id }) { mesa ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onAbrirMesa(mesa) }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Restaurant,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = mesa.nome,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }

                                    IconButton(onClick = { mesaSelecionadaParaAcao = mesa }) {
                                        Icon(
                                            imageVector = Icons.Default.Delete,
                                            contentDescription = stringResource(R.string.delete_table),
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

    // Diálogo para criar nova mesa ou conta
    if (mostrarDialogNovaMesa) {
        AlertDialog(
            onDismissRequest = { mostrarDialogNovaMesa = false },
            title = { Text(stringResource(R.string.new_table)) },
            text = {
                OutlinedTextField(
                    value = nomeNovaMesa,
                    onValueChange = { nomeNovaMesa = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { Text(stringResource(R.string.table_name_hint)) },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { confirmarCriacao() }
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = { confirmarCriacao() },
                    enabled = nomeNovaMesa.isNotBlank()
                ) {
                    Text(stringResource(R.string.btn_create))
                }
            },
            dismissButton = {
                TextButton(onClick = { mostrarDialogNovaMesa = false }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        )
    }

    // Diálogo com opção de Limpar mesa/conta ou Excluir tudo
    mesaSelecionadaParaAcao?.let { mesa ->
        AlertDialog(
            onDismissRequest = { mesaSelecionadaParaAcao = null },
            title = {
                Text(stringResource(R.string.confirm_delete_table_title, mesa.nome))
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(stringResource(R.string.confirm_delete_table_message, mesa.nome))

                    Button(
                        onClick = {
                            onLimparMesa(mesa)
                            mesaSelecionadaParaAcao = null
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.btn_clear_table))
                    }

                    OutlinedButton(
                        onClick = {
                            onDeletarMesa(mesa)
                            mesaSelecionadaParaAcao = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Text(stringResource(R.string.btn_delete_table))
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { mesaSelecionadaParaAcao = null }) {
                    Text(stringResource(R.string.btn_cancel))
                }
            }
        )
    }

    // Diálogo "Sobre o app"
    if (mostrarDialogSobre) {
        AlertDialog(
            onDismissRequest = { mostrarDialogSobre = false },
            icon = {
                Icon(
                    imageVector = Icons.Default.Restaurant,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = stringResource(R.string.about_title),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(R.string.about_description),
                        style = MaterialTheme.typography.bodyMedium
                    )

                    HorizontalDivider(thickness = 0.6.dp)

                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(R.string.about_version, appVersion),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = stringResource(R.string.about_author, "Douglas Salmazo Poubel"),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { mostrarDialogSobre = false }) {
                    Text(stringResource(R.string.btn_close))
                }
            }
        )
    }
}