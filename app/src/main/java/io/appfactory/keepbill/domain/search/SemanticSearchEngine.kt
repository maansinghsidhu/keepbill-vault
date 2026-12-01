package io.appfactory.keepbill.domain.search

import io.appfactory.keepbill.domain.catalog.SemanticConceptCluster
import io.appfactory.keepbill.domain.catalog.WarrantyPolicyCatalog
import io.appfactory.keepbill.domain.model.SemanticSearchHit
import io.appfactory.keepbill.domain.model.VaultItem
import java.util.Locale

/**
 * 100% offline on-device Semantic Receipt Search engine using TF-IDF + synonym-expanded
 * concept vector cosine similarity so natural queries (e.g. "kitchen appliance", "winter tires")
 * surface relevant vaulted items even without exact keyword matches.
 */
object SemanticSearchEngine {
    private val tokenSplitRegex = Regex("""[^a-z0-9]+""")

    fun search(
        query: String,
        items: List<VaultItem>,
        minScore: Double = 0.08,
    ): List<SemanticSearchHit> {
        val queryTokens = tokenize(query)
        if (queryTokens.isEmpty() || items.isEmpty()) return emptyList()

        val docTokenMaps = items.map { buildDocumentTerms(it) }
        val idf = SemanticVectorMath.computeIdf(docTokenMaps)
        val expandedQueryWeights = WarrantyPolicyCatalog.expandSemanticTerms(queryTokens)
        val queryVector = SemanticVectorMath.buildWeightedVector(expandedQueryWeights, idf)

        val hits = mutableListOf<SemanticSearchHit>()
        items.forEachIndexed { idx, item ->
            val docWeights = docTokenMaps[idx]
            val docVector = SemanticVectorMath.buildWeightedVector(docWeights, idf)
            val cosine = SemanticVectorMath.cosineSimilarity(queryVector, docVector)
            val directPhraseBoost =
                if (itemSearchText(item).contains(query.trim().lowercase(Locale.US))) 0.35 else 0.0
            val trigramBoost = SemanticVectorMath.charTrigramOverlap(queryTokens, docWeights.keys) * 0.22
            val finalScore = (cosine + directPhraseBoost + trigramBoost).coerceAtMost(1.5)

            if (finalScore >= minScore) {
                val matchedConcepts = findMatchedConcepts(queryTokens, expandedQueryWeights.keys, docWeights.keys)
                hits += SemanticSearchHit(item = item, score = finalScore, matchedConcepts = matchedConcepts)
            }
        }
        return hits.sortedByDescending { it.score }
    }

    internal fun tokenize(raw: String): List<String> = raw
        .lowercase(Locale.US)
        .split(tokenSplitRegex)
        .filter { it.length >= 2 }

    private fun itemSearchText(item: VaultItem): String = buildString {
        append(item.title).append(' ')
        append(item.merchant).append(' ')
        append(item.category.displayName).append(' ')
        append(item.modelNumber).append(' ')
        append(item.serialNumber).append(' ')
        append(item.sku).append(' ')
        append(item.notes).append(' ')
        append(item.tags.joinToString(" ")).append(' ')
        append(item.lineItems.joinToString(" ") { "${it.name} ${it.sku} ${it.modelNumber}" }).append(' ')
        append(item.ocrRawText)
    }.lowercase(Locale.US)

    private fun buildDocumentTerms(item: VaultItem): Map<String, Double> {
        val weights = mutableMapOf<String, Double>()
        addWeightedTokens(weights, item.title, 2.2)
        addWeightedTokens(weights, item.merchant, 1.8)
        addWeightedTokens(weights, item.category.displayName, 1.5)
        addWeightedTokens(weights, "${item.modelNumber} ${item.serialNumber} ${item.sku}", 2.0)
        addWeightedTokens(weights, "${item.notes} ${item.tags.joinToString(" ")}", 1.4)
        addWeightedTokens(weights, item.lineItems.joinToString(" ") { it.name }, 1.6)
        addWeightedTokens(weights, item.ocrRawText, 0.9)

        if (item.isTaxDeductible) {
            weights["deductible"] = (weights["deductible"] ?: 0.0) + 1.2
            weights["tax"] = (weights["tax"] ?: 0.0) + 1.0
        }

        val directDocTokens = weights.keys.toList()
        WarrantyPolicyCatalog.semanticClusters.forEach { cluster ->
            expandClusterIntoDoc(cluster, item, directDocTokens, weights)
        }
        return weights
    }

    private fun addWeightedTokens(
        weights: MutableMap<String, Double>,
        text: String,
        weight: Double,
    ) {
        for (t in tokenize(text)) {
            weights[t] = (weights[t] ?: 0.0) + weight
        }
    }

    private fun expandClusterIntoDoc(
        cluster: SemanticConceptCluster,
        item: VaultItem,
        directDocTokens: List<String>,
        weights: MutableMap<String, Double>,
    ) {
        val matchesCategory = cluster.categoryHint == item.category
        val hits = directDocTokens.count { it in cluster.terms }
        if (hits == 0 && !matchesCategory) return

        val anchorWeight = if (hits >= 2) 0.85 else 0.45
        weights[cluster.conceptName] = maxOf(weights[cluster.conceptName] ?: 0.0, anchorWeight)
        if (hits >= 1) {
            cluster.terms.forEach { term ->
                weights[term] = maxOf(weights[term] ?: 0.0, 0.35)
            }
        }
    }

    private fun findMatchedConcepts(
        queryTokens: List<String>,
        expandedTerms: Set<String>,
        docTerms: Set<String>,
    ): List<String> {
        val direct = queryTokens.filter { it in docTerms }
        val concepts =
            WarrantyPolicyCatalog.semanticClusters
                .filter { cluster ->
                    cluster.conceptName in expandedTerms &&
                        (cluster.conceptName in docTerms || cluster.terms.any { it in docTerms })
                }.map { it.conceptName.replace('_', ' ') }
        return (direct + concepts).distinct().take(4)
    }
}
