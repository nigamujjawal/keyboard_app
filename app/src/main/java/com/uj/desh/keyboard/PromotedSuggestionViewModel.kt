package com.uj.desh.keyboard

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel

data class PromotedApp(
    val id: String,
    val name: String,
    val iconUrl: String,
    val installUrl: String,
    val type: String = "App", // App, Game, etc.
    val rating: String = "4.5",
    val downloads: String = "10M+",
    val isInstallable: Boolean = true,
    val category: String = "General", // Category for preferences
    val keywords: List<String> = emptyList()
)

data class UserPreference(
    val categoryId: String,
    val categoryName: String,
    val isEnabled: Boolean = true
)

class PromotedSuggestionViewModel : ViewModel() {

    var currentPackageName by mutableStateOf("")
    var searchQuery by mutableStateOf("")
    var isExpanded by mutableStateOf(true)
    var userPreferences by mutableStateOf<Map<String, UserPreference>>(emptyMap())

    private val trie = Trie()
    var isRemoteDataLoaded by mutableStateOf(false)
        private set

    // Expanded hardcoded data with more suggestions
    private val allPromotedApps = listOf(
        // === SPORTS (for "cri", "spo", etc.) ===
        PromotedApp(
            "cricbuzz", "Cricbuzz",
            "https://play-lh.googleusercontent.com/DR77tjTRELjjz08osmWgvIFyUvkbQItRf0II8r-eaIzLDOH9YGxSIfIrcToj3IOriyc",
            "https://play.google.com/store/apps/details?id=com.cricbuzz.android",
            category = "Sports"
        ),
        PromotedApp(
            "cricketlive", "Cricket Live",
            "https://play-lh.googleusercontent.com/DR77tjTRELjjz08osmWgvIFyUvkbQItRf0II8r-eaIzLDOH9YGxSIfIrcToj3IOriyc",
            "https://play.google.com/store/apps/details?id=com.cricketlive",
            category = "Sports"
        ),
        PromotedApp(
            "espncricinfo", "ESPNcricinfo",
            "https://play-lh.googleusercontent.com/DR77tjTRELjjz08osmWgvIFyUvkbQItRf0II8r-eaIzLDOH9YGxSIfIrcToj3IOriyc",
            "https://play.google.com/store/apps/details?id=com.espncricinfo.lite",
            category = "Sports"
        ),
        PromotedApp(
            "sportradar", "Sports Live",
            "https://play-lh.googleusercontent.com/DR77tjTRELjjz08osmWgvIFyUvkbQItRf0II8r-eaIzLDOH9YGxSIfIrcToj3IOriyc",
            "https://play.google.com/store/apps/details?id=com.sportradar",
            category = "Sports"
        ),

        // === GAMING (for "gam", "bgm", etc.) ===
        PromotedApp(
            "bgmi", "BGMI",
            "https://play-lh.googleusercontent.com/32pv9ST6NnzyYgJ6vY-f-A0-X4X4X4X4X4",
            "https://play.google.com/store/apps/details?id=com.pubg.imobile",
            type = "Game",
            category = "Gaming"
        ),
        PromotedApp(
            "codmobile", "Call of Duty: Mobile",
            "https://play-lh.googleusercontent.com/32pv9ST6NnzyYgJ6vY-f-A0-X4X4X4X4X4",
            "https://play.google.com/store/apps/details?id=com.activision.callofduty.shooter",
            type = "Game",
            category = "Gaming"
        ),
        PromotedApp(
            "freefire", "Garena Free Fire",
            "https://play-lh.googleusercontent.com/32pv9ST6NnzyYgJ6vY-f-A0-X4X4X4X4X4",
            "https://play.google.com/store/apps/details?id=com.dts.freefireth",
            type = "Game",
            category = "Gaming"
        ),
        PromotedApp(
            "asphalt9", "Asphalt 9: Legends",
            "https://play-lh.googleusercontent.com/32pv9ST6NnzyYgJ6vY-f-A0-X4X4X4X4X4",
            "https://play.google.com/store/apps/details?id=com.gameloft.android.ANMP.GloftA9H",
            type = "Game",
            category = "Gaming"
        ),
        PromotedApp(
            "candycrush", "Candy Crush Saga",
            "https://play-lh.googleusercontent.com/32pv9ST6NnzyYgJ6vY-f-A0-X4X4X4X4X4",
            "https://play.google.com/store/apps/details?id=com.king.candycrushsaga",
            type = "Game",
            category = "Gaming"
        ),

        // === FOOD & DELIVERY (for "foo", "zom", etc.) ===
        PromotedApp(
            "zomato", "Zomato: Food Delivery & Dining",
            "https://play-lh.googleusercontent.com/HJdzprqlCwh_8YNyhMBU6rIaGBGwxHXflZuuqI3iR4US7Jb-bSYiJk_DKV2la9SoBM0K",
            "https://play.google.com/store/apps/details?id=com.application.zomato",
            category = "Food & Delivery"
        ),
        PromotedApp(
            "swiggy", "Swiggy: Food Delivery",
            "https://play-lh.googleusercontent.com/HJdzprqlCwh_8YNyhMBU6rIaGBGwxHXflZuuqI3iR4US7Jb-bSYiJk_DKV2la9SoBM0K",
            "https://play.google.com/store/apps/details?id=in.swiggy.android",
            category = "Food & Delivery"
        ),
        PromotedApp(
            "dunkindonuts", "Dunkin'",
            "https://play-lh.googleusercontent.com/HJdzprqlCwh_8YNyhMBU6rIaGBGwxHXflZuuqI3iR4US7Jb-bSYiJk_DKV2la9SoBM0K",
            "https://play.google.com/store/apps/details?id=com.dunkindonuts.mobile",
            category = "Food & Delivery"
        ),

        // === FINANCE (for "baj", "fin", etc.) ===
        PromotedApp(
            "bajaj", "Bajaj Finserv : Loans, FD",
            "https://play-lh.googleusercontent.com/SQMu6ZSbyAEKzquD4kOMFf9PkbF9tdXGd8i1Jls5knvSkRT5nA_4cK1_bmesr2h7UQ",
            "https://play.google.com/store/apps/details?id=org.altruist.bajajconnect",
            category = "Finance"
        ),
        PromotedApp(
            "moneyview", "Moneyview: UPI, Personal Loans",
            "https://play-lh.googleusercontent.com/DR77tjTRELjjz08osmWgvIFyUvkbQItRf0II8r-eaIzLDOH9YGxSIfIrcToj3IOriyc",
            "https://play.google.com/store/apps/details?id=com.whizdm.moneyview.loans",
            category = "Finance"
        ),
        PromotedApp(
            "ring", "RING (by Kissht): Instant Loan",
            "https://play-lh.googleusercontent.com/lQrsRJ7PT25f2J8n14Zp4j0695_2NIpIUEQpG6bEuljhk7oJ8q_GeA5iYgWm1DiDq0WFPBWP4iaJcXi4XPwoWCk",
            "https://play.google.com/store/apps/details?id=com.ideopages.unofin",
            category = "Finance"
        ),
        PromotedApp(
            "cheq", "CheQ: Credit Bill Payments",
            "https://play-lh.googleusercontent.com/SQMu6ZSbyAEKzquD4kOMFf9PkbF9tdXGd8i1Jls5knvSkRT5nA_4cK1_bmesr2h7UQ",
            "https://play.google.com/store/apps/details?id=com.cheq.app",
            category = "Finance"
        ),
        PromotedApp(
            "phonepe", "PhonePe",
            "https://play-lh.googleusercontent.com/SQMu6ZSbyAEKzquD4kOMFf9PkbF9tdXGd8i1Jls5knvSkRT5nA_4cK1_bmesr2h7UQ",
            "https://play.google.com/store/apps/details?id=com.phonepe.app",
            category = "Finance"
        ),
        PromotedApp(
            "paytm", "Paytm",
            "https://play-lh.googleusercontent.com/SQMu6ZSbyAEKzquD4kOMFf9PkbF9tdXGd8i1Jls5knvSkRT5nA_4cK1_bmesr2h7UQ",
            "https://play.google.com/store/apps/details?id=net.one97.android",
            category = "Finance"
        ),

        // === SHOPPING (for "sho", "mee", etc.) ===
        PromotedApp(
            "meesho", "Meesho: Online Shopping",
            "https://play-lh.googleusercontent.com/lQrsRJ7PT25f2J8n14Zp4j0695_2NIpIUEQpG6bEuljhk7oJ8q_GeA5iYgWm1DiDq0WFPBWP4iaJcXi4XPwoWCk",
            "https://play.google.com/store/apps/details?id=com.meesho.supply",
            category = "Shopping"
        ),
        PromotedApp(
            "flipkart", "Flipkart: Online Shopping",
            "https://play-lh.googleusercontent.com/lQrsRJ7PT25f2J8n14Zp4j0695_2NIpIUEQpG6bEuljhk7oJ8q_GeA5iYgWm1DiDq0WFPBWP4iaJcXi4XPwoWCk",
            "https://play.google.com/store/apps/details?id=com.flipkart.android",
            category = "Shopping"
        ),
        PromotedApp(
            "amazon", "Amazon Shopping",
            "https://play-lh.googleusercontent.com/lQrsRJ7PT25f2J8n14Zp4j0695_2NIpIUEQpG6bEuljhk7oJ8q_GeA5iYgWm1DiDq0WFPBWP4iaJcXi4XPwoWCk",
            "https://play.google.com/store/apps/details?id=com.amazon.mShop.android.shopping",
            category = "Shopping"
        ),
        PromotedApp(
            "snapdeal", "Snapdeal",
            "https://play-lh.googleusercontent.com/lQrsRJ7PT25f2J8n14Zp4j0695_2NIpIUEQpG6bEuljhk7oJ8q_GeA5iYgWm1DiDq0WFPBWP4iaJcXi4XPwoWCk",
            "https://play.google.com/store/apps/details?id=com.snapdeal.main",
            category = "Shopping"
        ),

        // === INVESTMENTS & TRADING ===
        PromotedApp(
            "groww", "Groww",
            "https://play-lh.googleusercontent.com/LHjOai6kf1IsstKNWO9jbMxD-ix_FVYaJSLodKCqYQdoFVzQBuV9z5txxzcTagQcyX8",
            "https://play.google.com/store/apps/details?id=com.nextbillion.groww",
            category = "Investments"
        ),
        PromotedApp(
            "zerodha", "Zerodha: Stock Market Trading",
            "https://play-lh.googleusercontent.com/LHjOai6kf1IsstKNWO9jbMxD-ix_FVYaJSLodKCqYQdoFVzQBuV9z5txxzcTagQcyX8",
            "https://play.google.com/store/apps/details?id=com.zerodha.kite",
            category = "Investments"
        ),
        PromotedApp(
            "upstox", "Upstox: Stocks & Mutual Funds",
            "https://play-lh.googleusercontent.com/LHjOai6kf1IsstKNWO9jbMxD-ix_FVYaJSLodKCqYQdoFVzQBuV9z5txxzcTagQcyX8",
            "https://play.google.com/store/apps/details?id=com.upstox",
            category = "Investments"
        ),

        // === UTILITIES & PAYMENTS ===
        PromotedApp(
            "bhim", "Bhim UPI",
            "https://play-lh.googleusercontent.com/B5cNBA15IxjCT-8UTXEWgiPcGkJ1C07iHKwm2Hbs8xR3PnJvZ0swTag3abdC_Fj5OfnP",
            "https://play.google.com/store/apps/details?id=in.org.npci.upiapp",
            category = "Payments"
        ),
        PromotedApp(
            "googlepay", "Google Pay",
            "https://play-lh.googleusercontent.com/B5cNBA15IxjCT-8UTXEWgiPcGkJ1C07iHKwm2Hbs8xR3PnJvZ0swTag3abdC_Fj5OfnP",
            "https://play.google.com/store/apps/details?id=com.google.android.apps.nbu.paisa.user",
            category = "Payments"
        ),

        // === ENTERTAINMENT ===
        PromotedApp(
            "astrotalk", "Astrotalk",
            "https://play-lh.googleusercontent.com/M8pX2p_eW_G9C6-6-6-6-6-6-6-6-6-6-6",
            "https://play.google.com/store/apps/details?id=com.astrotalk",
            category = "Entertainment"
        ),
        PromotedApp(
            "kukutv", "Kuku TV",
            "https://play-lh.googleusercontent.com/LHjOai6kf1IsstKNWO9jbMxD-ix_FVYaJSLodKCqYQdoFVzQBuV9z5txxzcTagQcyX8",
            "https://play.google.com/store/apps/details?id=com.kuku.tv",
            category = "Entertainment"
        ),
        PromotedApp(
            "netflix", "Netflix",
            "https://play-lh.googleusercontent.com/M8pX2p_eW_G9C6-6-6-6-6-6-6-6-6-6-6",
            "https://play.google.com/store/apps/details?id=com.netflix.mediaclient",
            category = "Entertainment"
        ),
        PromotedApp(
            "primevideo", "Prime Video",
            "https://play-lh.googleusercontent.com/M8pX2p_eW_G9C6-6-6-6-6-6-6-6-6-6-6",
            "https://play.google.com/store/apps/details?id=com.amazon.venezia",
            category = "Entertainment"
        ),
        PromotedApp(
            "youtube", "YouTube",
            "https://play-lh.googleusercontent.com/M8pX2p_eW_G9C6-6-6-6-6-6-6-6-6-6-6",
            "https://play.google.com/store/apps/details?id=com.google.android.youtube",
            category = "Entertainment"
        ),

        // === SOCIAL & MESSAGING ===
        PromotedApp(
            "whatsapp", "WhatsApp",
            "https://play-lh.googleusercontent.com/M8pX2p_eW_G9C6-6-6-6-6-6-6-6-6-6-6",
            "https://play.google.com/store/apps/details?id=com.whatsapp",
            category = "Social"
        ),
        PromotedApp(
            "telegram", "Telegram",
            "https://play-lh.googleusercontent.com/M8pX2p_eW_G9C6-6-6-6-6-6-6-6-6-6-6",
            "https://play.google.com/store/apps/details?id=org.telegram.messenger",
            category = "Social"
        ),
        PromotedApp(
            "instagram", "Instagram",
            "https://play-lh.googleusercontent.com/M8pX2p_eW_G9C6-6-6-6-6-6-6-6-6-6-6",
            "https://play.google.com/store/apps/details?id=com.instagram.android",
            category = "Social"
        ),

        // === PRODUCTIVITY ===
        PromotedApp(
            "notion", "Notion",
            "https://play-lh.googleusercontent.com/M8pX2p_eW_G9C6-6-6-6-6-6-6-6-6-6-6",
            "https://play.google.com/store/apps/details?id=notion.id",
            category = "Productivity"
        ),
        PromotedApp(
            "evernote", "Evernote",
            "https://play-lh.googleusercontent.com/M8pX2p_eW_G9C6-6-6-6-6-6-6-6-6-6-6",
            "https://play.google.com/store/apps/details?id=com.evernote",
            category = "Productivity"
        ),
    )

