package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.data.model.UserProfile
import com.example.ui.auth.signOut
import com.example.ui.components.PageHeader
import com.example.ui.theme.BorderSage
import com.example.ui.theme.ForestPrimary
import com.example.ui.viewmodel.UiState

@Composable
fun ImpostazioniScreen(
    userDisplayName: String,
    userEmail: String?,
    userProfileState: UiState<UserProfile>,
    initialFuelType: String,
    onSelectRadius: (Long) -> Unit,
    onSaveSettings: (
        homeAddress: String,
        radiusKm: Long,
        fuelConsumption: Double,
        fuelPrice: Double,
        fuelType: String,
        planBEnabled: Boolean
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val loadedProfile = (userProfileState as? UiState.Success)?.data
    var homeAddress by remember { mutableStateOf("Bari, centro") }
    var radiusKm by remember { mutableLongStateOf(10L) }
    var consumptionText by remember { mutableStateOf("6,5") }
    var fuelType by remember { mutableStateOf(initialFuelType) }
    var fuelPriceText by remember { mutableStateOf("1,829") }
    var planBEnabled by remember { mutableStateOf(true) }

    LaunchedEffect(loadedProfile) {
        if (loadedProfile != null) {
            homeAddress = loadedProfile.homeAddress
            radiusKm = loadedProfile.radiusKm
            consumptionText = loadedProfile.fuelConsumptionLPer100Km.toString().replace('.', ',')
            fuelPriceText = loadedProfile.fuelPricePerLiter.toString().replace('.', ',')
            planBEnabled = loadedProfile.planBEnabled
        }
    }

    val radiusOptions = listOf(10L, 15L, 20L, 30L)
    val fuelTypes = listOf(
        "Benzina" to "1,829",
        "Diesel" to "1,749",
        "GPL" to "0,739",
        "Ibrida" to "1,829",
        "Elettrica" to "0,450"
    )

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            PageHeader(
                title = "Impostazioni",
                subtitle = "Tutto quello che serve per una spesa più consapevole.",
                radiusKm = radiusKm,
                onSelectRadius = { newRadius ->
                    radiusKm = newRadius
                    onSelectRadius(newRadius)
                }
            )
        }

        // Card "La spesa intorno a te" (fedele allo screenshot 4 Figma Make)
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, BorderSage),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "La spesa intorno a te",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Preferenze salvate sul tuo profilo.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (userProfileState is UiState.Loading) {
                        CircularProgressIndicator(modifier = Modifier.size(28.dp), color = ForestPrimary)
                    }

                    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                        val twoCols = maxWidth >= 520.dp
                        if (twoCols) {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    AddressField(
                                        value = homeAddress,
                                        onValueChange = { homeAddress = it },
                                        modifier = Modifier.weight(1f)
                                    )
                                    RadiusSelector(
                                        selectedRadius = radiusKm,
                                        options = radiusOptions,
                                        onSelect = { radiusKm = it },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    ConsumptionField(
                                        value = consumptionText,
                                        onValueChange = { consumptionText = it },
                                        modifier = Modifier.weight(1f)
                                    )
                                    FuelTypeSelector(
                                        selectedFuelType = fuelType,
                                        fuelTypes = fuelTypes,
                                        onSelect = { type, defaultPrice ->
                                            fuelType = type
                                            fuelPriceText = defaultPrice
                                        },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                AddressField(
                                    value = homeAddress,
                                    onValueChange = { homeAddress = it },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                RadiusSelector(
                                    selectedRadius = radiusKm,
                                    options = radiusOptions,
                                    onSelect = { radiusKm = it },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                ConsumptionField(
                                    value = consumptionText,
                                    onValueChange = { consumptionText = it },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                FuelTypeSelector(
                                    selectedFuelType = fuelType,
                                    fuelTypes = fuelTypes,
                                    onSelect = { type, defaultPrice ->
                                        fuelType = type
                                        fuelPriceText = defaultPrice
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = fuelPriceText,
                        onValueChange = { fuelPriceText = it },
                        label = { Text("Prezzo carburante (€/litro o €/kWh)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ForestPrimary,
                            unfocusedBorderColor = BorderSage
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("fuel_price_input")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Stima prodotti fuori volantino", style = MaterialTheme.typography.titleMedium)
                            Text(
                                text = "Mostra una stima separata per i prodotti non in offerta",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = planBEnabled,
                            onCheckedChange = { planBEnabled = it },
                            modifier = Modifier.testTag("plan_b_switch")
                        )
                    }

                    Text(
                        text = "Distanze e prezzo del carburante usano i valori indicati nelle tue preferenze finché non vengono collegate fonti esterne.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Button(
                        onClick = {
                            val parsedConsumption = consumptionText.replace(',', '.').toDoubleOrNull() ?: 6.5
                            val parsedFuel = fuelPriceText.replace(',', '.').toDoubleOrNull() ?: 1.829
                            onSaveSettings(
                                homeAddress,
                                radiusKm,
                                parsedConsumption,
                                parsedFuel,
                                fuelType,
                                planBEnabled
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("save_settings_button")
                    ) {
                        Text("Salva preferenze", modifier = Modifier.padding(horizontal = 12.dp))
                    }
                }
            }
        }

        // Card Account Google
        item {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, BorderSage),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.widthIn(max = 680.dp).fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountCircle,
                            contentDescription = "Account Google",
                            tint = ForestPrimary,
                            modifier = Modifier.size(40.dp)
                        )
                        Column {
                            Text(
                                text = userDisplayName.ifBlank { "Utente Carrello Giusto" },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = userEmail ?: "Accesso Google attivo",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    OutlinedButton(
                        onClick = { signOut(credentialManager, scope) },
                        border = BorderStroke(1.dp, BorderSage),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Esci")
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun AddressField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Indirizzo di partenza", style = MaterialTheme.typography.labelLarge)
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ForestPrimary,
                unfocusedBorderColor = BorderSage
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("home_address_input")
        )
    }
}

@Composable
private fun RadiusSelector(
    selectedRadius: Long,
    options: List<Long>,
    onSelect: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Raggio di ricerca (km)", style = MaterialTheme.typography.labelLarge)
        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = "$selectedRadius",
                onValueChange = {},
                readOnly = true,
                singleLine = true,
                trailingIcon = {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "Scegli raggio",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = BorderSage,
                    unfocusedBorderColor = BorderSage
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("radius_dropdown_field")
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clickable { expanded = true }
            )
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                options.forEach { r ->
                    DropdownMenuItem(
                        text = { Text("$r km") },
                        trailingIcon = if (r == selectedRadius) {
                            {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selezionato",
                                    tint = ForestPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else null,
                        onClick = {
                            expanded = false
                            onSelect(r)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ConsumptionField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Consumo auto (litri / 100 km)", style = MaterialTheme.typography.labelLarge)
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ForestPrimary,
                unfocusedBorderColor = BorderSage
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("fuel_consumption_input")
        )
    }
}

@Composable
private fun FuelTypeSelector(
    selectedFuelType: String,
    fuelTypes: List<Pair<String, String>>,
    onSelect: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Carburante", style = MaterialTheme.typography.labelLarge)
        Box(modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = selectedFuelType,
                onValueChange = {},
                readOnly = true,
                singleLine = true,
                trailingIcon = {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = "Scegli carburante",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = BorderSage,
                    unfocusedBorderColor = BorderSage
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("fuel_type_dropdown_field")
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .clickable { expanded = true }
            )
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                fuelTypes.forEach { (label, defaultPrice) ->
                    DropdownMenuItem(
                        text = { Text(label) },
                        trailingIcon = if (label == selectedFuelType) {
                            {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Selezionato",
                                    tint = ForestPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        } else null,
                        onClick = {
                            expanded = false
                            onSelect(label, defaultPrice)
                        }
                    )
                }
            }
        }
    }
}
