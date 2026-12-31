package com.monoinfinito.precofacil.feature.legislacao

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

private data class LegalPdfDoc(
    val title: String,
    val subtitle: String,
    val assetPath: String
)

@Composable
fun LegislacaoScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current

    val documents = listOf(
        LegalPdfDoc(
            title = "Decreto Presidencial n.º 206/11 — Sistema Nacional de Preços",
            subtitle = "Bases Gerais: regimes de preços fixados, vigiados e livres.",
            assetPath = "legislacao/01_Decreto_Presidencial_206_11_Regime_Geral_Precos.pdf"
        ),
        LegalPdfDoc(
            title = "Decreto Executivo n.º 77/16, de 25 de Fevereiro",
            subtitle = "Procedimentos de formação, cálculo, registo e fiscalização dos preços.",
            assetPath = "legislacao/02_Decreto_Executivo_77_16_Regras_Formacao_Precos.pdf"
        ),
        LegalPdfDoc(
            title = "Decreto Executivo n.º 256/20, de 30 de Outubro",
            subtitle = "Lista de bens e serviços nos regimes de preços fixados e vigiados.",
            assetPath = "legislacao/03_Decreto_Executivo_256_20_Bens_Precos_Vigiados.pdf"
        )
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(6.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 210.dp, max = 320.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "REGIMES DE PREÇOS EM ANGOLA",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = "Enquadramento informativo baseado nos diplomas indicados. A lista de bens e os limites aplicáveis podem ser actualizados; confirme sempre a publicação oficial em vigor.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    SummaryBlock(
                        heading = "Sistema Nacional de Preços — Decreto Presidencial n.º 206/11",
                        body = "Organiza a formação dos preços e tarifas, promovendo transparência, equilíbrio do mercado e defesa do consumidor. Os agentes económicos devem conservar registos, memória de cálculo e apresentar documentação de suporte quando solicitados."
                    )
                    SummaryBlock(
                        heading = "Regime de Preços Fixados",
                        body = "Aplica-se aos bens e serviços estratégicos (ex.: água canalizada, LPG, petróleo iluminante e transporte público colectivo urbano). Funciona como limite máximo; podem ser praticados preços inferiores."
                    )
                    SummaryBlock(
                        heading = "Regime de Preços Vigiados — Decreto Executivo n.º 77/16 e 256/20",
                        body = "Abrange bens essenciais (açúcar, arroz, carne, peixe, farinha, feijão, fuba, leite, massa, óleos, sabão em barra, sal, entre outros). O DE n.º 77/16 estabelece tecto de 20% para margem de comercialização em regime vigiado e arquivo obrigatório por 5 anos."
                    )
                    SummaryBlock(
                        heading = "Regime de Preços Livres",
                        body = "Aplica-se ao que não consta nas listas de fixados ou vigiados, mantendo obrigação de facturação, registo e afixação visível; multas e penalizações não entram como custo ordinário."
                    )
                }
            }
        }

        item {
            Text(
                text = "DOCUMENTOS PARA CONSULTA",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        items(documents, key = { it.assetPath }) { doc ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(4.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = doc.title,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = doc.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                    ) {
                        OutlinedButton(
                            onClick = { openAssetPdf(context, doc) },
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text("Abrir PDF", style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = { downloadAssetPdf(context, doc) },
                            shape = RoundedCornerShape(4.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            )
                        ) {
                            Text("Baixar PDF", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryBlock(heading: String, body: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = heading, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
        Text(text = body, style = MaterialTheme.typography.bodySmall)
    }
}

private fun openAssetPdf(context: Context, doc: LegalPdfDoc) {
    try {
        val outDir = File(context.cacheDir, "legislacao_pdf").apply { mkdirs() }
        val fileName = doc.assetPath.substringAfterLast('/')
        val outFile = File(outDir, fileName)
        context.assets.open(doc.assetPath).use { input ->
            FileOutputStream(outFile).use { output -> input.copyTo(output) }
        }
        val authority = "${context.packageName}.fileprovider"
        val uri = FileProvider.getUriForFile(context, authority, outFile)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Abrir ${doc.title}"))
    } catch (_: Exception) {
        Toast.makeText(context, "PDF não encontrado em assets/${doc.assetPath}.", Toast.LENGTH_SHORT).show()
    }
}

private fun downloadAssetPdf(context: Context, doc: LegalPdfDoc) {
    val fileName = doc.assetPath.substringAfterLast('/')
    val subDir = "Download/PrecoFacil/Legislacao"
    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                put(MediaStore.Downloads.RELATIVE_PATH, "Download/PrecoFacil/Legislacao")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("Falha ao criar registo em Downloads")
            context.assets.open(doc.assetPath).use { input ->
                resolver.openOutputStream(uri)?.use { output -> input.copyTo(output) }
                    ?: throw IllegalStateException("Sem fluxo de escrita")
            }
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            Toast.makeText(context, "Guardado em $subDir/$fileName", Toast.LENGTH_LONG).show()
        } else {
            @Suppress("DEPRECATION")
            val downloadsDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
            val targetDir = File(downloadsDir, "PrecoFacil/Legislacao").apply { mkdirs() }
            val outFile = File(targetDir, fileName)
            context.assets.open(doc.assetPath).use { input ->
                FileOutputStream(outFile).use { output -> input.copyTo(output) }
            }
            Toast.makeText(context, "Guardado em ${outFile.absolutePath}", Toast.LENGTH_LONG).show()
        }
    } catch (_: Exception) {
        Toast.makeText(context, "Não foi possível baixar $fileName.", Toast.LENGTH_SHORT).show()
    }
}
