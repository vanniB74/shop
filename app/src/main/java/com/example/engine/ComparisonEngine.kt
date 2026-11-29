package com.example.engine

import com.example.data.model.BariStoreMeta
import com.example.data.model.BrandDecision
import com.example.data.model.ChainComparisonResult
import com.example.data.model.FlyerOffer
import com.example.data.model.GuardianReport
import com.example.data.model.MatchStatus
import com.example.data.model.MatchedItemBreakdown
import com.example.data.model.PendingBrandPrompt
import com.example.data.model.ShoppingItem
import com.example.data.model.UserProfile
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

object ComparisonEngine {

    private val dateFormatter = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        isLenient = false
    }

    fun todayIso(): String = dateFormatter.format(Date())

    fun parseIsoDateMillis(isoDate: String): Long? {
        return try {
            synchronized(dateFormatter) {
                dateFormatter.parse(isoDate.trim())?.time
            }
        } catch (_: Exception) {
            null
        }
    }

    fun isFlyerActive(startDate: String, endDate: String, referenceIsoDate: String = todayIso()): Boolean {
        val start = parseIsoDateMillis(startDate) ?: return false
        val end = parseIsoDateMillis(endDate) ?: return false
        val ref = parseIsoDateMillis(referenceIsoDate) ?: return false
        if (end < start) return false
        return ref in start..end
    }

    fun calculateRoundTripFuelCost(
        oneWayDistanceKm: Double,
        consumptionLPer100Km: Double,
        fuelPricePerLiter: Double
    ): Double {
        if (oneWayDistanceKm <= 0.0 || consumptionLPer100Km <= 0.0 || fuelPricePerLiter <= 0.0) {
            return 0.0
        }
        val roundTripKm = oneWayDistanceKm * 2.0
        val liters = (roundTripKm / 100.0) * consumptionLPer100Km
        return round2(liters * fuelPricePerLiter)
    }

    fun normalizeKey(value: String): String {
        return value.lowercase(Locale.ITALIAN)
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
    }

    fun computeExpectedUnitPrice(price: Double, format: String): Double? {
        val f = format.lowercase(Locale.ITALIAN).replace(',', '.')
        val multiMatch = Regex("(\\d+)\\s*x\\s*(\\d+(?:\\.\\d+)?)\\s*(kg|g|l|litri|litro|ml|rotoli|pezzi|pz)").find(f)
        val singleMatch = Regex("(\\d+(?:\\.\\d+)?)\\s*(kg|g|l|litri|litro|ml|rotoli|pezzi|pz)").find(f)

        val totalBaseUnits: Double? = when {
            multiMatch != null -> {
                val count = multiMatch.groupValues[1].toDoubleOrNull() ?: return null
                val qty = multiMatch.groupValues[2].toDoubleOrNull() ?: return null
                val unit = multiMatch.groupValues[3]
                convertToCanonicalUnits(count * qty, unit)
            }
            singleMatch != null -> {
                val qty = singleMatch.groupValues[1].toDoubleOrNull() ?: return null
                val unit = singleMatch.groupValues[2]
                convertToCanonicalUnits(qty, unit)
            }
            else -> null
        }

        if (totalBaseUnits == null || totalBaseUnits <= 0.0) return null
        return round2(price / totalBaseUnits)
    }

    private fun convertToCanonicalUnits(qty: Double, unit: String): Double? {
        return when (unit) {
            "kg", "l", "litri", "litro", "rotoli", "pezzi", "pz" -> qty
            "g", "ml" -> qty / 1000.0
            else -> null
        }
    }

    fun compareStores(
        items: List<ShoppingItem>,
        offers: List<FlyerOffer>,
        storesMeta: List<BariStoreMeta>,
        decisions: List<BrandDecision>,
        profile: UserProfile,
        referenceIsoDate: String = todayIso()
    ): Pair<List<ChainComparisonResult>, List<PendingBrandPrompt>> {
        val activeItems = items.filter { !it.checked && it.quantity > 0.0 }
        val decisionMap = decisions.associateBy {
            "${normalizeKey(it.itemKey)}|${it.chainSlug}|${normalizeKey(it.brand)}"
        }
        val prompts = mutableListOf<PendingBrandPrompt>()
        val results = mutableListOf<ChainComparisonResult>()

        val approvedOffers = offers.filter { it.approvalStatus == "APPROVED" }

        for (store in storesMeta) {
            val outOfRadius = store.distanceKm > profile.radiusKm
            val chainOffers = approvedOffers.filter { it.chainSlug == store.chainSlug }
            val validDateOffers = chainOffers.filter { isFlyerActive(it.startDate, it.endDate, referenceIsoDate) }
            val flyerExpired = chainOffers.isNotEmpty() && validDateOffers.isEmpty() ||
                (chainOffers.isEmpty() && !isFlyerActive(store.startDate, store.endDate, referenceIsoDate))

            val validRange = if (validDateOffers.isNotEmpty()) {
                val first = validDateOffers.first()
                "${first.startDate} → ${first.endDate}"
            } else {
                "${store.startDate} → ${store.endDate}"
            }

            if (flyerExpired) {
                results += ChainComparisonResult(
                    chainSlug = store.chainSlug,
                    chainName = store.chainName,
                    storeArea = store.storeArea,
                    formato = store.formato,
                    distanceKm = store.distanceKm,
                    roundTripKm = round2(store.distanceKm * 2.0),
                    travelMinutes = store.travelMinutes * 2,
                    outOfRadius = outOfRadius,
                    flyerExpired = true,
                    flyerValidRange = validRange,
                    groceryCost = 0.0,
                    planBEstimatedCost = 0.0,
                    fuelCost = calculateRoundTripFuelCost(
                        store.distanceKm,
                        profile.fuelConsumptionLPer100Km,
                        profile.fuelPricePerLiter
                    ),
                    realTotalCost = 0.0,
                    coveragePercent = 0,
                    matchedCount = 0,
                    totalItemsCount = activeItems.size,
                    pendingDecisionsCount = 0,
                    statusNote = "Volantino scaduto il ${store.endDate}: escluso automaticamente dal confronto.",
                    breakdowns = emptyList()
                )
                continue
            }

            val breakdowns = mutableListOf<MatchedItemBreakdown>()
            var groceryCost = 0.0
            var planBCost = 0.0
            var matchedCount = 0
            var pendingCount = 0

            for (item in activeItems) {
                val itemKey = normalizeKey(item.productName)
                val matchingOffers = validDateOffers.filter { offer ->
                    val offerKey = normalizeKey(offer.productName)
                    offerKey == itemKey ||
                        offerKey.contains(itemKey) ||
                        itemKey.contains(offerKey)
                }

                if (matchingOffers.isEmpty()) {
                    val estTotal = if (profile.planBEnabled) round2(item.planBEstimatedPrice * item.quantity) else 0.0
                    planBCost += estTotal
                    breakdowns += MatchedItemBreakdown(
                        item = item,
                        selectedOffer = null,
                        candidateOffers = emptyList(),
                        status = MatchStatus.UNCOVERED_PLAN_B,
                        effectiveUnitPricePerItem = if (profile.planBEnabled) item.planBEstimatedPrice else 0.0,
                        lineCost = estTotal,
                        isEstimatedPlanB = profile.planBEnabled,
                        statusLabel = if (profile.planBEnabled) "Stima Piano B (non in volantino)" else "Non presente nel volantino"
                    )
                    continue
                }

                val preferred = item.preferredBrand?.trim()?.takeIf { it.isNotBlank() }
                val exactBrandOffer = if (preferred != null) {
                    matchingOffers.firstOrNull {
                        it.brand.equals(preferred, ignoreCase = true)
                    }
                } else null

                if (preferred == null) {
                    if (matchingOffers.size == 1) {
                        val singleOffer = matchingOffers.first()
                        val key = "$itemKey|${store.chainSlug}|${normalizeKey(singleOffer.brand)}"
                        val decision = decisionMap[key]
                        if (decision == null || decision.approved) {
                            val lineTotal = round2(singleOffer.price * item.quantity)
                            groceryCost += lineTotal
                            matchedCount++
                            breakdowns += MatchedItemBreakdown(
                                item = item,
                                selectedOffer = singleOffer,
                                candidateOffers = matchingOffers,
                                status = MatchStatus.MATCHED_ORIGINAL,
                                effectiveUnitPricePerItem = singleOffer.price,
                                lineCost = lineTotal,
                                isEstimatedPlanB = false,
                                statusLabel = "${singleOffer.brand} · ${singleOffer.format}"
                            )
                        } else {
                            val estTotal = if (profile.planBEnabled) round2(item.planBEstimatedPrice * item.quantity) else 0.0
                            planBCost += estTotal
                            breakdowns += MatchedItemBreakdown(
                                item = item,
                                selectedOffer = singleOffer,
                                candidateOffers = matchingOffers,
                                status = MatchStatus.UNCOVERED_PLAN_B,
                                effectiveUnitPricePerItem = item.planBEstimatedPrice,
                                lineCost = estTotal,
                                isEstimatedPlanB = profile.planBEnabled,
                                statusLabel = "Marca ${singleOffer.brand} esclusa dall'utente"
                            )
                        }
                    } else {
                        // Multiple brands available: check user Yes/No brand decisions
                        val approvedCandidate = matchingOffers.firstOrNull { offer ->
                            val key = "$itemKey|${store.chainSlug}|${normalizeKey(offer.brand)}"
                            decisionMap[key]?.approved == true
                        }
                        if (approvedCandidate != null) {
                            val lineTotal = round2(approvedCandidate.price * item.quantity)
                            groceryCost += lineTotal
                            matchedCount++
                            breakdowns += MatchedItemBreakdown(
                                item = item,
                                selectedOffer = approvedCandidate,
                                candidateOffers = matchingOffers,
                                status = MatchStatus.MATCHED_ORIGINAL,
                                effectiveUnitPricePerItem = approvedCandidate.price,
                                lineCost = lineTotal,
                                isEstimatedPlanB = false,
                                statusLabel = "${approvedCandidate.brand} scelta · ${approvedCandidate.format}"
                            )
                        } else {
                            // Prompt user to choose Yes/No among available brands; fallback to cheapest if all undecided?
                            // Rule: "mostra: l'utente risponde sì/no per ogni marca"
                            val cheapest = matchingOffers.minBy { it.unitPrice.takeIf { p -> p > 0 } ?: it.price }
                            pendingCount++
                            prompts += PendingBrandPrompt(
                                itemKey = itemKey,
                                productName = item.productName,
                                preferredBrand = null,
                                chainSlug = store.chainSlug,
                                chainName = store.chainName,
                                offer = cheapest,
                                isSubstitution = false
                            )
                            val lineTotal = round2(cheapest.price * item.quantity)
                            groceryCost += lineTotal
                            matchedCount++
                            breakdowns += MatchedItemBreakdown(
                                item = item,
                                selectedOffer = cheapest,
                                candidateOffers = matchingOffers,
                                status = MatchStatus.NEEDS_BRAND_CHOICE,
                                effectiveUnitPricePerItem = cheapest.price,
                                lineCost = lineTotal,
                                isEstimatedPlanB = false,
                                statusLabel = "Da confermare marca (${cheapest.brand})"
                            )
                        }
                    }
                } else if (exactBrandOffer != null) {
                    val lineTotal = round2(exactBrandOffer.price * item.quantity)
                    groceryCost += lineTotal
                    matchedCount++
                    breakdowns += MatchedItemBreakdown(
                        item = item,
                        selectedOffer = exactBrandOffer,
                        candidateOffers = matchingOffers,
                        status = MatchStatus.MATCHED_ORIGINAL,
                        effectiveUnitPricePerItem = exactBrandOffer.price,
                        lineCost = lineTotal,
                        isEstimatedPlanB = false,
                        statusLabel = "${exactBrandOffer.brand} richiesta · ${exactBrandOffer.format}"
                    )
                } else {
                    // Preferred brand missing -> check explicit substitution authorization (Guardian G4!)
                    val candidate = matchingOffers.minBy { it.unitPrice.takeIf { p -> p > 0 } ?: it.price }
                    val key = "$itemKey|${store.chainSlug}|${normalizeKey(candidate.brand)}"
                    val decision = decisionMap[key]
                    if (decision != null && decision.approved) {
                        val lineTotal = round2(candidate.price * item.quantity)
                        groceryCost += lineTotal
                        matchedCount++
                        breakdowns += MatchedItemBreakdown(
                            item = item,
                            selectedOffer = candidate,
                            candidateOffers = matchingOffers,
                            status = MatchStatus.MATCHED_SUBSTITUTED,
                            effectiveUnitPricePerItem = candidate.price,
                            lineCost = lineTotal,
                            isEstimatedPlanB = false,
                            statusLabel = "Sostituto approvato: ${candidate.brand} (al posto di $preferred)"
                        )
                    } else {
                        // Guardian G4: NEVER include unapproved substitution in totals!
                        if (decision == null) {
                            pendingCount++
                            prompts += PendingBrandPrompt(
                                itemKey = itemKey,
                                productName = item.productName,
                                preferredBrand = preferred,
                                chainSlug = store.chainSlug,
                                chainName = store.chainName,
                                offer = candidate,
                                isSubstitution = true
                            )
                        }
                        val estTotal = if (profile.planBEnabled) round2(item.planBEstimatedPrice * item.quantity) else 0.0
                        planBCost += estTotal
                        breakdowns += MatchedItemBreakdown(
                            item = item,
                            selectedOffer = candidate,
                            candidateOffers = matchingOffers,
                            status = MatchStatus.NEEDS_SUBSTITUTION_APPROVAL,
                            effectiveUnitPricePerItem = item.planBEstimatedPrice,
                            lineCost = estTotal,
                            isEstimatedPlanB = profile.planBEnabled,
                            statusLabel = "Manca $preferred · Sostituto ${candidate.brand} in attesa di approvazione"
                        )
                    }
                }
            }

            val fuelCost = calculateRoundTripFuelCost(
                oneWayDistanceKm = store.distanceKm,
                consumptionLPer100Km = profile.fuelConsumptionLPer100Km,
                fuelPricePerLiter = profile.fuelPricePerLiter
            )
            val coveragePercent = if (activeItems.isEmpty()) 0 else ((matchedCount.toDouble() / activeItems.size) * 100.0).roundToInt()
            val realTotalCost = round2(groceryCost + planBCost + fuelCost)

            val note = when {
                outOfRadius -> "Oltre il raggio di ${profile.radiusKm} km impostato (${store.distanceKm} km)"
                pendingCount > 0 -> "$pendingCount scelte marca o sostituzioni da confermare"
                else -> "Volantino attivo e verificato"
            }

            results += ChainComparisonResult(
                chainSlug = store.chainSlug,
                chainName = store.chainName,
                storeArea = store.storeArea,
                formato = store.formato,
                distanceKm = store.distanceKm,
                roundTripKm = round2(store.distanceKm * 2.0),
                travelMinutes = store.travelMinutes * 2,
                outOfRadius = outOfRadius,
                flyerExpired = false,
                flyerValidRange = validRange,
                groceryCost = round2(groceryCost),
                planBEstimatedCost = round2(planBCost),
                fuelCost = fuelCost,
                realTotalCost = realTotalCost,
                coveragePercent = coveragePercent,
                matchedCount = matchedCount,
                totalItemsCount = activeItems.size,
                pendingDecisionsCount = pendingCount,
                statusNote = note,
                breakdowns = breakdowns
            )
        }

        // Rank active, in-radius stores first by highest coverage tier then lowest real total cost
        val sorted = results.sortedWith(
            compareBy<ChainComparisonResult> { it.flyerExpired }
                .thenBy { it.outOfRadius }
                .thenByDescending { it.coveragePercent }
                .thenBy { it.realTotalCost }
        )

        return sorted to prompts.distinctBy { "${it.itemKey}|${it.chainSlug}|${it.offer.brand}" }
    }

    fun runGuardianAudit(
        userId: String,
        items: List<ShoppingItem>,
        offers: List<FlyerOffer>,
        storesMeta: List<BariStoreMeta>,
        comparisonResults: List<ChainComparisonResult>,
        profile: UserProfile,
        referenceIsoDate: String = todayIso(),
        demoSessionId: String? = null
    ): List<GuardianReport> {
        val reports = mutableListOf<GuardianReport>()

        // G1 - Quantità e unità
        items.filter { it.quantity <= 0.0 || it.unit.isBlank() }.forEach { badItem ->
            reports += GuardianReport(
                userId = userId,
                code = "G1",
                name = "Quantità e unità",
                severity = "AVVISO",
                triggerDesc = "Quantità <= 0 o unità mancante per '${badItem.productName}' (${badItem.quantity} ${badItem.unit})",
                contextDesc = "Lista della spesa utente",
                evidence = "Voce=${badItem.productName}, quantity=${badItem.quantity}, unit='${badItem.unit}'",
                aiDiagnosis = "Una voce con quantità nulla o unità vuota altera il calcolo totale della spesa.",
                perfectFix = "Imposta quantità a 1.0 e unità coerente.",
                confidence = 99L,
                status = "NUOVO",
                occurrences = 1L,
                chainName = "Lista Utente",
                demoSessionId = demoSessionId
            )
        }

        // G2 - Completezza riga & G3 - Validità date & G6 - Coerenza prezzi
        offers.forEach { offer ->
            if (offer.price <= 0.0 || offer.format.isBlank() || offer.unit.isBlank() || offer.unitPrice <= 0.0) {
                reports += GuardianReport(
                    userId = userId,
                    code = "G2",
                    name = "Completezza riga volantino",
                    severity = "BLOCCANTE",
                    triggerDesc = "Campi obbligatori mancanti su '${offer.productName}' (${offer.chainName})",
                    contextDesc = "${offer.chainName} · Pagina ${offer.pageNumber}",
                    evidence = "price=${offer.price}, format='${offer.format}', unit='${offer.unit}', unitPrice=${offer.unitPrice}",
                    aiDiagnosis = "Riga incompleta dal volantino: senza prezzo unitario o formato il confronto non è paragonabile.",
                    perfectFix = "Rimuovi dalla pubblicazione finché prezzo e formato non sono completi.",
                    confidence = 98L,
                    status = "NUOVO",
                    occurrences = 1L,
                    chainName = offer.chainName,
                    demoSessionId = demoSessionId
                )
            }

            val startMs = parseIsoDateMillis(offer.startDate)
            val endMs = parseIsoDateMillis(offer.endDate)
            if (startMs == null || endMs == null || endMs < startMs) {
                reports += GuardianReport(
                    userId = userId,
                    code = "G3",
                    name = "Validità date volantino",
                    severity = "BLOCCANTE",
                    triggerDesc = "Date mancanti o inverted (${offer.startDate} -> ${offer.endDate})",
                    contextDesc = "${offer.chainName} · Pagina ${offer.pageNumber}",
                    evidence = "startDate=${offer.startDate}, endDate=${offer.endDate}",
                    aiDiagnosis = "L'intervallo di validità del volantino è incoerente.",
                    perfectFix = "Correggi data fine >= data inizio.",
                    confidence = 99L,
                    status = "NUOVO",
                    occurrences = 1L,
                    chainName = offer.chainName,
                    demoSessionId = demoSessionId
                )
            } else if (!isFlyerActive(offer.startDate, offer.endDate, referenceIsoDate)) {
                reports += GuardianReport(
                    userId = userId,
                    code = "G13",
                    name = "Volantino scaduto escluso",
                    severity = "BLOCCANTE",
                    triggerDesc = "Offerta scaduta (${offer.endDate} < $referenceIsoDate) su ${offer.chainName}",
                    contextDesc = "${offer.chainName} · ${offer.productName}",
                    evidence = "Validità ${offer.startDate}..${offer.endDate}; oggi=$referenceIsoDate",
                    aiDiagnosis = "Il volantino è scaduto: l'insegna viene esclusa automaticamente dal confronto.",
                    perfectFix = "Archivia offerte scadute e acquisisci il nuovo volantino settimanale.",
                    confidence = 100L,
                    status = "NUOVO",
                    occurrences = 1L,
                    chainName = offer.chainName,
                    demoSessionId = demoSessionId
                )
            }

            val expectedUnit = computeExpectedUnitPrice(offer.price, offer.format)
            if (expectedUnit != null && offer.unitPrice > 0.0 && abs(expectedUnit - offer.unitPrice) > 0.25) {
                reports += GuardianReport(
                    userId = userId,
                    code = "G6",
                    name = "Coerenza prezzo al chilo/litro",
                    severity = "AVVISO",
                    triggerDesc = "Prezzo unitario dichiarato ${offer.unitPrice}€ diverso da ${expectedUnit}€ per ${offer.format}",
                    contextDesc = "${offer.chainName} · Pagina ${offer.pageNumber} · ${offer.productName}",
                    evidence = "${offer.productName} (${offer.brand}) ${offer.format} a ${offer.price}€ -> unitPrice=${offer.unitPrice}€ vs atteso=${expectedUnit}€",
                    aiDiagnosis = "Possibile errore OCR sul prezzo al kg/L o copia del prezzo a confezione.",
                    perfectFix = "Aggiorna unitPrice a $expectedUnit €/${offer.unit}.",
                    confidence = 94L,
                    status = "NUOVO",
                    occurrences = 1L,
                    chainName = offer.chainName,
                    demoSessionId = demoSessionId
                )
            }
        }

        // G7 - Verifica indipendente calcolo totale & G9 - Distanza fuori raggio
        comparisonResults.forEach { res ->
            if (!res.flyerExpired) {
                val recomputedLines = round2(res.breakdowns.sumOf { it.lineCost })
                val expectedGroceryAndPlanB = round2(res.groceryCost + res.planBEstimatedCost)
                if (abs(recomputedLines - expectedGroceryAndPlanB) > 0.02) {
                    reports += GuardianReport(
                        userId = userId,
                        code = "G7",
                        name = "Verifica indipendente calcolo",
                        severity = "BLOCCANTE",
                        triggerDesc = "Discrepanza tra somma righe ($recomputedLines€) e totale ($expectedGroceryAndPlanB€)",
                        contextDesc = res.chainName,
                        evidence = "recomputed=$recomputedLines, shown=$expectedGroceryAndPlanB",
                        aiDiagnosis = "Differenza di arrotondamento o moltiplicatore quantità.",
                        perfectFix = "Ricalcola totali usando somma esatta delle righe approvate.",
                        confidence = 100L,
                        status = "NUOVO",
                        occurrences = 1L,
                        chainName = res.chainName,
                        demoSessionId = demoSessionId
                    )
                }
            }
            if (res.outOfRadius) {
                reports += GuardianReport(
                    userId = userId,
                    code = "G9",
                    name = "Distanza fuori raggio",
                    severity = "AVVISO",
                    triggerDesc = "${res.chainName} dista ${res.distanceKm} km (raggio utente ${profile.radiusKm} km)",
                    contextDesc = "${res.storeArea} · A/R ${res.roundTripKm} km",
                    evidence = "distanceKm=${res.distanceKm} > radiusKm=${profile.radiusKm}",
                    aiDiagnosis = "Il punto vendita supera il raggio configurato nelle impostazioni.",
                    perfectFix = "Escludi automaticamente o amplia il raggio nelle Impostazioni.",
                    confidence = 95L,
                    status = "NUOVO",
                    occurrences = 1L,
                    chainName = res.chainName,
                    demoSessionId = demoSessionId
                )
            }
        }

        // Deduplicate by (code + chainName + triggerDesc) with occurrence counter
        return reports
            .groupBy { "${it.code}|${it.chainName}|${it.triggerDesc.take(60)}" }
            .map { (_, group) ->
                group.first().copy(occurrences = group.size.toLong())
            }
    }

    fun round2(value: Double): Double = (value * 100.0).roundToInt() / 100.0
}
