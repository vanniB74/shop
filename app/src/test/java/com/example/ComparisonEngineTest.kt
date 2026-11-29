package com.example

import com.example.data.model.BariStoreMeta
import com.example.data.model.BrandDecision
import com.example.data.model.FlyerOffer
import com.example.data.model.MatchStatus
import com.example.data.model.ShoppingItem
import com.example.data.model.UserProfile
import com.example.engine.ComparisonEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ComparisonEngineTest {

    private val defaultProfile = UserProfile(
        userId = "u1",
        displayName = "Test",
        homeAddress = "Bari Centro",
        radiusKm = 15L,
        fuelConsumptionLPer100Km = 6.5,
        fuelPricePerLiter = 1.80,
        planBEnabled = true
    )

    @Test
    fun `fuel cost computes round trip accurately`() {
        // 10 km one-way = 20 km round trip; 20/100 * 6.5 L * 1.80 = 2.34 €
        val cost = ComparisonEngine.calculateRoundTripFuelCost(10.0, 6.5, 1.80)
        assertEquals(2.34, cost, 0.001)
    }

    @Test
    fun `expired flyer is excluded from comparison and flagged by G13`() {
        val stores = listOf(
            BariStoreMeta("eurospin", "Eurospin Bari", "Carbonara", "Hard Discount", 5.0, 12, "2026-11-01", "2026-11-15"),
            BariStoreMeta("conad", "Conad Bari", "Poggiofranco", "Supermercato", 3.0, 8, "2026-11-24", "2026-12-06")
        )
        val offers = listOf(
            FlyerOffer(chainSlug = "eurospin", chainName = "Eurospin Bari", storeArea = "Carbonara", productName = "Olio extravergine di oliva", brand = "Amo Essere", category = "Condimenti", format = "1 litro", unit = "L", price = 4.99, unitPrice = 4.99, startDate = "2026-11-01", endDate = "2026-11-15", pageNumber = 1, approvalStatus = "APPROVED"),
            FlyerOffer(chainSlug = "conad", chainName = "Conad Bari", storeArea = "Poggiofranco", productName = "Olio extravergine di oliva", brand = "Pantaleo", category = "Condimenti", format = "1 litro", unit = "L", price = 7.49, unitPrice = 7.49, startDate = "2026-11-24", endDate = "2026-12-06", pageNumber = 2, approvalStatus = "APPROVED")
        )
        val items = listOf(
            ShoppingItem(productName = "Olio extravergine di oliva", category = "Condimenti", quantity = 2.0, unit = "L", planBEstimatedPrice = 8.50)
        )

        val (results, _) = ComparisonEngine.compareStores(items, offers, stores, emptyList(), defaultProfile, "2026-11-29")
        val eurospin = results.first { it.chainSlug == "eurospin" }
        val conad = results.first { it.chainSlug == "conad" }

        assertTrue(eurospin.flyerExpired)
        assertEquals(0.0, eurospin.groceryCost, 0.001)
        assertFalse(conad.flyerExpired)
        assertEquals(14.98, conad.groceryCost, 0.001)

        val guardians = ComparisonEngine.runGuardianAudit("u1", items, offers, stores, results, defaultProfile, "2026-11-29")
        assertTrue(guardians.any { it.code == "G13" && it.chainName == "Eurospin Bari" })
    }

    @Test
    fun `unauthorized brand substitution never enters grocery cost until explicitly approved (G4)`() {
        val stores = listOf(
            BariStoreMeta("conad", "Conad Bari", "Poggiofranco", "Supermercato", 2.0, 6, "2026-11-24", "2026-12-06")
        )
        val offers = listOf(
            FlyerOffer(chainSlug = "conad", chainName = "Conad Bari", storeArea = "Poggiofranco", productName = "Olio extravergine di oliva", brand = "Pantaleo", category = "Condimenti", format = "1 litro", unit = "L", price = 7.00, unitPrice = 7.00, startDate = "2026-11-24", endDate = "2026-12-06", pageNumber = 2, approvalStatus = "APPROVED")
        )
        val items = listOf(
            ShoppingItem(productName = "Olio extravergine di oliva", category = "Condimenti", quantity = 2.0, unit = "L", preferredBrand = "De Santis", planBEstimatedPrice = 9.00)
        )

        // Without approval: Pantaleo is NOT included in groceryCost; Plan B estimate is used
        val (unapprovedResults, prompts) = ComparisonEngine.compareStores(items, offers, stores, emptyList(), defaultProfile, "2026-11-29")
        assertEquals(0.0, unapprovedResults.first().groceryCost, 0.001)
        assertEquals(18.0, unapprovedResults.first().planBEstimatedCost, 0.001)
        assertEquals(MatchStatus.NEEDS_SUBSTITUTION_APPROVAL, unapprovedResults.first().breakdowns.first().status)
        assertTrue(prompts.any { it.isSubstitution && it.offer.brand == "Pantaleo" })

        // With explicit approval: Pantaleo enters groceryCost (2 * 7.00 = 14.00)
        val approvedDecision = listOf(
            BrandDecision(itemKey = "olio_extravergine_di_oliva", brand = "Pantaleo", chainSlug = "conad", decisionType = "SUBSTITUTION", originalBrand = "De Santis", approved = true)
        )
        val (approvedResults, _) = ComparisonEngine.compareStores(items, offers, stores, approvedDecision, defaultProfile, "2026-11-29")
        assertEquals(14.0, approvedResults.first().groceryCost, 0.001)
        assertEquals(0.0, approvedResults.first().planBEstimatedCost, 0.001)
        assertEquals(100, approvedResults.first().coveragePercent)
    }

    @Test
    fun `closer slightly more expensive store beats distant cheaper store once fuel is included`() {
        val stores = listOf(
            BariStoreMeta("near", "Vicino Market", "Bari Centro", "Supermercato", 1.0, 4, "2026-11-24", "2026-12-06"),
            BariStoreMeta("far", "Lontano Discount", "Provincia", "Discount", 25.0, 35, "2026-11-24", "2026-12-06")
        )
        val offers = listOf(
            FlyerOffer(chainSlug = "near", chainName = "Vicino Market", storeArea = "Bari", productName = "Pasta di semola", brand = "Barilla", category = "Pasta", format = "500 g", unit = "kg", price = 1.00, unitPrice = 2.00, startDate = "2026-11-24", endDate = "2026-12-06", pageNumber = 1, approvalStatus = "APPROVED"),
            FlyerOffer(chainSlug = "far", chainName = "Lontano Discount", storeArea = "Provincia", productName = "Pasta di semola", brand = "Barilla", category = "Pasta", format = "500 g", unit = "kg", price = 0.80, unitPrice = 1.60, startDate = "2026-11-24", endDate = "2026-12-06", pageNumber = 1, approvalStatus = "APPROVED")
        )
        val items = listOf(
            ShoppingItem(productName = "Pasta di semola", category = "Pasta", quantity = 5.0, unit = "500 g", preferredBrand = "Barilla", planBEstimatedPrice = 1.20)
        )
        val wideProfile = defaultProfile.copy(radiusKm = 30L)
        val (results, _) = ComparisonEngine.compareStores(items, offers, stores, emptyList(), wideProfile, "2026-11-29")
        // Near: 5.00 + 0.23 fuel = 5.23; Far: 4.00 + 5.85 fuel = 9.85
        assertEquals("near", results.first().chainSlug)
        assertTrue(results.first().realTotalCost < results[1].realTotalCost)
    }

    @Test
    fun `G6 guardian triggers on incoherent unitPrice vs package format`() {
        val stores = listOf(
            BariStoreMeta("lidl", "Lidl Bari", "Via Napoli", "Discount", 4.0, 10, "2026-11-24", "2026-12-06")
        )
        val offers = listOf(
            FlyerOffer(chainSlug = "lidl", chainName = "Lidl Bari", storeArea = "Via Napoli", productName = "Passata di pomodoro", brand = "Italiamo", category = "Conserve", format = "700 g", unit = "kg", price = 0.99, unitPrice = 0.99, startDate = "2026-11-24", endDate = "2026-12-06", pageNumber = 3, approvalStatus = "APPROVED")
        )
        val guardians = ComparisonEngine.runGuardianAudit("u1", emptyList(), offers, stores, emptyList(), defaultProfile, "2026-11-29")
        assertTrue(guardians.any { it.code == "G6" })
    }
}
