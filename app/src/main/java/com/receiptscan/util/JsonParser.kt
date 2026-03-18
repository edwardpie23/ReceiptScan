package com.receiptscan.util

import com.google.gson.Gson
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import com.receiptscan.data.remote.models.ExtractedLineItem
import com.receiptscan.data.remote.models.ExtractedReceiptData

fun parseExtractedData(jsonText: String): ExtractedReceiptData {
    return try {
        val cleaned = cleanJsonText(jsonText)
        val gson = Gson()
        val jsonObject = JsonParser.parseString(cleaned).asJsonObject

        val lineItems = mutableListOf<ExtractedLineItem>()
        if (jsonObject.has("lineItems") && jsonObject.get("lineItems").isJsonArray) {
            jsonObject.getAsJsonArray("lineItems").forEach { element ->
                if (element.isJsonObject) {
                    val item = element.asJsonObject
                    lineItems.add(
                        ExtractedLineItem(
                            description = item.getStringOrDefault("description"),
                            quantity = item.getDoubleOrDefault("quantity", 1.0),
                            unitPrice = item.getDoubleOrDefault("unitPrice"),
                            totalPrice = item.getDoubleOrDefault("totalPrice")
                        )
                    )
                }
            }
        }

        ExtractedReceiptData(
            vendor = jsonObject.getStringOrDefault("vendor"),
            date = jsonObject.getStringOrDefault("date"),
            totalAmount = jsonObject.getDoubleOrDefault("totalAmount"),
            taxAmount = jsonObject.getDoubleOrDefault("taxAmount"),
            subtotal = jsonObject.getDoubleOrDefault("subtotal"),
            currency = jsonObject.getStringOrDefault("currency", "USD"),
            category = jsonObject.getStringOrDefault("category", "Other"),
            lineItems = lineItems
        )
    } catch (e: Exception) {
        ExtractedReceiptData()
    }
}

private fun cleanJsonText(text: String): String {
    val jsonPattern = Regex("""\{.*\}""", setOf(RegexOption.DOT_MATCHES_ALL))
    return jsonPattern.find(text)?.value ?: text
}

private fun JsonObject.getStringOrDefault(key: String, default: String = ""): String {
    return try {
        if (has(key) && !get(key).isJsonNull) get(key).asString else default
    } catch (e: Exception) {
        default
    }
}

private fun JsonObject.getDoubleOrDefault(key: String, default: Double = 0.0): Double {
    return try {
        if (has(key) && !get(key).isJsonNull) get(key).asDouble else default
    } catch (e: Exception) {
        default
    }
}
