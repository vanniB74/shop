package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.InformazioniSullAppComponent
import com.example.ui.components.PageHeader
import com.example.ui.theme.BorderSage
import com.example.ui.theme.ForestPrimary

@Composable
fun ComeFunzionaScreen(
    radiusKm: Long,
    onSelectRadius: (Long) -> Unit,
    manifestJson: String,
    playTwaGuide: String,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            PageHeader(
                title = "Come funziona",
                subtitle = "Tutto quello che serve per una spesa più consapevole.",
                radiusKm = radiusKm,
                onSelectRadius = onSelectRadius
            )
        }

        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val threeCols = maxWidth >= 700.dp
                if (threeCols) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        StepCard(
                            stepLabel = "PASSO 01",
                            icon = Icons.AutoMirrored.Filled.FormatListBulleted,
                            title = "Scrivi la tua lista",
                            description = "Aggiungi i prodotti e indica le quantità. Puoi aggiornare la lista quando vuoi.",
                            modifier = Modifier.weight(1f)
                        )
                        StepCard(
                            stepLabel = "PASSO 02",
                            icon = Icons.Default.GridView,
                            title = "Confronta con chiarezza",
                            description = "Il confronto userà solo volantini validi e sostituzioni approvate da te.",
                            modifier = Modifier.weight(1f)
                        )
                        StepCard(
                            stepLabel = "PASSO 03",
                            icon = Icons.Default.Check,
                            title = "Scegli senza sorprese",
                            description = "Valuta sempre prezzo, copertura e costo del tragitto, non soltanto il totale.",
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        StepCard(
                            stepLabel = "PASSO 01",
                            icon = Icons.AutoMirrored.Filled.FormatListBulleted,
                            title = "Scrivi la tua lista",
                            description = "Aggiungi i prodotti e indica le quantità. Puoi aggiornare la lista quando vuoi.",
                            modifier = Modifier.fillMaxWidth()
                        )
                        StepCard(
                            stepLabel = "PASSO 02",
                            icon = Icons.Default.GridView,
                            title = "Confronta con chiarezza",
                            description = "Il confronto userà solo volantini validi e sostituzioni approvate da te.",
                            modifier = Modifier.fillMaxWidth()
                        )
                        StepCard(
                            stepLabel = "PASSO 03",
                            icon = Icons.Default.Check,
                            title = "Scegli senza sorprese",
                            description = "Valuta sempre prezzo, copertura e costo del tragitto, non soltanto il totale.",
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        // Sezione Informazioni sull'App con crediti Giovanni Burdi, email, copyright e asset Google Play
        item {
            InformazioniSullAppComponent(
                manifestJson = manifestJson,
                playTwaGuide = playTwaGuide
            )
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun StepCard(
    stepLabel: String,
    icon: ImageVector,
    title: String,
    description: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, BorderSage),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = stepLabel,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = ForestPrimary,
                modifier = Modifier.size(22.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
