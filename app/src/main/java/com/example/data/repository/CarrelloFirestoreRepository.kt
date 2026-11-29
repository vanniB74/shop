package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.data.model.BrandDecision
import com.example.data.model.DemoCycleResult
import com.example.data.model.FlyerOffer
import com.example.data.model.GuardianReport
import com.example.data.model.ShoppingItem
import com.example.data.model.UserProfile
import com.example.engine.ComparisonEngine
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CarrelloFirestoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Accesso Google richiesto prima di accedere ai dati.")
    }

    private fun unwrapFirestoreCatch(error: Throwable, op: OperationType, path: String, uid: String): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val toLog = firestoreError ?: (error as? Exception)
        if (toLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(toLog, op, path)
        }
        throw error
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> unwrapFirestoreCatch(error, OperationType.GET, path, uid) }
        )
    }

    suspend fun ensureUserProfileExists(
        userId: String,
        displayName: String,
        email: String?
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val profile = UserProfile(
                    userId = uid,
                    displayName = displayName.ifBlank { "Famiglia Bari" },
                    email = email
                )
                docRef.set(profile.toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSettings(
        userId: String,
        homeAddress: String,
        radiusKm: Long,
        fuelConsumptionLPer100Km: Double,
        fuelPricePerLiter: Double,
        planBEnabled: Boolean,
        subscriptionTier: String
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val validRadius = if (radiusKm in listOf(10L, 15L, 20L, 30L)) radiusKm else 15L
            val validTier = if (subscriptionTier in listOf("FREE_TRIAL", "PRO_MENSILE", "PRO_ANNUALE")) subscriptionTier else "FREE_TRIAL"
            db.collection("users").document(uid).update(
                mapOf(
                    "homeAddress" to homeAddress.trim().take(160).ifBlank { "Via Sparano da Bari, 70121 Bari" },
                    "radiusKm" to validRadius,
                    "fuelConsumptionLPer100Km" to fuelConsumptionLPer100Km.coerceIn(1.0, 30.0),
                    "fuelPricePerLiter" to fuelPricePerLiter.coerceIn(0.5, 5.0),
                    "planBEnabled" to planBEnabled,
                    "subscriptionTier" to validTier,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeShoppingItems(userId: String): Flow<List<ShoppingItem>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/shopping_items"
        emitAll(
            db.collection("users").document(uid).collection("shopping_items")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ShoppingItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .catch { error -> unwrapFirestoreCatch(error, OperationType.LIST, path, uid) }
        )
    }

    suspend fun addShoppingItem(userId: String, item: ShoppingItem): Result<Unit> {
        var path = "users/$userId/shopping_items"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(item.productName.isNotBlank()) { "Il nome del prodotto non può essere vuoto" }
            require(item.quantity > 0.0) { "La quantità deve essere maggiore di zero" }
            val docRef = db.collection("users").document(uid).collection("shopping_items").document()
            path = docRef.path
            docRef.set(item.copy(userId = uid).toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateShoppingItemQuantity(userId: String, itemId: String, quantity: Double, checked: Boolean): Result<Unit> {
        val path = "users/$userId/shopping_items/$itemId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(itemId.isNotBlank())
            db.document(path).update(
                mapOf(
                    "quantity" to quantity.coerceIn(0.1, 999.0),
                    "checked" to checked,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteShoppingItem(userId: String, itemId: String): Result<Unit> {
        val path = "users/$userId/shopping_items/$itemId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(itemId.isNotBlank())
            db.document(path).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeBrandDecisions(userId: String): Flow<List<BrandDecision>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/brand_decisions"
        emitAll(
            db.collection("users").document(uid).collection("brand_decisions")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(BrandDecision::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> unwrapFirestoreCatch(error, OperationType.LIST, path, uid) }
        )
    }

    suspend fun saveBrandDecision(userId: String, decision: BrandDecision): Result<Unit> {
        val docId = "${ComparisonEngine.normalizeKey(decision.itemKey)}_${decision.chainSlug}_${ComparisonEngine.normalizeKey(decision.brand)}"
            .take(120)
            .ifBlank { "dec_${System.currentTimeMillis()}" }
        val path = "users/$userId/brand_decisions/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docRef = db.collection("users").document(uid).collection("brand_decisions").document(docId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "approved" to decision.approved,
                    "decisionType" to decision.decisionType,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                decision.originalBrand?.takeIf { it.isNotBlank() }?.let { updates["originalBrand"] = it.take(80) }
                docRef.update(updates).await()
            } else {
                docRef.set(decision.copy(userId = uid).toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeWorkspaceFlyers(userId: String): Flow<List<FlyerOffer>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/workspace_flyers"
        emitAll(
            db.collection("users").document(uid).collection("workspace_flyers")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(FlyerOffer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> unwrapFirestoreCatch(error, OperationType.LIST, path, uid) }
        )
    }

    fun observePublishedFlyers(userId: String): Flow<List<FlyerOffer>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "published_flyers"
        emitAll(
            db.collection("published_flyers")
                .whereEqualTo("approvalStatus", "APPROVED")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(FlyerOffer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> unwrapFirestoreCatch(error, OperationType.LIST, path, uid) }
        )
    }

    suspend fun saveWorkspaceFlyerOffer(userId: String, offer: FlyerOffer): Result<Unit> {
        var path = "users/$userId/workspace_flyers"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docRef = if (offer.id.isNotBlank()) {
                db.collection("users").document(uid).collection("workspace_flyers").document(offer.id)
            } else {
                db.collection("users").document(uid).collection("workspace_flyers").document()
            }
            path = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "productName" to offer.productName.take(120),
                    "brand" to offer.brand.take(80),
                    "category" to offer.category.take(60),
                    "format" to offer.format.take(60),
                    "unit" to offer.unit.take(30),
                    "price" to offer.price.coerceIn(0.0, 2000.0),
                    "unitPrice" to offer.unitPrice.coerceIn(0.0, 5000.0),
                    "startDate" to offer.startDate.take(20),
                    "endDate" to offer.endDate.take(20),
                    "pageNumber" to offer.pageNumber.coerceIn(1L, 200L),
                    "approvalStatus" to offer.approvalStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                offer.conditions?.takeIf { it.isNotBlank() }?.let { updates["conditions"] = it.take(160) }
                docRef.update(updates).await()
            } else {
                docRef.set(offer.copy(userId = uid).toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun publishOfferToGlobalCatalog(userId: String, offer: FlyerOffer): Result<Unit> {
        val path = "published_flyers"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docRef = db.collection("published_flyers").document()
            docRef.set(
                offer.copy(
                    userId = uid,
                    approvalStatus = "APPROVED",
                    demoData = false,
                    demoSessionId = null
                ).toCreateMap()
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeGuardianReports(userId: String): Flow<List<GuardianReport>> = flow {
        val uid = requireUserId()
        check(uid == userId)
        val path = "users/$uid/guardian_reports"
        emitAll(
            db.collection("users").document(uid).collection("guardian_reports")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(GuardianReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(
                            compareBy<GuardianReport> {
                                when (it.severity) {
                                    "BLOCCANTE" -> 0
                                    "AVVISO" -> 1
                                    else -> 2
                                }
                            }.thenByDescending { it.createdAt?.seconds ?: 0L }
                        )
                }
                .catch { error -> unwrapFirestoreCatch(error, OperationType.LIST, path, uid) }
        )
    }

    suspend fun saveGuardianReport(userId: String, report: GuardianReport): Result<Unit> {
        val docId = "${report.code}_${ComparisonEngine.normalizeKey(report.chainName)}_${ComparisonEngine.normalizeKey(report.triggerDesc).take(32)}"
            .take(120)
        val path = "users/$userId/guardian_reports/$docId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docRef = db.collection("users").document(uid).collection("guardian_reports").document(docId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                val updates = mutableMapOf<String, Any>(
                    "aiDiagnosis" to report.aiDiagnosis.take(1000),
                    "perfectFix" to report.perfectFix.take(1000),
                    "confidence" to report.confidence.coerceIn(0L, 100L),
                    "status" to report.status,
                    "occurrences" to report.occurrences.coerceIn(1L, 9999L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                report.masterNote?.takeIf { it.isNotBlank() }?.let { updates["masterNote"] = it.take(500) }
                docRef.update(updates).await()
            } else {
                docRef.set(report.copy(userId = uid).toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateGuardianStatus(
        userId: String,
        reportId: String,
        newStatus: String,
        masterNote: String? = null,
        aiDiagnosis: String? = null,
        perfectFix: String? = null,
        confidence: Long? = null
    ): Result<Unit> {
        val path = "users/$userId/guardian_reports/$reportId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(reportId.isNotBlank())
            val updates = mutableMapOf<String, Any>(
                "status" to newStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            masterNote?.takeIf { it.isNotBlank() }?.let { updates["masterNote"] = it.take(500) }
            aiDiagnosis?.takeIf { it.isNotBlank() }?.let { updates["aiDiagnosis"] = it.take(1000) }
            perfectFix?.takeIf { it.isNotBlank() }?.let { updates["perfectFix"] = it.take(1000) }
            confidence?.let { updates["confidence"] = it.coerceIn(0L, 100L) }
            db.document(path).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // Loads active demo offers into workspace (marked demoData = true) so user can test Bari comparison
    suspend fun loadDemoOffersIntoWorkspace(userId: String, offers: List<FlyerOffer>): Result<Int> {
        val path = "users/$userId/workspace_flyers"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val col = db.collection("users").document(uid).collection("workspace_flyers")
            val existingDemo = col.whereEqualTo("demoData", true).get().await()
            val batch = db.batch()
            existingDemo.documents.forEach { batch.delete(it.reference) }
            offers.forEachIndexed { idx, offer ->
                val ref = col.document("demo_${offer.chainSlug}_$idx")
                batch.set(ref, offer.copy(userId = uid, demoData = true).toCreateMap())
            }
            batch.commit().await()
            Result.success(offers.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // Runs the mandatory 5-step isolated Demo Pivot cycle (Load -> Execute -> Verify -> Clean -> Final G14 check)
    suspend fun runIsolatedDemoPivotCycle(
        userId: String,
        assetRepository: GdoAssetRepository,
        profile: UserProfile,
        keepLoadedForPreview: Boolean = false
    ): Result<DemoCycleResult> {
        val sessionId = "demo_sess_${System.currentTimeMillis()}"
        val basePath = "users/$userId/workspace_flyers"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val stepLog = mutableListOf<String>()

            // Step 1: Load from external pivot table
            val dataset = assetRepository.loadDemoPivotDataset(uid, sessionId)
            val flyerCol = db.collection("users").document(uid).collection("workspace_flyers")
            val loadBatch = db.batch()
            dataset.offers.forEachIndexed { idx, offer ->
                val ref = flyerCol.document("${sessionId}_$idx")
                loadBatch.set(ref, offer.toCreateMap())
            }
            loadBatch.commit().await()
            stepLog += "1. CARICA: ${dataset.offers.size} righe demo da demo_pivot_table.json (sessione $sessionId)"

            // Step 2: Execute comparison on isolated demo session rows only
            val sessionSnapshots = flyerCol.whereEqualTo("demoSessionId", sessionId).get().await()
            val sessionOffers = sessionSnapshots.toObjects(FlyerOffer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val sampleItems = listOf(
                ShoppingItem(userId = uid, productName = "Olio extravergine di oliva", category = "Condimenti", quantity = 2.0, unit = "L", preferredBrand = "De Santis", planBEstimatedPrice = 8.50),
                ShoppingItem(userId = uid, productName = "Pasta di semola (spaghetti)", category = "Pasta e riso", quantity = 3.0, unit = "500 g", planBEstimatedPrice = 1.15),
                ShoppingItem(userId = uid, productName = "Passata di pomodoro", category = "Conserve", quantity = 2.0, unit = "700 g", planBEstimatedPrice = 1.35)
            )
            val (results, _) = ComparisonEngine.compareStores(
                items = sampleItems,
                offers = sessionOffers,
                storesMeta = dataset.stores,
                decisions = emptyList(),
                profile = profile,
                referenceIsoDate = "2026-11-29"
            )
            stepLog += "2. ESEGUI: Confronto isolato su ${results.size} insegne di Bari"

            // Step 3: Verify Guardians (expects G6 price anomaly and G13 expired Eurospin flyer)
            val guardians = ComparisonEngine.runGuardianAudit(
                userId = uid,
                items = sampleItems,
                offers = sessionOffers,
                storesMeta = dataset.stores,
                comparisonResults = results,
                profile = profile,
                referenceIsoDate = "2026-11-29",
                demoSessionId = sessionId
            )
            stepLog += "3. VERIFICA: Rilevati ${guardians.size} Guardian (${guardians.joinToString { it.code }})"

            // Step 4: Extract and Clean all demo session rows
            var cleanedCount = 0
            if (!keepLoadedForPreview) {
                val cleanupBatch = db.batch()
                sessionSnapshots.documents.forEach {
                    cleanupBatch.delete(it.reference)
                    cleanedCount++
                }
                cleanupBatch.commit().await()
                stepLog += "4. ESTRAI E PULISCI: Rimossi $cleanedCount record demo della sessione $sessionId"
            } else {
                stepLog += "4. ANTEPRIMA ATTIVA: Dati demo mantenuti su richiesta Master (marcati demoData=true)"
            }

            // Step 5: Final verification check (G14)
            val residual = flyerCol.whereEqualTo("demoSessionId", sessionId).get().await().size()
            val verifiedClean = keepLoadedForPreview || residual == 0
            stepLog += if (verifiedClean) {
                "5. CONTROLLO FINALE (G14): OK — nessuna traccia residua della sessione $sessionId"
            } else {
                "5. CONTROLLO FINALE (G14): BLOCCANTE — trovati $residual record residui!"
            }

            Result.success(
                DemoCycleResult(
                    sessionId = sessionId,
                    loadedOffersCount = dataset.offers.size,
                    guardiansTriggeredCount = guardians.size,
                    cleanedOffersCount = cleanedCount,
                    residualDemoCount = residual,
                    verifiedClean = verifiedClean,
                    stepLog = stepLog
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, basePath)
            Result.failure(e)
        }
    }

    suspend fun clearAllDemoData(userId: String): Result<Int> {
        val path = "users/$userId/workspace_flyers"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val col = db.collection("users").document(uid).collection("workspace_flyers")
            val demoDocs = col.whereEqualTo("demoData", true).get().await()
            val batch = db.batch()
            demoDocs.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
            Result.success(demoDocs.size())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
