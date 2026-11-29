package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.repository.CarrelloFirestoreRepository
import com.example.data.repository.GdoAssetRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.screens.ComeFunzionaScreen
import com.example.ui.screens.ConfrontoScreen
import com.example.ui.screens.GdoItaliaScreen
import com.example.ui.screens.ImpostazioniScreen
import com.example.ui.screens.ListaSpesaScreen
import com.example.ui.theme.BorderSage
import com.example.ui.theme.CarrelloGiustoTheme
import com.example.ui.theme.ForestPrimary
import com.example.ui.theme.MintContainer
import com.example.ui.theme.WarmSand
import com.example.ui.theme.WarmSandBorder
import com.example.ui.theme.WarmSandText
import com.example.ui.viewmodel.CarrelloViewModel
import com.example.ui.viewmodel.UiState
import com.example.util.configureAppCheck
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth

private enum class AppTab(
    val label: String,
    val shortLabel: String,
    val icon: ImageVector,
    val testTag: String
) {
    LISTA("La mia lista", "Lista", Icons.AutoMirrored.Filled.FormatListBulleted, "nav_tab_lista"),
    CONFRONTO("Confronta spesa", "Confronta", Icons.Default.GridView, "nav_tab_confronto"),
    VOLANTINI("Volantini", "Volantini", Icons.AutoMirrored.Filled.MenuBook, "nav_tab_volantini"),
    IMPOSTAZIONI("Impostazioni", "Impostaz.", Icons.Default.Settings, "nav_tab_impostazioni"),
    COME_FUNZIONA("Come funziona", "Info", Icons.AutoMirrored.Filled.HelpOutline, "nav_tab_come_funziona")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        setContent {
            CarrelloGiustoTheme {
                AppContent()
            }
        }
    }
}

@Composable
private fun AppContent() {
    val auth = remember { Firebase.auth }
    var currentUser by remember { mutableStateOf<FirebaseUser?>(auth.currentUser) }

    DisposableEffect(auth) {
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose {
            auth.removeAuthStateListener(listener)
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = {
                currentUser = auth.currentUser
            }
        )
    } else {
        key(user.uid) {
            AuthenticatedCarrelloShell(
                uid = user.uid,
                displayName = user.displayName ?: "Utente Carrello Giusto",
                email = user.email
            )
        }
    }
}

