package com.receiptscan.data.remote.models

import com.google.gson.annotations.SerializedName

data class ClaudeRequest(
    val model: String = "claude-haiku-4-5-20251001",
    @SerializedName("max_tokens")
    val maxTokens: Int = 1024,
    val messages: List<ClaudeMessage>
)

data class ClaudeMessage(
    val role: String,
    val content: String
)

data class ClaudeResponse(
    val id: String,
    val type: String,
    val role: String,
    val content: List<ClaudeContent>,
    val model: String,
    @SerializedName("stop_reason")
    val stopReason: String?,
    val usage: ClaudeUsage?
)

data class ClaudeContent(
    val type: String,
    val text: String
)

data class ClaudeUsage(
    @SerializedName("input_tokens")
    val inputTokens: Int,
    @SerializedName("output_tokens")
    val outputTokens: Int
)

data class ExtractedReceiptData(
    val vendor: String = "",
    val date: String = "",
    val totalAmount: Double = 0.0,
    val taxAmount: Double = 0.0,
    val subtotal: Double = 0.0,
    val currency: String = "USD",
    val category: String = "Other",
    val lineItems: List<ExtractedLineItem> = emptyList()
)

data class ExtractedLineItem(
    val description: String = "",
    val quantity: Double = 1.0,
    val unitPrice: Double = 0.0,
    val totalPrice: Double = 0.0
)
