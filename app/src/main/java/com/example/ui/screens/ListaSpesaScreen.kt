package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.model.ProductSuggestion
import com.example.data.model.ShoppingItem
import com.example.ui.components.EmptyListWarningBanner
import com.example.ui.components.PageHeader
import com.example.ui.theme.BorderSage
import com.example.ui.theme.ForestPrimary
import com.example.ui.theme.MintContainer
import com.example.ui.theme.WarmSand
import com.example.ui.theme.WarmSandBorder
import com.example.ui.viewmodel.UiState

private data class QuickChipItem(
    val chipLabel: String,
    val fullProductName: String,
    val category: String,
    val unit: String,
    val planB: Double
)

private val quickAddChips = listOf(
    QuickChipItem("Latte", "Latte intero UHT", "Latticini", "1 litro", 1.30),
    QuickChipItem("Pasta", "Pasta di semola (spaghetti)", "Pasta e riso", "500 g", 1.15),
    QuickChipItem("Uova", "Uova", "Freschi", "6 pezzi", 1.85),
    QuickChipItem("Olio extravergine", "Olio extravergine di oliva", "Condimenti", "1 litro", 8.50)
)

@Composable
fun ListaSpesaScreen(
    itemsState: UiState<List<ShoppingItem>>,
    suggestions: List<ProductSuggestion>,
    radiusKm: Long,
    onSelectRadius: (Long) -> Unit,
    showEmptyComparisonWarning: Boolean,
    onDismissWarning: () -> Unit,
    onAddItem: (name: String, category: String, qty: Double, unit: String, brand: String?, planB: Double?) -> Unit,
    onUpdateQuantity: (ShoppingItem, Double) -> Unit,
    onToggleChecked: (ShoppingItem) -> Unit,
    onDeleteItem: (String) -> Unit,
    onNavigateToConfronto: () -> Unit,
    modifier: Modifier = Modifier
) {
    var productName by remember { mutableStateOf("") }
    var preferredBrand by remember { mutableStateOf("") }
    var showBrandField by remember { mutableStateOf(false) }
    var selectedCategory by remember { mutableStateOf("Dispensa") }
    var selectedUnit by remember { mutableStateOf("pezzi") }
    var selectedPlanB by remember { mutableStateOf<Double?>(null) }
    var listFilterTab by remember { mutableIntStateOf(0) } // 0 = Tutti, 1 = Da acquistare, 2 = Acquistati

    val allItems = (itemsState as? UiState.Success)?.data ?: emptyList()
    val pendingItemsCount = allItems.count { !it.checked }
    val purchasedItemsCount = allItems.count { it.checked }

    val displayedItems = remember(allItems, listFilterTab) {
        when (listFilterTab) {
            1 -> allItems.filter { !it.checked }
            2 -> allItems.filter { it.checked }
            else -> allItems
        }
    }

    val liveSuggestions = remember(productName, suggestions) {
        if (productName.trim().length < 2) emptyList()
        else suggestions.filter {
            it.productName.contains(productName.trim(), ignoreCase = true)
        }.take(5)
    }

    fun submitCurrentProduct() {
        if (productName.isBlank()) return
        onAddItem(
            productName,
            selectedCategory,
            1.0,
            selectedUnit,
            preferredBrand.takeIf { it.isNotBlank() },
            selectedPlanB
        )
        productName = ""
        preferredBrand = ""
        selectedCategory = "Dispensa"
        selectedUnit = "pezzi"
        selectedPlanB = null
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            PageHeader(
                title = "La spesa parte da qui.",
                subtitle = "Tu scegli cosa comprare. Al confronto pensiamo noi.",
                radiusKm = radiusKm,
                onSelectRadius = onSelectRadius
            )
        }

        if (showEmptyComparisonWarning) {
            item {
                EmptyListWarningBanner(
                    message = "Aggiungi almeno un prodotto per iniziare il confronto.",
                    onDismiss = onDismissWarning
                )
            }
        }

        // Hero Banner editoriale con foto (identico ai nuovi screenshot Figma Make)
        item {
            EditorialHeroBanner()
        }

        // Area principale adattiva: 2 colonne su tablet/schermi larghi, colonna singola su smartphone
        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val twoColumns = maxWidth >= 780.dp
                if (twoColumns) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        ShoppingListCard(
                            itemsState = itemsState,
                            displayedItems = displayedItems,
                            allItemsCount = allItems.size,
                            pendingCount = pendingItemsCount,
                            purchasedCount = purchasedItemsCount,
                            listFilterTab = listFilterTab,
                            onSelectFilterTab = { listFilterTab = it },
                            productName = productName,
                            onProductNameChange = { productName = it },
                            preferredBrand = preferredBrand,
                            onPreferredBrandChange = { preferredBrand = it },
                            showBrandField = showBrandField,
                            onToggleBrandField = { showBrandField = !showBrandField },
                            liveSuggestions = liveSuggestions,
                            onSelectSuggestion = { sug ->
                                productName = sug.productName
                                selectedCategory = sug.category
                                selectedUnit = sug.defaultUnit
                                selectedPlanB = sug.defaultPlanBPrice
                            },
                            onSubmitProduct = { submitCurrentProduct() },
                            onQuickAddChip = { chip ->
                                onAddItem(chip.fullProductName, chip.category, 1.0, chip.unit, null, chip.planB)
                            },
                            onToggleChecked = onToggleChecked,
                            onUpdateQuantity = onUpdateQuantity,
                            onDeleteItem = onDeleteItem,
                            modifier = Modifier.weight(1.45f)
                        )
                        NextSavingsColumn(
                            radiusKm = radiusKm,
                            activeItemsCount = pendingItemsCount,
                            onCompareClick = onNavigateToConfronto,
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        ShoppingListCard(
                            itemsState = itemsState,
                            displayedItems = displayedItems,
                            allItemsCount = allItems.size,
                            pendingCount = pendingItemsCount,
                            purchasedCount = purchasedItemsCount,
                            listFilterTab = listFilterTab,
                            onSelectFilterTab = { listFilterTab = it },
                            productName = productName,
                            onProductNameChange = { productName = it },
                            preferredBrand = preferredBrand,
                            onPreferredBrandChange = { preferredBrand = it },
                            showBrandField = showBrandField,
                            onToggleBrandField = { showBrandField = !showBrandField },
                            liveSuggestions = liveSuggestions,
                            onSelectSuggestion = { sug ->
                                productName = sug.productName
                                selectedCategory = sug.category
                                selectedUnit = sug.defaultUnit
                                selectedPlanB = sug.defaultPlanBPrice
                            },
                            onSubmitProduct = { submitCurrentProduct() },
                            onQuickAddChip = { chip ->
                                onAddItem(chip.fullProductName, chip.category, 1.0, chip.unit, null, chip.planB)
                            },
                            onToggleChecked = onToggleChecked,
                            onUpdateQuantity = onUpdateQuantity,
                            onDeleteItem = onDeleteItem,
                            modifier = Modifier.fillMaxWidth()
                        )
                        NextSavingsColumn(
                            radiusKm = radiusKm,
                            activeItemsCount = pendingItemsCount,
                            onCompareClick = onNavigateToConfronto,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(12.dp)) }
    }
}

