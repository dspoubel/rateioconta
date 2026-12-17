package br.com.dspoubel.rateioconta.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import br.com.dspoubel.rateioconta.R

/**
 * Menu Principal da mesa selecionada.
 * Dá acesso a:
 * - Cadastro de Pessoas
 * - Cadastro de Produtos
 * - Lançar Despesas
 * - Ratear Conta
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MenuMesaScreen(
    nomeMesa: String,
    onVoltar: () -> Unit,
    onNavigateCadastroPessoas: () -> Unit,
    onNavigateCadastroProdutos: () -> Unit,
    onNavigateLancarDespesas: () -> Unit,
    onNavigateRatearConta: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(nomeMesa) },
                navigationIcon = {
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
                .padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Cadastro de Pessoas
            MenuOptionButton(
                text = stringResource(R.string.menu_register_people),
                icon = { Icon(Icons.Default.PersonAdd, contentDescription = null) },
                onClick = onNavigateCadastroPessoas
            )
            // 2. Cadastro de Produtos (Nova opção)
            MenuOptionButton(
                text = stringResource(R.string.menu_register_products),
                icon = { Icon(Icons.Default.Fastfood, contentDescription = null) },
                onClick = onNavigateCadastroProdutos
            )
            // 3. Lançar Despesas
            MenuOptionButton(
                text = stringResource(R.string.menu_add_expense),
                icon = { Icon(Icons.Default.ReceiptLong, contentDescription = null) },
                onClick = onNavigateLancarDespesas
            )
            // 4. Ratear Conta
            MenuOptionButton(
                text = stringResource(R.string.menu_split_bill),
                icon = { Icon(Icons.Default.Calculate, contentDescription = null) },
                onClick = onNavigateRatearConta
            )
        }
    }
}

@Composable
private fun MenuOptionButton(
    text: String,
    icon: @Composable () -> Unit,
    onClick: () -> Unit
) {
    ElevatedButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(68.dp),
        shape = MaterialTheme.shapes.medium
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Start
        ) {
            icon()
            Spacer(Modifier.width(16.dp))
            Text(text = text, style = MaterialTheme.typography.titleMedium)
        }
    }
}