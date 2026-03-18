package com.receiptscan.util

object ReceiptPromptBuilder {

    fun buildExtractionPrompt(ocrText: String): String {
        return """
You are a receipt data extraction assistant. Extract structured data from the following receipt OCR text.

Return ONLY a valid JSON object with these exact fields (no markdown, no explanation):
{
  "vendor": "store/restaurant name",
  "date": "YYYY-MM-DD format or empty string",
  "totalAmount": 0.00,
  "taxAmount": 0.00,
  "subtotal": 0.00,
  "currency": "USD",
  "category": "one of: Food & Dining, Office Supplies, Client Meeting, Travel & Fuel, Job Materials, Utilities, Software & Tech, Medical, Entertainment, Other",
  "lineItems": [
    {
      "description": "item name",
      "quantity": 1.0,
      "unitPrice": 0.00,
      "totalPrice": 0.00
    }
  ]
}

Rules:
- Use 0.00 for any amounts not found
- Use empty string "" for text not found
- Categorize based on vendor name and items purchased
- Parse all monetary values as numbers (no currency symbols)
- If no line items are clearly listed, return empty array []

Receipt OCR Text:
---
$ocrText
---

Return only the JSON object:
""".trimIndent()
    }
}