@Composable
private fun AuthenticatedCarrelloShell(
    uid: String,
    displayName: String,
    email: String?
) {
    val appContext = LocalContext.current.applicationContext
    val viewModel: CarrelloViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                CarrelloViewModel(
                    firestoreRepo = CarrelloFirestoreRepository(appContext),
                    assetRepo = GdoAssetRepository(appContext),
                    currentUserId = uid,
                    currentUserDisplayName = displayName,
                    currentUserEmail = email
                )
            }
        }
    )

    val userProfileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val shoppingItemsState by viewModel.shoppingItemsState.collectAsStateWithLifecycle()
    val comparisonSnapshot by viewModel.comparisonSnapshot.collectAsStateWithLifecycle()
    val selectedFuelType by viewModel.selectedFuelType.collectAsStateWithLifecycle()
    val statusMessage by viewModel.statusMessage.collectAsStateWithLifecycle()

    val currentRadiusKm = (userProfileState as? UiState.Success)?.data?.radiusKm ?: 10L
    val activeItemsCount = (shoppingItemsState as? UiState.Success)?.data?.count { !it.checked } ?: 0
    val totalItemsCount = (shoppingItemsState as? UiState.Success)?.data?.size ?: 0

    var selectedTabName by rememberSaveable { mutableStateOf(AppTab.LISTA.name) }
    val selectedTab = remember(selectedTabName) {
        runCatching { AppTab.valueOf(selectedTabName) }.getOrDefault(AppTab.LISTA)
    }
    var showEmptyWarning by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled = selectedTab != AppTab.LISTA) {
        selectedTabName = AppTab.LISTA.name
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(statusMessage) {
        val msg = statusMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    val initials = remember(displayName) {
        displayName.split(" ")
            .filter { it.isNotBlank() }
            .take(2)
            .joinToString("") { it.first().uppercaseChar().toString() }
            .ifBlank { "CG" }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useSidebar = maxWidth >= 680.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (!useSidebar) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        AppTab.entries.forEach { tab ->
                            NavigationBarItem(
                                selected = selectedTab == tab,
                                onClick = { selectedTabName = tab.name },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.shortLabel, maxLines = 1) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useSidebar) {
                    FigmaSidebar(
                        selectedTab = selectedTab,
                        itemCount = totalItemsCount,
                        onSelectTab = { selectedTabName = it.name }
                    )
                    VerticalDivider(color = BorderSage)
                }

                Column(modifier = Modifier.fillMaxSize()) {
                    // Top bar in stile Figma
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (!useSidebar) {
                                    Image(
                                        painter = painterResource(id = R.drawable.carrello_giusto_logo),
                                        contentDescription = "Logo CarrelloGiusto",
                                        modifier = Modifier
                                            .size(30.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                    Text(
                                        text = "CarrelloGiusto.",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                } else {
                                    Text(
                                        text = "La tua spesa intelligente",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    color = WarmSand,
                                    border = BorderStroke(1.dp, WarmSandBorder),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "BETA",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = WarmSandText,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LocationOn,
                                        contentDescription = null,
                                        tint = ForestPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Bari, Puglia",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                                Surface(
                                    color = WarmSand,
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text(
                                        text = initials,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = WarmSandText,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider(color = BorderSage)

                    Box(modifier = Modifier.fillMaxSize()) {
                        when (selectedTab) {
                            AppTab.LISTA -> ListaSpesaScreen(
                                itemsState = shoppingItemsState,
                                suggestions = viewModel.productSuggestions,
                                radiusKm = currentRadiusKm,
                                onSelectRadius = viewModel::updateRadiusQuick,
                                showEmptyComparisonWarning = showEmptyWarning && activeItemsCount == 0,
                                onDismissWarning = { showEmptyWarning = false },
                                onAddItem = { name, cat, qty, unit, brand, planB ->
                                    showEmptyWarning = false
                                    viewModel.addShoppingItem(name, cat, qty, unit, brand, planB)
                                },
                                onUpdateQuantity = viewModel::updateItemQuantity,
                                onToggleChecked = viewModel::toggleItemChecked,
                                onDeleteItem = viewModel::deleteShoppingItem,
                                onNavigateToConfronto = {
                                    if (activeItemsCount == 0) {
                                        showEmptyWarning = true
                                    } else {
                                        selectedTabName = AppTab.CONFRONTO.name
                                    }
                                }
                            )
                            AppTab.CONFRONTO -> ConfrontoScreen(
                                snapshot = comparisonSnapshot,
                                activeItemsCount = activeItemsCount,
                                radiusKm = currentRadiusKm,
                                onSelectRadius = viewModel::updateRadiusQuick,
                                onBackToLista = { selectedTabName = AppTab.LISTA.name },
                                onBrandDecision = viewModel::saveBrandDecision,
                                onLoadLocalFlyers = viewModel::loadLocalBariFlyersPreview,
                                onClearLocalFlyers = viewModel::clearLocalBariFlyersPreview,
                                getLocalFlyerUrl = viewModel::getLocalFlyerUrl
                            )
                            AppTab.VOLANTINI -> GdoItaliaScreen(
                                stores = viewModel.gdoStores,
                                sources = viewModel.flyerSources,
                                radiusKm = currentRadiusKm,
                                onSelectRadius = viewModel::updateRadiusQuick,
                                getLocalFlyerUrl = viewModel::getLocalFlyerUrl
                            )
                            AppTab.IMPOSTAZIONI -> ImpostazioniScreen(
                                userDisplayName = viewModel.currentUserDisplayName,
                                userEmail = viewModel.currentUserEmail,
                                userProfileState = userProfileState,
                                initialFuelType = selectedFuelType,
                                onSelectRadius = viewModel::updateRadiusQuick,
                                onSaveSettings = viewModel::saveSettings
                            )
                            AppTab.COME_FUNZIONA -> ComeFunzionaScreen(
                                radiusKm = currentRadiusKm,
                                onSelectRadius = viewModel::updateRadiusQuick,
                                manifestJson = viewModel.manifestJsonText,
                                playTwaGuide = viewModel.playTwaInstructionsText
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FigmaSidebar(
    selectedTab: AppTab,
    itemCount: Int,
    onSelectTab: (AppTab) -> Unit
) {
    Column(
        modifier = Modifier
            .width(230.dp)
            .fillMaxHeight()
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(bottom = 16.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.carrello_giusto_logo),
                    contentDescription = "Logo CarrelloGiusto",
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(9.dp))
                )
                Text(
                    text = "CarrelloGiusto.",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                text = "LA TUA SPESA,\nMEGLIO",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
            )

            SidebarNavItem(
                tab = AppTab.LISTA,
                selected = selectedTab == AppTab.LISTA,
                badgeCount = if (itemCount > 0) itemCount else null,
                onClick = { onSelectTab(AppTab.LISTA) }
            )
            SidebarNavItem(
                tab = AppTab.CONFRONTO,
                selected = selectedTab == AppTab.CONFRONTO,
                badgeCount = null,
                onClick = { onSelectTab(AppTab.CONFRONTO) }
            )
            SidebarNavItem(
                tab = AppTab.VOLANTINI,
                selected = selectedTab == AppTab.VOLANTINI,
                badgeCount = null,
                onClick = { onSelectTab(AppTab.VOLANTINI) }
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                color = WarmSand,
                border = BorderStroke(1.dp, WarmSandBorder),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = MintContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.size(28.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Eco,
                                contentDescription = null,
                                tint = ForestPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Text(
                        text = "Piccole scelte.\nGrandi risparmi.",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "La spesa giusta fa bene a te e anche all'ambiente.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(4.dp))

            SidebarNavItem(
                tab = AppTab.IMPOSTAZIONI,
                selected = selectedTab == AppTab.IMPOSTAZIONI,
                badgeCount = null,
                onClick = { onSelectTab(AppTab.IMPOSTAZIONI) }
            )
            SidebarNavItem(
                tab = AppTab.COME_FUNZIONA,
                selected = selectedTab == AppTab.COME_FUNZIONA,
                badgeCount = null,
                onClick = { onSelectTab(AppTab.COME_FUNZIONA) }
            )

            HorizontalDivider(color = BorderSage, modifier = Modifier.padding(vertical = 4.dp))

            Text(
                text = "Fatto per la tua spesa. A Bari.",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }
    }
}

@Composable
private fun SidebarNavItem(
    tab: AppTab,
    selected: Boolean,
    badgeCount: Int?,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) MintContainer else Color.Transparent,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag(tab.testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = tab.icon,
                    contentDescription = tab.label,
                    tint = if (selected) ForestPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(19.dp)
                )
                Text(
                    text = tab.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (selected) ForestPrimary else MaterialTheme.colorScheme.onSurface,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                )
            }
            if (badgeCount != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, BorderSage),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = badgeCount.toString(),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}
