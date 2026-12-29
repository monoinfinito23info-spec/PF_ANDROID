package com.monoinfinito.precofacil.feature.legislacao

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun LegislacaoScreen(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Regras e Referências", style = MaterialTheme.typography.headlineMedium)
        Card { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Critérios de integridade do cálculo", style = MaterialTheme.typography.titleMedium)
            Text("• Valores numéricos devem ser finitos (sem NaN ou infinito).")
            Text("• A margem aplicada deve situar-se estritamente abaixo de 100%.")
            Text("• A exportação PDF exige linhas persistidas no repositório local.")
        }}
        Card { Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("Identificação documental", style = MaterialTheme.typography.titleMedium)
            Text("• Inclua sempre designação da entidade, NIF válido e contactos na folha.")
            Text("• Confirme câmbio e frete antes de arquivar o lote.")
        }}
    }
}