@Composable
private fun ShoppingListCard(
    itemsState: UiState<List<ShoppingItem>>,
    displayedItems: List<ShoppingItem>,
    allItemsCount: Int,
    pendingCount: Int,
    purchasedCount: Int,
    listFilterTab: Int,
    onSelectFilterTab: (Int) -> Unit,
    productName: String,
    onProductNameChange: (String) -> Unit,
    preferredBrand: String,
    onPreferredBrandChange: (String) -> Unit,
    showBrandField: Boolean,
    onToggleBrandField: () -> Unit,
    liveSuggestions: List<ProductSuggestion>,
    onSelectSuggestion: (ProductSuggestion) -> Unit,
    onSubmitProduct: () -> Unit,
    onQuickAddChip: (QuickChipItem) -> Unit,
    onToggleChecked: (ShoppingItem) -> Unit,
    onUpdateQuantity: (ShoppingItem, Double) -> Unit,
    onDeleteItem: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, BorderSage),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header card
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.FormatListBulleted,
                            contentDescription = null,
                            tint = ForestPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "La mia lista",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = "$allItemsCount prodotti",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        text = "Salvata sul profilo",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Barra di inserimento + bottone quadrato verde
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = productName,
                        onValueChange = onProductNameChange,
                        placeholder = {
                            Text(
                                text = "Cosa ti serve? Es. latte, pasta, olio...",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { onSubmitProduct() }),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ForestPrimary,
                            unfocusedBorderColor = BorderSage
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("product_name_input")
                    )

                    Surface(
                        onClick = onSubmitProduct,
                        color = ForestPrimary,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .size(52.dp)
                            .testTag("add_shopping_item_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Aggiungi prodotto",
                                tint = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }

                // Suggerimenti live mentre si digita
                AnimatedVisibility(visible = liveSuggestions.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(liveSuggestions) { sug ->
                            AssistChip(
                                onClick = { onSelectSuggestion(sug) },
                                label = { Text(sug.productName) }
                            )
                        }
                    }
                }

                // Marca preferita opzionale
                AnimatedVisibility(visible = showBrandField) {
                    OutlinedTextField(
                        value = preferredBrand,
                        onValueChange = onPreferredBrandChange,
                        placeholder = { Text("Marca preferita opzionale (es. De Santis, Barilla)") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = ForestPrimary,
                            unfocusedBorderColor = BorderSage
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("preferred_brand_input")
                    )
                }

                // Riga Aggiungi al volo + opzione marca
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        item {
                            Text(
                                text = "Aggiungi al volo",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        items(quickAddChips) { chip ->
                            OutlinedButton(
                                onClick = { onQuickAddChip(chip) },
                                border = BorderStroke(1.dp, BorderSage),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("quick_add_${chip.chipLabel}")
                            ) {
                                Text(
                                    text = "+ ${chip.chipLabel}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                    Text(
                        text = if (showBrandField) "Nascondi marca" else "+ Marca",
                        style = MaterialTheme.typography.labelMedium,
                        color = ForestPrimary,
                        modifier = Modifier
                            .clickable { onToggleBrandField() }
                            .padding(start = 8.dp, top = 6.dp, bottom = 6.dp)
                    )
                }

                // Tab inline: Tutti / Da acquistare / Acquistati
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    InlineFilterTab(
                        label = "Tutti ($allItemsCount)",
                        selected = listFilterTab == 0,
                        onClick = { onSelectFilterTab(0) }
                    )
                    InlineFilterTab(
                        label = if (pendingCount > 0 && listFilterTab == 1) "Da acquistare ($pendingCount)" else "Da acquistare",
                        selected = listFilterTab == 1,
                        onClick = { onSelectFilterTab(1) }
                    )
                    InlineFilterTab(
                        label = if (purchasedCount > 0 && listFilterTab == 2) "Acquistati ($purchasedCount)" else "Acquistati",
                        selected = listFilterTab == 2,
                        onClick = { onSelectFilterTab(2) }
                    )
                }

                HorizontalDivider(color = BorderSage)

                // Corpo Lista
                when (itemsState) {
                    is UiState.Loading -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = ForestPrimary)
                        }
                    }
                    is UiState.Error -> {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = itemsState.message,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                    is UiState.Success -> {
                        if (displayedItems.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 28.dp, horizontal = 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.ShoppingBag,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    text = if (allItemsCount == 0) {
                                        "Le cose buone iniziano da una lista"
                                    } else {
                                        "Nessun prodotto in questa sezione"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    text = if (allItemsCount == 0) {
                                        "Aggiungi il tuo primo prodotto e fai spazio a una spesa più intelligente."
                                    } else {
                                        "Passa a un'altra scheda o aggiungi un nuovo prodotto qui sopra."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        } else {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                displayedItems.forEachIndexed { idx, item ->
                                    ShoppingItemRow(
                                        item = item,
                                        onToggleChecked = { onToggleChecked(item) },
                                        onIncrement = { onUpdateQuantity(item, 1.0) },
                                        onDecrement = { onUpdateQuantity(item, -1.0) },
                                        onDelete = { onDeleteItem(item.id) }
                                    )
                                    if (idx < displayedItems.lastIndex) {
                                        HorizontalDivider(color = BorderSage.copy(alpha = 0.7f))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Barra di avanzamento prodotti acquistati
            if (allItemsCount > 0) {
                LinearProgressIndicator(
                    progress = { (purchasedCount.toFloat() / allItemsCount.toFloat()).coerceIn(0f, 1f) },
                    color = ForestPrimary,
                    trackColor = BorderSage.copy(alpha = 0.55f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                )
            }

            // Footer della card lista
            HorizontalDivider(color = BorderSage)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = ForestPrimary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (purchasedCount > 0) {
                        "$purchasedCount di $allItemsCount prodotti acquistati"
                    } else {
                        "La tua lista rimane qui, anche quando chiudi l'app."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun InlineFilterTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clickable { onClick() }
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) ForestPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
        Spacer(Modifier.height(4.dp))
        if (selected) {
            Surface(
                color = ForestPrimary,
                shape = RoundedCornerShape(2.dp),
                modifier = Modifier
                    .width(42.dp)
                    .height(2.5.dp)
            ) {}
        } else {
            Spacer(Modifier.height(2.5.dp))
        }
    }
}

@Composable
private fun ShoppingItemRow(
    item: ShoppingItem,
    onToggleChecked: () -> Unit,
    onIncrement: () -> Unit,
    onDecrement: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onToggleChecked() }
            .padding(vertical = 8.dp)
            .testTag("shopping_item_${item.id}"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = item.checked,
            onCheckedChange = { onToggleChecked() },
            colors = CheckboxDefaults.colors(
                checkedColor = ForestPrimary,
                uncheckedColor = BorderSage,
                checkmarkColor = Color.White
            )
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.productName,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                color = if (item.checked) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None
            )
            if (!item.preferredBrand.isNullOrBlank()) {
                Text(
                    text = "Marca: ${item.preferredBrand}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, BorderSage),
            shape = RoundedCornerShape(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onDecrement,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Remove,
                        contentDescription = "Riduci quantità",
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = "${item.quantity.toInt()}",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )
                IconButton(
                    onClick = onIncrement,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Aumenta quantità",
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        Spacer(Modifier.width(6.dp))
        IconButton(onClick = onDelete) {
            Icon(
                imageVector = Icons.Default.DeleteOutline,
                contentDescription = "Elimina prodotto",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun NextSavingsColumn(
    radiusKm: Long,
    activeItemsCount: Int,
    onCompareClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, BorderSage),
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Il tuo prossimo risparmio",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Icon(
                        imageVector = Icons.Default.GridView,
                        contentDescription = null,
                        tint = ForestPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }

                Text(
                    text = "La scelta migliore non è solo una questione di prezzo.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                BenefitRow(
                    icon = Icons.Default.ShoppingBag,
                    title = "Tutta la tua spesa",
                    subtitle = "Prezzi e copertura della lista"
                )
                BenefitRow(
                    icon = Icons.Default.LocationOn,
                    title = "Vicino a te",
                    subtitle = "Supermercati entro $radiusKm km"
                )
                BenefitRow(
                    icon = Icons.Default.DirectionsCar,
                    title = "Il costo, quello vero",
                    subtitle = "Anche il carburante conta"
                )

                Button(
                    onClick = onCompareClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("go_to_confronto_button")
                ) {
                    Text("Confronta la mia spesa")
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                }

                Text(
                    text = if (activeItemsCount == 0) {
                        "Inizia aggiungendo un prodotto alla lista"
                    } else {
                        "$activeItemsCount prodotti pronti per il confronto"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Card sabbia sotto
        Surface(
            color = WarmSand,
            border = BorderStroke(1.dp, WarmSandBorder),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Default.Eco,
                    contentDescription = null,
                    tint = ForestPrimary,
                    modifier = Modifier.size(18.dp)
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Una sola visita, meno strada.",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Trova più prodotti nello stesso negozio. Risparmi tempo, carburante ed emissioni.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun BenefitRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            color = MintContainer,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.size(38.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = ForestPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun EditorialHeroBanner(modifier: Modifier = Modifier) {
    val creamBg = Color(0xFFF3F0E6)
    Surface(
        color = creamBg,
        border = BorderStroke(1.dp, WarmSandBorder),
        shape = RoundedCornerShape(20.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val wideHero = maxWidth >= 560.dp
            if (wideHero) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                        .heightIn(min = 240.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .fillMaxWidth(0.56f)
                            .fillMaxHeight()
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.hero_grocery_photo),
                            contentDescription = "Borsa della spesa con prodotti freschi",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(0.45f)
                                .align(Alignment.CenterStart)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(creamBg, creamBg.copy(alpha = 0f))
                                    )
                                )
                        )
                        Surface(
                            color = Color.White.copy(alpha = 0.92f),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(14.dp)
                        ) {
                            Text(
                                text = "Ispirazione quotidiana",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF2B342E),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }

                    EditorialHeroCopy(
                        modifier = Modifier
                            .fillMaxWidth(0.56f)
                            .padding(horizontal = 26.dp, vertical = 24.dp)
                    )
                }
            } else {
                Column(modifier = Modifier.fillMaxWidth()) {
                    EditorialHeroCopy(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 20.dp)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(175.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.hero_grocery_photo),
                            contentDescription = "Borsa della spesa con prodotti freschi",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp)
                                .align(Alignment.TopCenter)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(creamBg, creamBg.copy(alpha = 0f))
                                    )
                                )
                        )
                        Surface(
                            color = Color.White.copy(alpha = 0.92f),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(12.dp)
                        ) {
                            Text(
                                text = "Ispirazione quotidiana",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFF2B342E),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EditorialHeroCopy(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                color = Color(0xFFA0A7A1),
                modifier = Modifier
                    .width(22.dp)
                    .height(1.dp)
            ) {}
            Text(
                text = "IL PIACERE DI SCEGLIERE BENE",
                style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.sp),
                color = Color(0xFF6B746D),
                fontWeight = FontWeight.SemiBold
            )
        }

        Text(
            text = buildAnnotatedString {
                withStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Normal,
                        color = Color(0xFF1D2721)
                    )
                ) {
                    append("La tua spesa.\n")
                }
                withStyle(
                    SpanStyle(
                        fontFamily = FontFamily.Serif,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.Normal,
                        color = ForestPrimary
                    )
                ) {
                    append("Una scelta più giusta.")
                }
            },
            fontSize = 26.sp,
            lineHeight = 32.sp
        )

        Text(
            text = "Le cose buone, al posto giusto. Confronta i volantini vicino a te, senza giri inutili.",
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xFF5A655E)
        )

        Spacer(Modifier.height(2.dp))

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                color = Color(0xFFEAE7DC),
                shape = CircleShape,
                modifier = Modifier.size(20.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        tint = Color(0xFF6B746D),
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
            Text(
                text = "La tua lista. Il tuo quartiere. Il tuo risparmio.",
                style = MaterialTheme.typography.labelMedium,
                color = Color(0xFF5A655E)
            )
        }
    }
}
