package io.appfactory.keepbill.domain.search

import kotlin.math.ln
import kotlin.math.sqrt

internal object SemanticVectorMath {
    fun computeIdf(docs: List<Map<String, Double>>): Map<String, Double> {
        val df = mutableMapOf<String, Int>()
        for (doc in docs) {
            for (term in doc.keys) {
                df[term] = (df[term] ?: 0) + 1
            }
        }
        val n = docs.size.toDouble().coerceAtLeast(1.0)
        return df.mapValues { (_, count) -> ln((n + 1.0) / (count + 0.5)) + 1.0 }
    }

    fun buildWeightedVector(
        termWeights: Map<String, Double>,
        idf: Map<String, Double>,
    ): Map<String, Double> = termWeights.mapValues { (term, tf) ->
        val termIdf = idf[term] ?: 1.2
        (1.0 + ln(tf.coerceAtLeast(0.01))) * termIdf
    }

    fun cosineSimilarity(
        a: Map<String, Double>,
        b: Map<String, Double>,
    ): Double {
        if (a.isEmpty() || b.isEmpty()) return 0.0
        var dot = 0.0
        var normA = 0.0
        var normB = 0.0
        for ((k, va) in a) {
            normA += va * va
            b[k]?.let { vb -> dot += va * vb }
        }
        for (vb in b.values) {
            normB += vb * vb
        }
        val denom = sqrt(normA) * sqrt(normB)
        return if (denom <= 1e-9) 0.0 else dot / denom
    }

    fun charTrigramOverlap(
        queryTokens: List<String>,
        docTerms: Set<String>,
    ): Double {
        val qGrams = queryTokens.flatMap { trigrams(it) }.toSet()
        val dGrams = docTerms.asSequence().filter { it.length >= 3 }.flatMap { trigrams(it) }.toSet()
        return if (qGrams.isEmpty() || dGrams.isEmpty()) {
            0.0
        } else {
            qGrams.count { it in dGrams }.toDouble() / qGrams.size.toDouble()
        }
    }

    private fun trigrams(token: String): List<String> = if (token.length < 3) {
        listOf(token)
    } else {
        (0..token.length - 3).map { token.substring(it, it + 3) }
    }
}
