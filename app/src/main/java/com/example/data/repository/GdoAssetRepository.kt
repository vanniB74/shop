package com.example.data.repository

import android.content.Context
import com.example.data.model.BariStoreMeta
import com.example.data.model.DemoPivotDataset
import com.example.data.model.FlyerOffer
import com.example.data.model.FlyerSourceRecord
import com.example.data.model.GdoStoreRecord
import com.example.data.model.ProductSuggestion
import org.json.JSONObject

class GdoAssetRepository(private val context: Context) {

    fun loadGdoStores(): List<GdoStoreRecord> {
        val raw = context.assets.open("gdo_italia_webapp.json").bufferedReader().use { it.readText() }
        val root = JSONObject(raw)
        val array = root.getJSONArray("data")
        return buildList(array.length()) {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                add(
                    GdoStoreRecord(
                        id = obj.optInt("id", i + 1),
                        regione = obj.optString("regione"),
                        provincia = obj.optString("provincia"),
                        citta = obj.optString("citta"),
                        insegna = obj.optString("insegna"),
                        slugInsegna = obj.optString("slug_insegna"),
                        gruppo = obj.optString("gruppo"),
                        formato = obj.optString("formato")
                    )
                )
            }
        }
    }

    fun loadFlyerSources(): List<FlyerSourceRecord> {
        val raw = context.assets.open("volantini_gdo_italia_sources.json").bufferedReader().use { it.readText() }
        val root = JSONObject(raw)
        val array = root.getJSONArray("sources")
        return buildList(array.length()) {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                add(
                    FlyerSourceRecord(
                        id = obj.optInt("id", i + 1),
                        insegna = obj.optString("insegna"),
                        slugInsegna = obj.optString("slug_insegna"),
                        gruppo = obj.optString("gruppo"),
                        formato = obj.optString("formato"),
                        copertura = obj.optString("copertura"),
                        tipologiaFonte = obj.optString("tipologia_fonte"),
                        urlVolantini = obj.optString("url_volantini"),
                        richiedeSelezionePdv = obj.optBoolean("richiede_selezione_pdv", true),
                        embedIframeFriendly = obj.optBoolean("embed_iframe_friendly", false),
                        noteTecniche = obj.optString("note_tecniche")
                    )
                )
            }
        }
    }

    fun loadDemoPivotDataset(ownerUid: String, sessionId: String): DemoPivotDataset {
        val raw = context.assets.open("demo_pivot_table.json").bufferedReader().use { it.readText() }
        val root = JSONObject(raw)
        val storesArr = root.getJSONArray("stores")
        val stores = buildList(storesArr.length()) {
            for (i in 0 until storesArr.length()) {
                val s = storesArr.getJSONObject(i)
                add(
                    BariStoreMeta(
                        chainSlug = s.getString("chainSlug"),
                        chainName = s.getString("chainName"),
                        storeArea = s.getString("storeArea"),
                        formato = s.getString("formato"),
                        distanceKm = s.getDouble("distanceKm"),
                        travelMinutes = s.getInt("travelMinutes"),
                        startDate = s.getString("startDate"),
                        endDate = s.getString("endDate")
                    )
                )
            }
        }

        val offersArr = root.getJSONArray("demoOffers")
        val offers = buildList(offersArr.length()) {
            for (i in 0 until offersArr.length()) {
                val o = offersArr.getJSONObject(i)
                add(
                    FlyerOffer(
                        userId = ownerUid,
                        chainSlug = o.getString("chainSlug"),
                        chainName = o.getString("chainName"),
                        storeArea = o.getString("storeArea"),
                        productName = o.getString("productName"),
                        brand = o.getString("brand"),
                        category = o.getString("category"),
                        format = o.getString("format"),
                        unit = o.getString("unit"),
                        price = o.getDouble("price"),
                        unitPrice = o.getDouble("unitPrice"),
                        startDate = o.getString("startDate"),
                        endDate = o.getString("endDate"),
                        conditions = o.optString("conditions").takeIf { it.isNotBlank() },
                        pageNumber = o.optLong("pageNumber", 1L),
                        approvalStatus = "APPROVED",
                        demoData = true,
                        demoSessionId = sessionId
                    )
                )
            }
        }
        return DemoPivotDataset(stores = stores, offers = offers)
    }

    fun loadManifestJson(): String {
        return context.assets.open("manifest.json").bufferedReader().use { it.readText() }
    }

    fun loadPlayTwaInstructions(): String {
        return context.assets.open("google_play_twa_istruzioni.md").bufferedReader().use { it.readText() }
    }

    fun getLocalFlyerUrl(citta: String, slugInsegna: String): String {
        val citySlug = citta.lowercase()
            .trim()
            .replace("'", "")
            .replace(Regex("\\s+"), "-")
        return "https://www.doveconviene.it/$citySlug/$slugInsegna"
    }

    // Catalog dictionary for autocomplete typing suggestions (no prices or demo offers!)
    fun getProductSuggestions(): List<ProductSuggestion> = listOf(
        ProductSuggestion("Olio extravergine di oliva", "Condimenti", "1 litro", "De Santis, Pantaleo", 8.50),
        ProductSuggestion("Olio di sansa", "Condimenti", "1 litro", "Sasso, Marca Insegna", 4.90),
        ProductSuggestion("Pasta di semola (spaghetti)", "Pasta e riso", "500 g", "Barilla, De Cecco", 1.15),
        ProductSuggestion("Passata di pomodoro", "Conserve", "700 g", "Cirio, Mutti", 1.35),
        ProductSuggestion("Latte intero UHT", "Latticini", "1 litro", "Granarolo, Parmalat", 1.30),
        ProductSuggestion("Latte parzialmente scremato", "Latticini", "1 litro", "Granarolo, Parmalat", 1.25),
        ProductSuggestion("Acqua naturale", "Bevande", "6 x 1,5 litri", "San Benedetto, Levissima", 2.30),
        ProductSuggestion("Caffè macinato", "Colazione", "250 g", "Lavazza, Kimbo", 3.60),
        ProductSuggestion("Biscotti frollini", "Colazione", "700 g", "Mulino Bianco", 2.75),
        ProductSuggestion("Riso", "Pasta e riso", "1 kg", "Scotti, Gallo", 2.55),
        ProductSuggestion("Zucchero", "Dispensa", "1 kg", "Eridania", 1.49),
        ProductSuggestion("Farina 00", "Dispensa", "1 kg", "Caputo", 1.25),
        ProductSuggestion("Uova", "Freschi", "6 pezzi", "Marca Insegna, Eggs", 1.85),
        ProductSuggestion("Mozzarella", "Latticini", "3 x 125 g", "Granarolo", 3.20),
        ProductSuggestion("Yogurt bianco", "Latticini", "2 x 125 g", "Muller, Danone", 1.35),
        ProductSuggestion("Tonno in olio d'oliva", "Conserve", "3 x 80 g", "Rio Mare, Nostromo", 3.69),
        ProductSuggestion("Legumi in scatola (ceci)", "Conserve", "400 g", "Valfrutta", 1.09),
        ProductSuggestion("Succo di frutta", "Bevande", "1 litro", "Santal", 1.65),
        ProductSuggestion("Carta igienica", "Casa", "12 rotoli", "Scottex", 5.20),
        ProductSuggestion("Detersivo per piatti", "Casa", "1 litro", "Svelto", 1.79)
    )
}
