package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val homeAddress: String = "Via Sparano da Bari, 70121 Bari",
    val radiusKm: Long = 15L,
    val fuelConsumptionLPer100Km: Double = 6.5,
    val fuelPricePerLiter: Double = 1.829,
    val planBEnabled: Boolean = true,
    val subscriptionTier: String = "FREE_TRIAL",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "displayName" to displayName.take(80).ifBlank { "Utente Carrello Giusto" },
        "email" to email?.take(120),
        "homeAddress" to homeAddress.take(160).ifBlank { "Via Sparano da Bari, 70121 Bari" },
        "radiusKm" to radiusKm,
        "fuelConsumptionLPer100Km" to fuelConsumptionLPer100Km.coerceIn(1.0, 30.0),
        "fuelPricePerLiter" to fuelPricePerLiter.coerceIn(0.5, 5.0),
        "planBEnabled" to planBEnabled,
        "subscriptionTier" to subscriptionTier,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null }.mapValues { it.value!! }
}

@Keep
@IgnoreExtraProperties
data class ShoppingItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val productName: String = "",
    val category: String = "Dispensa",
    val quantity: Double = 1.0,
    val unit: String = "pezzi",
    val preferredBrand: String? = null,
    val planBEstimatedPrice: Double = 2.50,
    val checked: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "productName" to productName.trim().take(100),
        "category" to category.trim().take(60).ifBlank { "Dispensa" },
        "quantity" to quantity.coerceIn(0.1, 999.0),
        "unit" to unit.trim().take(30).ifBlank { "pezzi" },
        "preferredBrand" to preferredBrand?.trim()?.takeIf { it.isNotBlank() }?.take(80),
        "planBEstimatedPrice" to planBEstimatedPrice.coerceIn(0.0, 500.0),
        "checked" to checked,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null }.mapValues { it.value!! }
}

@Keep
@IgnoreExtraProperties
data class BrandDecision(
    @DocumentId val id: String = "",
    val userId: String = "",
    val itemKey: String = "",
    val brand: String = "",
    val chainSlug: String = "",
    val decisionType: String = "BRAND_CHOICE", // BRAND_CHOICE | SUBSTITUTION
    val originalBrand: String? = null,
    val approved: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "itemKey" to itemKey.take(120),
        "brand" to brand.take(80),
        "chainSlug" to chainSlug.take(60),
        "decisionType" to decisionType,
        "originalBrand" to originalBrand?.takeIf { it.isNotBlank() }?.take(80),
        "approved" to approved,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null }.mapValues { it.value!! }
}

@Keep
@IgnoreExtraProperties
data class FlyerOffer(
    @DocumentId val id: String = "",
    val userId: String = "",
    val chainSlug: String = "",
    val chainName: String = "",
    val storeArea: String = "",
    val productName: String = "",
    val brand: String = "",
    val category: String = "",
    val format: String = "",
    val unit: String = "",
    val price: Double = 0.0,
    val unitPrice: Double = 0.0,
    val startDate: String = "",
    val endDate: String = "",
    val conditions: String? = null,
    val pageNumber: Long = 1L,
    val approvalStatus: String = "APPROVED", // APPROVED | PENDING_REVIEW | REJECTED
    val demoData: Boolean = false,
    val demoSessionId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "chainSlug" to chainSlug.take(60),
        "chainName" to chainName.take(80),
        "storeArea" to storeArea.take(100),
        "productName" to productName.take(120),
        "brand" to brand.take(80),
        "category" to category.take(60),
        "format" to format.take(60),
        "unit" to unit.take(30),
        "price" to price.coerceIn(0.0, 2000.0),
        "unitPrice" to unitPrice.coerceIn(0.0, 5000.0),
        "startDate" to startDate.take(20),
        "endDate" to endDate.take(20),
        "conditions" to conditions?.takeIf { it.isNotBlank() }?.take(160),
        "pageNumber" to pageNumber.coerceIn(1L, 200L),
        "approvalStatus" to approvalStatus,
        "demoData" to demoData,
        "demoSessionId" to demoSessionId?.takeIf { it.isNotBlank() }?.take(80),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null }.mapValues { it.value!! }
}