    init {
        // Initialize preferences with all categories
        val categories = allPromotedApps.map { it.category }.distinct()
        userPreferences = categories.associateBy({ it }) { category ->
            UserPreference(category, category, isEnabled = true)
        }
    }

// Add these two fields at the top of your class (if not already added):
// private val trie = Trie()
// var isRemoteDataLoaded by mutableStateOf(false)
//     private set

    fun getPromotedSuggestions(): List<PromotedApp> {
        // Only show for Play Store for now
        if (currentPackageName != "com.android.vending") return emptyList()

        // Filter by user preferences
        val enabledCategories = userPreferences
            .filter { it.value.isEnabled }
            .map { it.key }

        // ─────────────────────────────────────────────
        // REMOTE TRIE PATH — active once S3 data loads
        // ─────────────────────────────────────────────
        if (isRemoteDataLoaded) {
            // Too short → show default curated list from remote data
            if (searchQuery.length < 2) {
                return trie.search("a")                          // "a" exists in almost every app name
                    .filter { it.category in enabledCategories }
                    .distinctBy { it.id }
                    .take(8)
            }
            // Trie handles ALL prefixes automatically — no manual startsWith needed
            return trie.search(searchQuery.lowercase())
                .filter { it.category in enabledCategories }
                .distinctBy { it.id }
                .take(5)
        }

        // ─────────────────────────────────────────────
        // FALLBACK PATH — hardcoded data until S3 loads
        // ─────────────────────────────────────────────
        val filteredByPreference = allPromotedApps.filter { it.category in enabledCategories }

        if (searchQuery.isEmpty()) {
            // Return general default suggestions
            return filteredByPreference.filter {
                it.id in listOf("meesho", "groww", "moneyview", "bhim", "astrotalk", "kukutv", "zomato", "flipkart")
            }
        }

        val query = searchQuery.lowercase()
        return when {
            // Sports
            query.startsWith("cri") || query.startsWith("spo") ->
                filteredByPreference.filter { it.category == "Sports" }

            // Gaming
            query.startsWith("gam") || query.startsWith("bgm") || query.startsWith("gm") ->
                filteredByPreference.filter { it.category == "Gaming" }

            // Food & Delivery
            query.startsWith("foo") || query.startsWith("zom") || query.startsWith("swi") ->
                filteredByPreference.filter { it.category == "Food & Delivery" }

            // Finance & Loans
            query.startsWith("baj") || query.startsWith("fin") || query.startsWith("loa") || query.startsWith("inv") ->
                filteredByPreference.filter { it.category in listOf("Finance", "Investments") }

            // Shopping
            query.startsWith("sho") || query.startsWith("mee") || query.startsWith("fli") ->
                filteredByPreference.filter { it.category == "Shopping" }

            // Payments
            query.startsWith("pay") || query.startsWith("upi") ->
                filteredByPreference.filter { it.category == "Payments" }

            // Entertainment
            query.startsWith("ent") || query.startsWith("mov") || query.startsWith("ast") ->
                filteredByPreference.filter { it.category == "Entertainment" }

            // Social & Messaging
            query.startsWith("soc") || query.startsWith("msg") || query.startsWith("wha") || query.startsWith("tel") ->
                filteredByPreference.filter { it.category == "Social" }

            // Productivity
            query.startsWith("pro") || query.startsWith("not") ->
                filteredByPreference.filter { it.category == "Productivity" }

            else -> emptyList()
        }
    }


