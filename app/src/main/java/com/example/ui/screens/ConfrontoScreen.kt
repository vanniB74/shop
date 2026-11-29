package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ChainComparisonResult
import com.example.data.model.MatchStatus
import com.example.data.model.PendingBrandPrompt
import com.example.ui.components.GroceryBagIllustration
import com.example.ui.components.PageHeader
import com.example.ui.theme.BorderSage
import com.example.ui.theme.ForestPrimary
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.MintBorder
import com.example.ui.theme.MintContainer
import com.example.ui.theme.WarmSand
import com.example.ui.theme.WarmSandBorder
import com.example.ui.theme.WarmSandText
import com.example.ui.viewmodel.ComparisonSnapshot

@Composable
fun ConfrontoScreen(
    snapshot: ComparisonSnapshot,
    activeItemsCount: Int,
    radiusKm: Long,
    onSelectRadius: (Long) -> Unit,
    onBackToLista: () -> Unit,
    onBrandDecision: (PendingBrandPrompt, Boolean) -> Unit,
    onLoadLocalFlyers: () -> Unit,
    onClearLocalFlyers: () -> Unit,
    getLocalFlyerUrl: (String, String) -> String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            PageHeader(
                title = "Confronta spesa",
                subtitle = "Tutto quello che serve per una spesa più consapevole.",
                radiusKm = radiusKm,
                onSelectRadius = onSelectRadius
            )
        }

        if (activeItemsCount == 0 || snapshot.activeOffersCount == 0) {
            item {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, BorderSage),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    color = WarmSand,
                                    border = BorderStroke(1.dp, WarmSandBorder),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = if (snapshot.activeOffersCount == 0) {
                                            "Anteprima interfaccia · fonti non collegate"
                                        } else {
                                            "Prototipo Bari · lista pronta"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = WarmSandText,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }

                                Text(
                                    text = "La convenienza comincia dalla tua lista.",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold
                                )

                                Text(
                                    text = if (activeItemsCount == 0) {
                                        "Hai 0 prodotti in lista. Quando saranno disponibili volantini validi, potrai confrontare costo della spesa, copertura e carburante. Senza dati verificati, non mostriamo una classifica."
                                    } else {
                                        "Hai $activeItemsCount prodotti in lista. Puoi caricare i volantini locali del prototipo di Bari per vedere subito il confronto reale con carburante A/R."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    if (activeItemsCount == 0) {
                                        Button(
                                            onClick = onBackToLista,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("back_to_my_list_button")
                                        ) {
                                            Text("Torna alla mia lista")
                                            Spacer(Modifier.width(8.dp))
                                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                                        }
                                    } else {
                                        Button(
                                            onClick = onLoadLocalFlyers,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("load_demo_from_confronto_button")
                                        ) {
                                            Text("Confronta con volantini Bari")
                                            Spacer(Modifier.width(8.dp))
                                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.width(12.dp))
                            GroceryBagIllustration()
                        }

                        HorizontalDivider(color = BorderSage)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            EmptyMetricBox(title = "Costo spesa", modifier = Modifier.weight(1f))
                            EmptyMetricBox(title = "Copertura lista", modifier = Modifier.weight(1f))
                            EmptyMetricBox(title = "Carburante A/R", modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        } else {
            item {
                Surface(
                    color = MintContainer,
                    border = BorderStroke(1.dp, MintBorder),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Confronto attivo · Bari (${snapshot.referenceDate})",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "$activeItemsCount prodotti in lista · ${snapshot.activeOffersCount} offerte di volantino confrontate",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (snapshot.hasLocalFlyersLoaded) {
                            OutlinedButton(
                                onClick = onClearLocalFlyers,
                                border = BorderStroke(1.dp, MintBorder)
                            ) {
                                Text("Ripristina")
                            }
                        }
                    }
                }
            }

            if (snapshot.prompts.isNotEmpty()) {
                item {
                    Surface(
                        color = WarmSand,
                        border = BorderStroke(1.dp, WarmSandBorder),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.SwapHoriz, contentDescription = null, tint = ForestPrimary)
                                Text(
                                    text = "Conferma marche e sostituzioni",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "Nessuna sostituzione viene aggiunta al totale senza la tua approvazione esplicita.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            snapshot.prompts.take(5).forEach { prompt ->
                                Surface(
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, BorderSage),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = if (prompt.isSubstitution) {
                                                    "Sostituzione per ${prompt.productName}"
                                                } else {
                                                    "Scelta marca per ${prompt.productName}"
                                                },
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                            Text(
                                                text = if (prompt.isSubstitution) {
                                                    "${prompt.chainName}: manca ${prompt.preferredBrand}. Approvi ${prompt.offer.brand} a ${"%.2f".format(prompt.offer.price)} €?"
                                                } else {
                                                    "${prompt.chainName}: ${prompt.offer.brand} (${prompt.offer.format}) a ${"%.2f".format(prompt.offer.price)} €"
                                                },
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Button(
                                                onClick = { onBrandDecision(prompt, true) },
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                modifier = Modifier.testTag("approve_brand_${prompt.chainSlug}")
                                            ) {
                                                Icon(Icons.Default.Check, contentDescription = "Sì", modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Sì")
                                            }
                                            OutlinedButton(
                                                onClick = { onBrandDecision(prompt, false) },
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                            ) {
                                                Icon(Icons.Default.Close, contentDescription = "No", modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("No")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            itemsIndexed(snapshot.results) { index, storeResult ->
                StoreComparisonCard(
                    rank = index + 1,
                    result = storeResult,
                    isBestMatch = index == 0 && !storeResult.flyerExpired && !storeResult.outOfRadius && storeResult.totalItemsCount > 0,
                    onOpenFlyer = {
                        val url = getLocalFlyerUrl("Bari", storeResult.chainSlug)
                        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                    }
                )
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun EmptyMetricBox(title: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
        border = BorderStroke(1.dp, BorderSage),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "—",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Dati non disponibili",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StoreComparisonCard(
    rank: Int,
    result: ChainComparisonResult,
    isBestMatch: Boolean,
    onOpenFlyer: () -> Unit
) {
    var expanded by remember { mutableStateOf(isBestMatch) }

    Surface(
        color = if (isBestMatch) MintContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (isBestMatch) MintBorder else BorderSage),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded }
            .testTag("store_rank_card_${result.chainSlug}")
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isBestMatch) {
                            Icon(
                                Icons.Default.EmojiEvents,
                                contentDescription = "Scelta migliore",
                                tint = ForestPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "SCELTA MIGLIORE #$rank",
                                style = MaterialTheme.typography.labelSmall,
                                color = ForestPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        } else if (result.flyerExpired) {
                            Icon(
                                Icons.Default.WarningAmber,
                                contentDescription = "Volantino scaduto",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "VOLANTINO SCADUTO",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error,
                                fontWeight = FontWeight.Bold
                            )
                        } else {
                            Text(
                                text = "#$rank · ${result.formato}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(result.chainName, style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "${result.storeArea} · ${result.distanceKm} km (${result.roundTripKm} km A/R, ~${result.travelMinutes} min)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (!result.flyerExpired) {
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "${"%.2f".format(result.realTotalCost)} €",
                            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = ForestPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Totale reale",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (result.flyerExpired) {
                Text(
                    text = result.statusNote,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.error
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Copertura lista: ${result.matchedCount}/${result.totalItemsCount} (${result.coveragePercent}%)",
                            style = MaterialTheme.typography.labelLarge
                        )
                        Text(
                            text = result.flyerValidRange,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LinearProgressIndicator(
                        progress = { result.coveragePercent / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    MetricPill(label = "Volantino", value = "${"%.2f".format(result.groceryCost)} €")
                    MetricPill(label = "Stima fuori volantino", value = "${"%.2f".format(result.planBEstimatedCost)} €")
                    MetricPill(label = "Carburante A/R", value = "${"%.2f".format(result.fuelCost)} €")
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = "Dettaglio voci"
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = if (expanded) "Nascondi dettaglio" else "Mostra dettaglio (${result.breakdowns.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = ForestPrimary
                        )
                    }

                    OutlinedButton(onClick = onOpenFlyer, border = BorderStroke(1.dp, BorderSage)) {
                        Text("Vedi volantino")
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    }
                }

                AnimatedVisibility(visible = expanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        HorizontalDivider(color = BorderSage)
                        result.breakdowns.forEach { b ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${b.item.quantity.toInt()}× ${b.item.productName}",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = b.statusLabel,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = when (b.status) {
                                            MatchStatus.NEEDS_SUBSTITUTION_APPROVAL -> MaterialTheme.colorScheme.error
                                            MatchStatus.UNCOVERED_PLAN_B -> MaterialTheme.colorScheme.onSurfaceVariant
                                            else -> ForestPrimary
                                        }
                                    )
                                    b.selectedOffer?.let { off ->
                                        Text(
                                            text = "Confronto unitario: ${"%.2f".format(off.unitPrice)} €/${off.unit} · Pag. ${off.pageNumber}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    text = if (b.isEstimatedPlanB) {
                                        "~${"%.2f".format(b.lineCost)} €"
                                    } else {
                                        "${"%.2f".format(b.lineCost)} €"
                                    },
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                    color = if (b.isEstimatedPlanB) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricPill(label: String, value: String) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant,
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                value,
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                fontWeight = FontWeight.Bold
            )
        }
    }
}
