package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.BariStoreMeta
import com.example.data.model.BrandDecision
import com.example.data.model.ChainComparisonResult
import com.example.data.model.FlyerOffer
import com.example.data.model.FlyerSourceRecord
import com.example.data.model.GdoStoreRecord
import com.example.data.model.PendingBrandPrompt
import com.example.data.model.ProductSuggestion
import com.example.data.model.ShoppingItem
import com.example.data.model.UserProfile
import com.example.data.repository.CarrelloFirestoreRepository
import com.example.data.repository.GdoAssetRepository
import com.example.engine.ComparisonEngine
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class ComparisonSnapshot(
    val results: List<ChainComparisonResult>,
    val prompts: List<PendingBrandPrompt>,
    val activeOffersCount: Int,
    val hasLocalFlyersLoaded: Boolean,
    val referenceDate: String
)

class CarrelloViewModel(
    private val firestoreRepo: CarrelloFirestoreRepository,
    private val assetRepo: GdoAssetRepository,
    val currentUserId: String,
    val currentUserDisplayName: String,
    val currentUserEmail: String?
) : ViewModel() {

    val productSuggestions: List<ProductSuggestion> = assetRepo.getProductSuggestions()
    val gdoStores: List<GdoStoreRecord> = assetRepo.loadGdoStores()
    val flyerSources: List<FlyerSourceRecord> = assetRepo.loadFlyerSources()
    val manifestJsonText: String = assetRepo.loadManifestJson()
    val playTwaInstructionsText: String = assetRepo.loadPlayTwaInstructions()
    private val bariStoresMeta: List<BariStoreMeta> =
        assetRepo.loadDemoPivotDataset(currentUserId, "bari_meta").stores

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _selectedFuelType = MutableStateFlow("Benzina")
    val selectedFuelType: StateFlow<String> = _selectedFuelType.asStateFlow()

    val userProfileState: StateFlow<UiState<UserProfile>> =
        firestoreRepo.observeUserProfile(currentUserId)
            .map<UserProfile?, UiState<UserProfile>> { profile ->
                UiState.Success(
                    profile ?: UserProfile(
                        userId = currentUserId,
                        displayName = currentUserDisplayName,
                        email = currentUserEmail,
                        radiusKm = 10L
                    )
                )
            }
            .catchFirestoreError("Errore caricamento profilo")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val shoppingItemsState: StateFlow<UiState<List<ShoppingItem>>> =
        firestoreRepo.observeShoppingItems(currentUserId)
            .map<List<ShoppingItem>, UiState<List<ShoppingItem>>> { UiState.Success(it) }
            .catchFirestoreError("Errore caricamento lista della spesa")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val brandDecisionsState: StateFlow<UiState<List<BrandDecision>>> =
        firestoreRepo.observeBrandDecisions(currentUserId)
            .map<List<BrandDecision>, UiState<List<BrandDecision>>> { UiState.Success(it) }
            .catchFirestoreError("Errore caricamento preferenze marche")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val workspaceFlyersState: StateFlow<UiState<List<FlyerOffer>>> =
        firestoreRepo.observeWorkspaceFlyers(currentUserId)
            .map<List<FlyerOffer>, UiState<List<FlyerOffer>>> { UiState.Success(it) }
            .catchFirestoreError("Errore caricamento volantini locali")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val publishedFlyersState: StateFlow<UiState<List<FlyerOffer>>> =
        firestoreRepo.observePublishedFlyers(currentUserId)
            .map<List<FlyerOffer>, UiState<List<FlyerOffer>>> { UiState.Success(it) }
            .catchFirestoreError("Errore caricamento catalogo volantini")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val comparisonSnapshot: StateFlow<ComparisonSnapshot> = combine(
        shoppingItemsState,
        workspaceFlyersState,
        publishedFlyersState,
        brandDecisionsState,
        userProfileState
    ) { values ->
        val items = (values[0] as? UiState.Success<List<ShoppingItem>>)?.data ?: emptyList()
        val workspaceOffers = (values[1] as? UiState.Success<List<FlyerOffer>>)?.data ?: emptyList()
        val publishedOffers = (values[2] as? UiState.Success<List<FlyerOffer>>)?.data ?: emptyList()
        val decisions = (values[3] as? UiState.Success<List<BrandDecision>>)?.data ?: emptyList()
        val profile = (values[4] as? UiState.Success<UserProfile>)?.data ?: UserProfile(userId = currentUserId, radiusKm = 10L)
        val refDate = ComparisonEngine.todayIso()

        val allOffers = (workspaceOffers + publishedOffers)
            .filter { it.approvalStatus == "APPROVED" }

        val (results, prompts) = ComparisonEngine.compareStores(
            items = items,
            offers = allOffers,
            storesMeta = bariStoresMeta,
            decisions = decisions,
            profile = profile,
            referenceIsoDate = refDate
        )

        ComparisonSnapshot(
            results = results,
            prompts = prompts,
            activeOffersCount = allOffers.size,
            hasLocalFlyersLoaded = allOffers.isNotEmpty(),
            referenceDate = refDate
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = ComparisonSnapshot(emptyList(), emptyList(), 0, false, ComparisonEngine.todayIso())
    )

    init {
        viewModelScope.launch {
            firestoreRepo.ensureUserProfileExists(
                userId = currentUserId,
                displayName = currentUserDisplayName,
                email = currentUserEmail
            )
        }
    }

    private fun <T> Flow<UiState<T>>.catchFirestoreError(fallbackMsg: String): Flow<UiState<T>> =
        this.catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, fallbackMsg, rootError)
            emit(UiState.Error(rootError.localizedMessage ?: fallbackMsg))
        }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun getLocalFlyerUrl(city: String, chainSlug: String): String =
        assetRepo.getLocalFlyerUrl(city, chainSlug)

    fun addShoppingItem(
        productName: String,
        category: String = "Dispensa",
        quantity: Double = 1.0,
        unit: String = "pezzi",
        preferredBrand: String? = null,
        planBPrice: Double? = null
    ) {
        val trimmed = productName.trim()
        if (trimmed.isBlank()) {
            _statusMessage.value = "Inserisci il nome del prodotto."
            return
        }
        val matchedSuggestion = productSuggestions.firstOrNull {
            it.productName.equals(trimmed, ignoreCase = true) ||
                it.productName.contains(trimmed, ignoreCase = true)
        }
        val effectiveCategory = category.ifBlank { matchedSuggestion?.category ?: "Dispensa" }
        val effectiveUnit = unit.ifBlank { matchedSuggestion?.defaultUnit ?: "pezzi" }
        val effectivePlanB = planBPrice ?: matchedSuggestion?.defaultPlanBPrice ?: 2.50
        val safeQty = if (quantity <= 0.0) 1.0 else quantity

        viewModelScope.launch {
            val res = firestoreRepo.addShoppingItem(
                currentUserId,
                ShoppingItem(
                    userId = currentUserId,
                    productName = trimmed,
                    category = effectiveCategory,
                    quantity = safeQty,
                    unit = effectiveUnit,
                    preferredBrand = preferredBrand?.trim()?.takeIf { it.isNotBlank() },
                    planBEstimatedPrice = effectivePlanB.coerceAtLeast(0.0),
                    checked = false
                )
            )
            if (res.isFailure) {
                _statusMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Errore nel salvataggio del prodotto"
            }
        }
    }

    fun updateItemQuantity(item: ShoppingItem, delta: Double) {
        val nextQty = ComparisonEngine.round2(item.quantity + delta)
        if (nextQty <= 0.0) {
            _statusMessage.value = "La quantità minima è 1. Usa il cestino per eliminare il prodotto."
            return
        }
        viewModelScope.launch {
            val res = firestoreRepo.updateShoppingItemQuantity(currentUserId, item.id, nextQty, item.checked)
            if (res.isFailure) {
                _statusMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Errore aggiornamento quantità"
            }
        }
    }

    fun setItemQuantity(item: ShoppingItem, newQty: Double) {
        if (newQty <= 0.0) return
        viewModelScope.launch {
            val res = firestoreRepo.updateShoppingItemQuantity(currentUserId, item.id, newQty, item.checked)
            if (res.isFailure) {
                _statusMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Errore aggiornamento quantità"
            }
        }
    }

    fun toggleItemChecked(item: ShoppingItem) {
        viewModelScope.launch {
            firestoreRepo.updateShoppingItemQuantity(currentUserId, item.id, item.quantity, !item.checked)
        }
    }

    fun deleteShoppingItem(itemId: String) {
        viewModelScope.launch {
            val res = firestoreRepo.deleteShoppingItem(currentUserId, itemId)
            if (res.isFailure) {
                _statusMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Errore nella rimozione del prodotto"
            }
        }
    }

    fun saveBrandDecision(prompt: PendingBrandPrompt, approved: Boolean) {
        viewModelScope.launch {
            val res = firestoreRepo.saveBrandDecision(
                currentUserId,
                BrandDecision(
                    userId = currentUserId,
                    itemKey = prompt.itemKey,
                    brand = prompt.offer.brand,
                    chainSlug = prompt.chainSlug,
                    decisionType = if (prompt.isSubstitution) "SUBSTITUTION" else "BRAND_CHOICE",
                    originalBrand = prompt.preferredBrand,
                    approved = approved
                )
            )
            if (res.isSuccess) {
                _statusMessage.value = if (approved) {
                    "Approvato: ${prompt.offer.brand} (${prompt.chainName})"
                } else {
                    "Escluso: ${prompt.offer.brand} (${prompt.chainName})"
                }
            } else {
                _statusMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Errore salvataggio scelta"
            }
        }
    }

    fun saveSettings(
        homeAddress: String,
        radiusKm: Long,
        fuelConsumption: Double,
        fuelPrice: Double,
        fuelType: String,
        planBEnabled: Boolean
    ) {
        _selectedFuelType.value = fuelType
        viewModelScope.launch {
            val currentTier = (userProfileState.value as? UiState.Success)?.data?.subscriptionTier ?: "FREE_TRIAL"
            val res = firestoreRepo.updateSettings(
                userId = currentUserId,
                homeAddress = homeAddress,
                radiusKm = radiusKm,
                fuelConsumptionLPer100Km = fuelConsumption,
                fuelPricePerLiter = fuelPrice,
                planBEnabled = planBEnabled,
                subscriptionTier = currentTier
            )
            _statusMessage.value = if (res.isSuccess) {
                "Preferenze salvate."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Errore nel salvataggio delle preferenze"
            }
        }
    }

    fun updateRadiusQuick(radiusKm: Long) {
        val current = (userProfileState.value as? UiState.Success)?.data
            ?: UserProfile(userId = currentUserId, radiusKm = 10L)
        if (current.radiusKm == radiusKm) return
        viewModelScope.launch {
            val res = firestoreRepo.updateSettings(
                userId = currentUserId,
                homeAddress = current.homeAddress,
                radiusKm = radiusKm,
                fuelConsumptionLPer100Km = current.fuelConsumptionLPer100Km,
                fuelPricePerLiter = current.fuelPricePerLiter,
                planBEnabled = current.planBEnabled,
                subscriptionTier = current.subscriptionTier
            )
            _statusMessage.value = if (res.isSuccess) {
                "Raggio di ricerca aggiornato a $radiusKm km."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Errore aggiornamento raggio"
            }
        }
    }

    fun loadLocalBariFlyersPreview() {
        viewModelScope.launch {
            val dataset = assetRepo.loadDemoPivotDataset(currentUserId, "bari_locale")
            val res = firestoreRepo.loadDemoOffersIntoWorkspace(currentUserId, dataset.offers)
            _statusMessage.value = if (res.isSuccess) {
                "Volantini di esempio per Bari caricati per il confronto."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Errore nel caricamento dei volantini di esempio"
            }
        }
    }

    fun clearLocalBariFlyersPreview() {
        viewModelScope.launch {
            val res = firestoreRepo.clearAllDemoData(currentUserId)
            _statusMessage.value = if (res.isSuccess) {
                "Dati volantini di esempio rimossi."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Errore nella rimozione dei volantini di esempio"
            }
        }
    }

    private companion object {
        const val TAG = "CarrelloVM"
    }
}