    fun loadRemoteApps(apps: List<PromotedApp>) {
        trie.clear()
        apps.forEach { app ->
            app.keywords.forEach { keyword ->
                trie.insert(keyword, app)
            }
        }
        // Merge any new categories from remote into user preferences
        val remoteCategories = apps.map { it.category }.distinct()
        val updated = userPreferences.toMutableMap()
        remoteCategories.forEach { cat ->
            if (!updated.containsKey(cat)) {
                updated[cat] = UserPreference(cat, cat, isEnabled = true)
            }
        }
        userPreferences = updated
        isRemoteDataLoaded = true
    }
    fun toggleCategoryPreference(categoryId: String) {
        val current = userPreferences[categoryId] ?: return
        userPreferences = userPreferences.toMutableMap().apply {
            this[categoryId] = current.copy(isEnabled = !current.isEnabled)
        }
    }

    fun getAllCategories(): List<UserPreference> {
        return userPreferences.values.toList()
    }

    fun navigateToPlayStore(context: Context, app: PromotedApp) {
        try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                data = Uri.parse(app.installUrl)
                setPackage("com.android.vending") // Force Play Store
            }
            context.startActivity(intent)
        } catch (e: Exception) {
            // Fallback: open Play Store web version
            try {
                val webIntent = Intent(Intent.ACTION_VIEW).apply {
                    data = Uri.parse(app.installUrl)
                }
                context.startActivity(webIntent)
            } catch (ex: Exception) {
                // Log error
                ex.printStackTrace()
            }
        }
    }

    fun searchAppsByCategory(category: String): List<PromotedApp> {
        return allPromotedApps.filter { it.category == category }
    }

    fun getAppById(id: String): PromotedApp? {
        return allPromotedApps.find { it.id == id }
    }
}