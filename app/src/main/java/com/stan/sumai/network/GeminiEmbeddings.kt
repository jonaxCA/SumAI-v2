package com.stan.sumai.network

/** Petición de embeddings por lote: un vector por cada elemento de [requests]. */
data class BatchEmbedRequest(val requests: List<EmbedRequest>)

data class EmbedRequest(
    val model: String,
    val content: Content,
    val outputDimensionality: Int
)

data class BatchEmbedResponse(val embeddings: List<EmbeddingValues>?)

class EmbeddingValues(val values: FloatArray?)
