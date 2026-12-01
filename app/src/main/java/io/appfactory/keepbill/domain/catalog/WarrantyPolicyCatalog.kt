package io.appfactory.keepbill.domain.catalog

import io.appfactory.keepbill.domain.model.ItemCategory

/**
 * Retailer return-window and default category preset used when parsing receipts.
 */
data class StorePolicyPreset(
    val canonicalName: String,
    val aliases: List<String>,
    val defaultReturnDays: Int,
    val defaultCategory: ItemCategory,
    val policyNote: String,
)

/**
 * Semantic concept cluster mapping related domain keywords to a normalized concept and category hint.
 */
data class SemanticConceptCluster(
    val conceptName: String,
    val categoryHint: ItemCategory?,
    val terms: Set<String>,
)

/**
 * Offline catalog of major retailer return policies and semantic concept clusters for search and classification.
 */
object WarrantyPolicyCatalog {

    private const val CLUSTER_TERM_WEIGHT = 0.55
    private const val CONCEPT_NAME_WEIGHT = 0.7
    private const val MIN_PREFIX_LENGTH = 4
    private val tokenSplitRegex = Regex("[^a-z0-9-]+")

    val storePresets: List<StorePolicyPreset> = listOf(
        StorePolicyPreset(
            canonicalName = "Best Buy",
            aliases = listOf("bestbuy", "best buy #", "bby"),
            defaultReturnDays = 15,
            defaultCategory = ItemCategory.ELECTRONICS,
            policyNote = "15-day standard return window on electronics and appliances",
        ),
        StorePolicyPreset(
            canonicalName = "Costco",
            aliases = listOf("costco wholesale", "costco #"),
            defaultReturnDays = 90,
            defaultCategory = ItemCategory.ELECTRONICS,
            policyNote = "90-day return window on electronics; general merchandise satisfaction policy",
        ),
        StorePolicyPreset(
            canonicalName = "Target",
            aliases = listOf("target store", "target.com"),
            defaultReturnDays = 90,
            defaultCategory = ItemCategory.OTHER,
            policyNote = "90-day standard return window (30 days for select electronics)",
        ),
        StorePolicyPreset(
            canonicalName = "Walmart",
            aliases = listOf("wal-mart", "walmart supercenter", "walmart.com"),
            defaultReturnDays = 90,
            defaultCategory = ItemCategory.OTHER,
            policyNote = "90-day return window on general items; 30 days on electronics",
        ),
        StorePolicyPreset(
            canonicalName = "Amazon",
            aliases = listOf("amazon.com", "amzn", "amazon marketplace"),
            defaultReturnDays = 30,
            defaultCategory = ItemCategory.OTHER,
            policyNote = "30-day standard return window from delivery date",
        ),
        StorePolicyPreset(
            canonicalName = "Home Depot",
            aliases = listOf("the home depot", "homedepot", "hd #"),
            defaultReturnDays = 90,
            defaultCategory = ItemCategory.TOOLS_HARDWARE,
            policyNote = "90-day return policy on most new hardware and power tools",
        ),
        StorePolicyPreset(
            canonicalName = "Lowe's",
            aliases = listOf("lowes", "lowe's home improvement", "lowes.com"),
            defaultReturnDays = 90,
            defaultCategory = ItemCategory.TOOLS_HARDWARE,
            policyNote = "90-day return window on tools and building supplies",
        ),
        StorePolicyPreset(
            canonicalName = "Apple Store",
            aliases = listOf("apple retail", "apple.com", "apple #"),
            defaultReturnDays = 14,
            defaultCategory = ItemCategory.ELECTRONICS,
            policyNote = "14-calendar-day return window on Apple hardware",
        ),
        StorePolicyPreset(
            canonicalName = "REI",
            aliases = listOf("rei co-op", "rei.com", "recreational equipment"),
            defaultReturnDays = 365,
            defaultCategory = ItemCategory.APPAREL_GEAR,
            policyNote = "1-year satisfaction guarantee for REI members on outdoor gear",
        ),
        StorePolicyPreset(
            canonicalName = "Micro Center",
            aliases = listOf("microcenter", "micro electronics"),
            defaultReturnDays = 15,
            defaultCategory = ItemCategory.ELECTRONICS,
            policyNote = "15-day return window on laptops, desktops, and components",
        ),
        StorePolicyPreset(
            canonicalName = "B&H Photo",
            aliases = listOf("b&h", "bhphotovideo", "b & h photo"),
            defaultReturnDays = 30,
            defaultCategory = ItemCategory.ELECTRONICS,
            policyNote = "30-day return window on unopened or eligible photo and audio gear",
        ),
        StorePolicyPreset(
            canonicalName = "IKEA",
            aliases = listOf("ikea us", "ikea.com", "ikea store"),
            defaultReturnDays = 365,
            defaultCategory = ItemCategory.HOME_FURNITURE,
            policyNote = "365-day return window on unopened furniture; 180 days opened",
        ),
        StorePolicyPreset(
            canonicalName = "Discount Tire",
            aliases = listOf("america's tire", "discounttire", "discount tire #"),
            defaultReturnDays = 30,
            defaultCategory = ItemCategory.AUTO_TIRES,
            policyNote = "30-day ride guarantee and prorated manufacturer treadwear warranty",
        ),
        StorePolicyPreset(
            canonicalName = "AutoZone",
            aliases = listOf("auto zone", "autozone #", "autozone.com"),
            defaultReturnDays = 90,
            defaultCategory = ItemCategory.AUTO_TIRES,
            policyNote = "90-day return window on unused automotive parts with receipt",
        ),
        StorePolicyPreset(
            canonicalName = "Staples",
            aliases = listOf("staples.com", "staples store", "staples #"),
            defaultReturnDays = 14,
            defaultCategory = ItemCategory.OFFICE_DEDUCTIBLE,
            policyNote = "14-day return window on office technology and printers",
        ),
        StorePolicyPreset(
            canonicalName = "Williams Sonoma",
            aliases = listOf("williams-sonoma", "williamssonoma"),
            defaultReturnDays = 30,
            defaultCategory = ItemCategory.KITCHEN_APPLIANCE,
            policyNote = "30-day return window on kitchenware and countertop appliances",
        ),
        StorePolicyPreset(
            canonicalName = "Crate & Barrel",
            aliases = listOf("crate and barrel", "crateandbarrel", "cb2"),
            defaultReturnDays = 30,
            defaultCategory = ItemCategory.HOME_FURNITURE,
            policyNote = "30-day return window on non-custom home furnishings",
        ),
        StorePolicyPreset(
            canonicalName = "Ace Hardware",
            aliases = listOf("acehardware", "ace hardware #"),
            defaultReturnDays = 30,
            defaultCategory = ItemCategory.TOOLS_HARDWARE,
            policyNote = "30-day return window on most hardware and lawn equipment",
        ),
        StorePolicyPreset(
            canonicalName = "Harbor Freight",
            aliases = listOf("harbor freight tools", "harborfreight"),
            defaultReturnDays = 90,
            defaultCategory = ItemCategory.TOOLS_HARDWARE,
            policyNote = "90-day return window on hand and power tools",
        ),
        StorePolicyPreset(
            canonicalName = "Samsung Direct",
            aliases = listOf("samsung.com", "samsung experience", "samsung electronics"),
            defaultReturnDays = 15,
            defaultCategory = ItemCategory.ELECTRONICS,
            policyNote = "15-day return window from delivery on mobile and display hardware",
        ),
        StorePolicyPreset(
            canonicalName = "Sur La Table",
            aliases = listOf("surlatable", "sur la table #"),
            defaultReturnDays = 30,
            defaultCategory = ItemCategory.KITCHEN_APPLIANCE,
            policyNote = "30-day return window on culinary appliances and cookware",
        ),
        StorePolicyPreset(
            canonicalName = "Dell Direct",
            aliases = listOf("dell.com", "dell technologies", "dell outlet"),
            defaultReturnDays = 30,
            defaultCategory = ItemCategory.OFFICE_DEDUCTIBLE,
            policyNote = "30-day return window on business laptops, docks, and displays",
        ),
    )

