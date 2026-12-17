package br.com.dspoubel.rateioconta.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.com.dspoubel.rateioconta.R
import br.com.dspoubel.rateioconta.data.local.DespesaEntity
import br.com.dspoubel.rateioconta.data.local.PessoaParaRatearEntity
import br.com.dspoubel.rateioconta.data.local.TodasAsPessoasEntity

/**
 * Tela de Cadastro de Pessoas na mesa.
 * Inclui:
 * 1. Campo com Autocomplete baseado no histórico global ('todasAsPessoas');
 * 2. Bloqueio de exclusão caso a pessoa possua despesas individuais lançadas na mesa;
 * 3. Confirmação simples caso a pessoa não possua despesas individuais.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CadastroPessoaScreen(
    nomeMesa: String,
    todasAsPessoas: List<TodasAsPessoasEntity>,
    pessoasNaMesa: List<PessoaParaRatearEntity>,
    despesasNaMesa: List<DespesaEntity>, // Lista de despesas da mesa usada para validar vínculos antes de excluir
    onCadastrar: (String) -> Unit,
    onRemover: (PessoaParaRatearEntity) -> Unit,
    onVoltar: () -> Unit
) {
    // Texto digitado no campo Nome
    var nomeInput by remember { mutableStateOf("") }
    // Controla se a lista suspensa de sugestões do Autocomplete está aberta
    var expanded by remember { mutableStateOf(false) }

    // Guarda a pessoa clicada na lixeira (enquanto != null, exibe o AlertDialog correspondente)
    var pessoaParaExcluir by remember { mutableStateOf<PessoaParaRatearEntity?>(null) }

    // Filtra dinamicamente os nomes do histórico global conforme o usuário digita
    val sugestoes = remember(nomeInput, todasAsPessoas) {
        if (nomeInput.isBlank()) emptyList()
        else todasAsPessoas.filter {
            it.nome.contains(nomeInput, ignoreCase = true) &&
                    !it.nome.equals(nomeInput.trim(), ignoreCase = true)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("${stringResource(R.string.menu_register_people)} - $nomeMesa") },
                navigationIcon = {
                    // Botão de voltar para o menu principal da mesa
                    IconButton(onClick = onVoltar) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = stringResource(R.string.label_name),
                style = MaterialTheme.typography.labelLarge
            )

            // Campo de texto acoplado ao dropdown de sugestões (Autocomplete)
            ExposedDropdownMenuBox(
                expanded = expanded && sugestoes.isNotEmpty(),
                onExpandedChange = { expanded = it }
            ) {
                OutlinedTextField(
                    value = nomeInput,
                    onValueChange = {
                        nomeInput = it
                        expanded = true
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryEditable),
                    placeholder = { Text(stringResource(R.string.hint_person_name)) },
                    singleLine = true
                )

                // Lista suspensa exibindo os nomes sugeridos
                ExposedDropdownMenu(
                    expanded = expanded && sugestoes.isNotEmpty(),
                    onDismissRequest = { expanded = false }
                ) {
                    sugestoes.forEach { sugestao ->
                        DropdownMenuItem(
                            text = { Text(sugestao.nome) },
                            onClick = {
                                nomeInput = sugestao.nome
                                expanded = false
                            }
                        )
                    }
                }
            }

            // Botão Cadastrar: insere o cliente na mesa e no histórico global
            Button(
                onClick = {
                    if (nomeInput.isNotBlank()) {
                        onCadastrar(nomeInput)
                        nomeInput = ""
                        expanded = false
                    }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.btn_register))
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            Text(
                text = stringResource(R.string.people_at_table),
                style = MaterialTheme.typography.titleMedium
            )

            // Lista rolável com as pessoas cadastradas nesta mesa
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(pessoasNaMesa, key = { it.id }) { pessoa ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                                .fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(pessoa.nome, style = MaterialTheme.typography.bodyLarge)

                            // Ao tocar na lixeira, armazena a pessoa para disparar a validação
                            IconButton(onClick = { pessoaParaExcluir = pessoa }) {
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

        // Modal de validação/confirmação acionado ao clicar na lixeira de uma pessoa
        pessoaParaExcluir?.let { pessoa ->
            // Conta quantas despesas individuais (compartilhada == false) pertencem a esta pessoa
            val qtdDespesasIndividuais = remember(pessoa, despesasNaMesa) {
                despesasNaMesa.count { !it.compartilhada && it.pessoaId == pessoa.id }
            }

            if (qtdDespesasIndividuais > 0) {
                // CASO 1: BLOQUEIO TOTAL (pessoa possui despesas individuais vinculadas)
                // Exibe apenas o aviso explicativo e o botão "OK" (sem chamar onRemover)
                AlertDialog(
                    onDismissRequest = { pessoaParaExcluir = null },
                    title = { Text(stringResource(R.string.confirm_delete_person_title)) },
                    text = {
                        Text(
                            text = stringResource(
                                R.string.confirm_delete_person_blocked,
                                pessoa.nome,
                                qtdDespesasIndividuais
                            )
                        )
                    },
                    confirmButton = {
                        Button(onClick = { pessoaParaExcluir = null }) {
                            Text(stringResource(R.string.btn_ok))
                        }
                    }
                )
            } else {
                // CASO 2: EXCLUSÃO PERMITIDA (pessoa não possui despesas individuais)
                // Exibe diálogo padrão com botões "Remover" e "Cancelar"
                AlertDialog(
                    onDismissRequest = { pessoaParaExcluir = null },
                    title = { Text(stringResource(R.string.confirm_delete_person_title)) },
                    text = {
                        Text(
                            text = stringResource(
                                R.string.confirm_delete_person_simple,
                                pessoa.nome
                            )
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                onRemover(pessoa)
                                pessoaParaExcluir = null
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error
                            )
                        ) {
                            Text(stringResource(R.string.btn_remove))
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { pessoaParaExcluir = null }) {
                            Text(stringResource(R.string.btn_cancel))
                        }
                    }
                )
            }
        }
    }
}