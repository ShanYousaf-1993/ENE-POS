package com.example.data

/**
 * Centralized configuration for ENE POS - Eat & Earn.
 */
object ApiConfig {
    const val API_URL: String =
        "https://script.google.com/macros/s/AKfycbwWhSYqHE9quljKcgBkF3Zoo_GamQ1VmlxCWXwBXofmKD1IIExV14ziGudswkZnM50VYA/exec"

    const val RESTAURANT_BRAND: String = "Eat N Earn (ENE)"
    const val POS_TITLE: String = "ENE POS - Eat & Earn"
    const val BRAND_TAGLINE: String = "Where Cravings Come True"
    const val BRAND_SLOGAN: String = "Quality is our Priority / A Slice of Happiness in Every Bite!"
    const val BRANCH_HEADER: String = "Samundri Road, Hari Singh Pul"
    const val BRANCH_FULL_ADDRESS: String = "Samundri Road, Hari Singh Pul, Faisalabad"
    const val BRANCH_ADDRESS_OFFICIAL: String = "Main Samundri Road, Hari Singh Pul, Faisalabad"
    const val BRANCH_PHONE: String = "0304-0231684"
    const val BRANCH_WHATSAPP_INTL: String = "923040231684"
    const val CURRENCY_SYMBOL: String = "Rs."
    const val AUTO_REFRESH_INTERVAL_MS: Long = 30_000L

    fun isPlaceholderUrl(url: String): Boolean {
        val trimmed = url.trim()
        return trimmed.isEmpty() ||
            trimmed.contains("YOUR_GOOGLE_APPS_SCRIPT_DEPLOYMENT_ID", ignoreCase = true) ||
            (!trimmed.startsWith("https://") && !trimmed.startsWith("http://"))
    }
}