@Keep
@IgnoreExtraProperties
data class GuardianReport(
    @DocumentId val id: String = "",
    val userId: String = "",
    val code: String = "",
    val name: String = "",
    val severity: String = "AVVISO", // BLOCCANTE | AVVISO | INFORMATIVO
    val triggerDesc: String = "",
    val contextDesc: String = "",
    val evidence: String = "",
    val aiDiagnosis: String = "",
    val perfectFix: String = "",
    val confidence: Long = 85L,
    val status: String = "NUOVO", // NUOVO | IN_REVISIONE | RISOLTO | IGNORATO
    val occurrences: Long = 1L,
    val chainName: String = "",
    val masterNote: String? = null,
    val demoSessionId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "code" to code.take(16),
        "name" to name.take(100),
        "severity" to severity,
        "triggerDesc" to triggerDesc.take(500),
        "contextDesc" to contextDesc.take(300),
        "evidence" to evidence.take(1000),
        "aiDiagnosis" to aiDiagnosis.take(1000),
        "perfectFix" to perfectFix.take(1000),
        "confidence" to confidence.coerceIn(0L, 100L),
        "status" to status,
        "occurrences" to occurrences.coerceIn(1L, 9999L),
        "chainName" to chainName.take(80),
        "masterNote" to masterNote?.takeIf { it.isNotBlank() }?.take(500),
        "demoSessionId" to demoSessionId?.takeIf { it.isNotBlank() }?.take(80),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    ).filterValues { it != null }.mapValues { it.value!! }
}

// --- Domain & GDO Dataset Models ---

data class GdoStoreRecord(
    val id: Int,
    val regione: String,
    val provincia: String,
    val citta: String,
    val insegna: String,
    val slugInsegna: String,
    val gruppo: String,
    val formato: String
)

data class FlyerSourceRecord(
    val id: Int,
    val insegna: String,
    val slugInsegna: String,
    val gruppo: String,
    val formato: String,
    val copertura: String,
    val tipologiaFonte: String,
    val urlVolantini: String,
    val richiedeSelezionePdv: Boolean,
    val embedIframeFriendly: Boolean,
    val noteTecniche: String
)

data class BariStoreMeta(
    val chainSlug: String,
    val chainName: String,
    val storeArea: String,
    val formato: String,
    val distanceKm: Double,
    val travelMinutes: Int,
    val startDate: String,
    val endDate: String
)

data class DemoPivotDataset(
    val stores: List<BariStoreMeta>,
    val offers: List<FlyerOffer>
)

data class ProductSuggestion(
    val productName: String,
    val category: String,
    val defaultUnit: String,
    val exampleBrands: String,
    val defaultPlanBPrice: Double
)

enum class MatchStatus {
    MATCHED_ORIGINAL,
    MATCHED_SUBSTITUTED,
    NEEDS_BRAND_CHOICE,
    NEEDS_SUBSTITUTION_APPROVAL,
    UNCOVERED_PLAN_B
}

data class MatchedItemBreakdown(
    val item: ShoppingItem,
    val selectedOffer: FlyerOffer?,
    val candidateOffers: List<FlyerOffer>,
    val status: MatchStatus,
    val effectiveUnitPricePerItem: Double,
    val lineCost: Double,
    val isEstimatedPlanB: Boolean,
    val statusLabel: String
)

data class ChainComparisonResult(
    val chainSlug: String,
    val chainName: String,
    val storeArea: String,
    val formato: String,
    val distanceKm: Double,
    val roundTripKm: Double,
    val travelMinutes: Int,
    val outOfRadius: Boolean,
    val flyerExpired: Boolean,
    val flyerValidRange: String,
    val groceryCost: Double,
    val planBEstimatedCost: Double,
    val fuelCost: Double,
    val realTotalCost: Double,
    val coveragePercent: Int,
    val matchedCount: Int,
    val totalItemsCount: Int,
    val pendingDecisionsCount: Int,
    val statusNote: String,
    val breakdowns: List<MatchedItemBreakdown>
)

data class PendingBrandPrompt(
    val itemKey: String,
    val productName: String,
    val preferredBrand: String?,
    val chainSlug: String,
    val chainName: String,
    val offer: FlyerOffer,
    val isSubstitution: Boolean
)

data class DemoCycleResult(
    val sessionId: String,
    val loadedOffersCount: Int,
    val guardiansTriggeredCount: Int,
    val cleanedOffersCount: Int,
    val residualDemoCount: Int,
    val verifiedClean: Boolean,
    val stepLog: List<String>
)
