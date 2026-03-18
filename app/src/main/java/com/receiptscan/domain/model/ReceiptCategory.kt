package com.receiptscan.domain.model

enum class ReceiptCategory(val displayName: String, val emoji: String) {
    FOOD_DINING("Food & Dining", "🍽️"),
    OFFICE_SUPPLIES("Office Supplies", "📎"),
    CLIENT_MEETING("Client Meeting", "🤝"),
    TRAVEL_FUEL("Travel & Fuel", "✈️"),
    JOB_MATERIALS("Job Materials", "🔧"),
    UTILITIES("Utilities", "💡"),
    SOFTWARE_TECH("Software & Tech", "💻"),
    MEDICAL("Medical", "🏥"),
    ENTERTAINMENT("Entertainment", "🎭"),
    OTHER("Other", "📦");

    companion object {
        fun fromString(value: String): ReceiptCategory {
            return values().find {
                it.displayName.equals(value, ignoreCase = true) ||
                        it.name.equals(value, ignoreCase = true)
            } ?: OTHER
        }

        fun getAllCategories(): List<String> = values().map { it.displayName }
    }
}
