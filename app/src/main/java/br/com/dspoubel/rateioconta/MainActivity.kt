package br.com.dspoubel.rateioconta

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import br.com.dspoubel.rateioconta.ui.navigation.AppNavigation

/**
 * Ponto de entrada principal (Activity única) do aplicativo Android.
 * Gerencia o ciclo de vida inicial da tela e carrega a interface em Jetpack Compose.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Habilita a exibição de ponta a ponta (atrás da barra de status e barra de navegação)
        enableEdgeToEdge()
        setContent {
            // Aplica o tema padrão Material 3 em toda a árvore de componentes
            MaterialTheme {
                // Contêiner base que aplica a cor de fundo padrão do tema
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    // Inicia o grafo de navegação com todas as telas do aplicativo
                    AppNavigation()
                }
            }
        }
    }
}