    val semanticClusters: List<SemanticConceptCluster> = listOf(
        SemanticConceptCluster(
            conceptName = "kitchen_appliance",
            categoryHint = ItemCategory.KITCHEN_APPLIANCE,
            terms = setOf(
                "kitchen", "appliance", "mixer", "kitchenaid", "blender", "espresso",
                "coffee", "toaster", "airfryer", "microwave", "dishwasher", "bosch",
                "refrigerator", "stove", "oven", "cookware", "stand", "bakeware",
                "culinary", "ksm150",
            ),
        ),
        SemanticConceptCluster(
            conceptName = "winter_auto_tires",
            categoryHint = ItemCategory.AUTO_TIRES,
            terms = setOf(
                "winter", "snow", "cold", "ice", "tire", "tires", "michelin",
                "bridgestone", "x-ice", "blizzak", "wheel", "automotive", "alignment",
                "tread", "car", "vehicle", "sedan", "suv", "garage", "mounting",
            ),
        ),
        SemanticConceptCluster(
            conceptName = "power_tools_hardware",
            categoryHint = ItemCategory.TOOLS_HARDWARE,
            terms = setOf(
                "drill", "saw", "dewalt", "milwaukee", "makita", "ryobi", "wrench",
                "driver", "battery", "brushless", "hammer", "lumber", "hardware",
                "workshop", "contractor", "tool", "tools", "fastener", "compressor",
            ),
        ),
        SemanticConceptCluster(
            conceptName = "computing_office",
            categoryHint = ItemCategory.OFFICE_DEDUCTIBLE,
            terms = setOf(
                "laptop", "macbook", "notebook", "monitor", "keyboard", "desk", "dock",
                "printer", "scanner", "office", "deductible", "business", "workstation",
                "usb", "thunderbolt", "apple", "dell", "thinkpad", "ssd",
            ),
        ),
        SemanticConceptCluster(
            conceptName = "home_audio_tv",
            categoryHint = ItemCategory.ELECTRONICS,
            terms = setOf(
                "television", "oled", "speaker", "soundbar", "headphones", "sony",
                "lg", "samsung", "bose", "camera", "lens", "console", "gaming",
                "router", "wifi", "electronics", "gadget",
            ),
        ),
        SemanticConceptCluster(
            conceptName = "laundry_hvac",
            categoryHint = ItemCategory.KITCHEN_APPLIANCE,
            terms = setOf(
                "washer", "dryer", "laundry", "hvac", "thermostat", "vacuum", "dyson",
                "purifier", "humidifier", "dehumidifier", "filter", "heater", "fan",
            ),
        ),
        SemanticConceptCluster(
            conceptName = "home_furniture",
            categoryHint = ItemCategory.HOME_FURNITURE,
            terms = setOf(
                "sofa", "chair", "mattress", "table", "bookshelf", "lamp", "ergonomic",
                "ikea", "herman", "desk", "cabinet", "rug", "furniture",
            ),
        ),
        SemanticConceptCluster(
            conceptName = "outdoor_gear",
            categoryHint = ItemCategory.APPAREL_GEAR,
            terms = setOf(
                "tent", "jacket", "backpack", "boots", "hiking", "camping", "bike",
                "bicycle", "helmet", "kayak", "outdoor", "rei", "trail",
            ),
        ),
        SemanticConceptCluster(
            conceptName = "tax_business",
            categoryHint = ItemCategory.OFFICE_DEDUCTIBLE,
            terms = setOf(
                "tax", "deductible", "expense", "invoice", "deduction", "irs",
                "business", "client", "freelance", "software", "supply", "equipment",
            ),
        ),
        SemanticConceptCluster(
            conceptName = "warranty_claim",
            categoryHint = null,
            terms = setOf(
                "warranty", "guarantee", "serial", "model", "defect", "replacement",
                "repair", "claim", "rma", "manufacturer", "protection", "coverage",
            ),
        ),
        SemanticConceptCluster(
            conceptName = "mobile_wearables",
            categoryHint = ItemCategory.ELECTRONICS,
            terms = setOf(
                "phone", "smartphone", "iphone", "android", "pixel", "tablet", "ipad",
                "watch", "smartwatch", "earbuds", "airpods", "charger", "cable", "case",
            ),
        ),
        SemanticConceptCluster(
            conceptName = "smart_home_security",
            categoryHint = ItemCategory.ELECTRONICS,
            terms = setOf(
                "doorbell", "smart", "hub", "sensor", "lock", "security", "alarm",
                "ring", "nest", "zigbee", "automation", "bulb", "switch", "camera",
            ),
        ),
        SemanticConceptCluster(
            conceptName = "auto_maintenance",
            categoryHint = ItemCategory.AUTO_TIRES,
            terms = setOf(
                "alternator", "brake", "rotor", "oil", "coolant", "wiper", "headlight",
                "spark", "obd", "autozone", "oreilly", "jack", "battery", "car",
            ),
        ),
        SemanticConceptCluster(
            conceptName = "lighting_fixtures",
            categoryHint = ItemCategory.HOME_FURNITURE,
            terms = setOf(
                "chandelier", "sconce", "pendant", "led", "dimmer", "ceiling",
                "fixture", "floorlamp", "bedside", "shade", "brass", "lighting", "lamp",
            ),
        ),
        SemanticConceptCluster(
            conceptName = "cycling_sports",
            categoryHint = ItemCategory.APPAREL_GEAR,
            terms = setOf(
                "cycling", "gravel", "mountain", "pedal", "derailleur", "pannier",
                "rack", "ski", "snowboard", "climbing", "harness", "wetsuit", "fitness",
            ),
        ),
    )

