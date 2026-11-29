package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.FlyerSourceRecord
import com.example.data.model.GdoStoreRecord
import com.example.ui.components.PageHeader
import com.example.ui.theme.BorderSage
import com.example.ui.theme.ForestPrimary
import com.example.ui.theme.WarmSand
import com.example.ui.theme.WarmSandBorder

@Composable
fun GdoItaliaScreen(
    stores: List<GdoStoreRecord>,
    sources: List<FlyerSourceRecord>,
    radiusKm: Long,
    onSelectRadius: (Long) -> Unit,
    getLocalFlyerUrl: (String, String) -> String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }
    var selectedRegion by remember { mutableStateOf("Puglia") }
    var selectedFormat by remember { mutableStateOf("Tutti") }

    val regions = remember(stores) {
        listOf("Tutte") + stores.map { it.regione }.distinct().sorted()
    }
    val formats = listOf("Tutti", "Supermercato", "Ipermercato", "Discount", "Hard Discount")

    val sourceMap = remember(sources) {
        sources.associateBy { it.slugInsegna }
    }

    val filteredStores = remember(stores, query, selectedRegion, selectedFormat) {
        stores.filter { s ->
            (selectedRegion == "Tutte" || s.regione == selectedRegion) &&
                (selectedFormat == "Tutti" || s.formato == selectedFormat) &&
                (query.isBlank() ||
                    s.insegna.contains(query, ignoreCase = true) ||
                    s.citta.contains(query, ignoreCase = true) ||
                    s.gruppo.contains(query, ignoreCase = true) ||
                    s.provincia.contains(query, ignoreCase = true))
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            PageHeader(
                title = "Volantini",
                subtitle = "Sfoglia i volantini e i punti vendita della GDO a Bari e in tutta Italia.",
                radiusKm = radiusKm,
                onSelectRadius = onSelectRadius
            )
        }

        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, BorderSage),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "${stores.size} punti territoriali · ${sources.size} portali ufficiali censiti",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                        placeholder = { Text("Cerca città, insegna o provincia (es. Bari, Conad)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ForestPrimary,
                            unfocusedBorderColor = BorderSage
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("gdo_search_input")
                    )

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(formats) { fmt ->
                            FilterChip(
                                selected = selectedFormat == fmt,
                                onClick = { selectedFormat = fmt },
                                label = { Text(fmt) }
                            )
                        }
                    }

                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(regions) { reg ->
                            FilterChip(
                                selected = selectedRegion == reg,
                                onClick = { selectedRegion = reg },
                                label = { Text(reg) }
                            )
                        }
                    }
                }
            }
        }

        items(filteredStores, key = { it.id }) { store ->
            val matchedSource = sourceMap[store.slugInsegna]
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, BorderSage),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Storefront, contentDescription = null, tint = ForestPrimary)
                            Column {
                                Text(store.insegna, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = "${store.gruppo} · ${store.formato}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Surface(
                            color = WarmSand,
                            border = BorderStroke(1.dp, WarmSandBorder),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(3.dp))
                                Text("${store.citta} (${store.provincia})", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    if (matchedSource != null && matchedSource.noteTecniche.isNotBlank()) {
                        Text(
                            text = matchedSource.noteTecniche,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                val url = getLocalFlyerUrl(store.citta, store.slugInsegna)
                                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Text("Volantino ${store.citta}")
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        }

                        if (matchedSource != null) {
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Intent.ACTION_VIEW, Uri.parse(matchedSource.urlVolantini))
                                        )
                                    }
                                },
                                border = BorderStroke(1.dp, BorderSage),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text("Sito ufficiale")
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}