    /**
     * Matches the first retailer preset whose canonical name or alias appears in [rawText].
     */
    fun matchStorePreset(rawText: String): StorePolicyPreset? {
        if (rawText.isBlank()) return null
        val normalized = rawText.lowercase()
        return storePresets.firstOrNull { preset ->
            normalized.contains(preset.canonicalName.lowercase()) ||
                preset.aliases.any { alias -> normalized.contains(alias.lowercase()) }
        }
    }

    /**
     * Infers the most likely [ItemCategory] from token hits across semantic clusters,
     * falling back to the matched store preset default or [ItemCategory.OTHER].
     */
    fun inferCategoryFromText(rawText: String): ItemCategory {
        val tokens = tokenize(rawText)
        if (tokens.isNotEmpty()) {
            val bestCluster = semanticClusters
                .filter { it.categoryHint != null }
                .maxByOrNull { cluster -> tokens.count { it in cluster.terms } }
            val hitCount = bestCluster?.let { cluster -> tokens.count { it in cluster.terms } } ?: 0
            if (hitCount > 0 && bestCluster?.categoryHint != null) {
                return bestCluster.categoryHint
            }
        }
        return matchStorePreset(rawText)?.defaultCategory ?: ItemCategory.OTHER
    }

    /**
     * Expands normalized query tokens with related cluster terms and concept names.
     */
    fun expandSemanticTerms(tokens: List<String>): Map<String, Double> {
        val normalizedTokens = tokens.map { it.trim().lowercase() }.filter { it.isNotEmpty() }
        if (normalizedTokens.isEmpty()) return emptyMap()

        val weights = LinkedHashMap<String, Double>()
        for (token in normalizedTokens) {
            weights[token] = 1.0
        }

        for (cluster in semanticClusters) {
            if (!clusterMatchesTokens(cluster, normalizedTokens)) continue
            weights[cluster.conceptName] = maxOf(weights[cluster.conceptName] ?: 0.0, CONCEPT_NAME_WEIGHT)
            for (term in cluster.terms) {
                weights[term] = maxOf(weights[term] ?: 0.0, CLUSTER_TERM_WEIGHT)
            }
        }
        return weights
    }

    private fun clusterMatchesTokens(
        cluster: SemanticConceptCluster,
        tokens: List<String>,
    ): Boolean = tokens.any { query ->
        query in cluster.terms || prefixMatchesCluster(query, cluster.terms)
    }

    private fun prefixMatchesCluster(
        query: String,
        terms: Set<String>,
    ): Boolean = query.length >= MIN_PREFIX_LENGTH &&
        terms.any { term ->
            term.startsWith(query) || (term.length >= MIN_PREFIX_LENGTH && query.startsWith(term))
        }

    private fun tokenize(rawText: String): List<String> = rawText
        .lowercase()
        .split(tokenSplitRegex)
        .filter { it.isNotBlank() }
}
