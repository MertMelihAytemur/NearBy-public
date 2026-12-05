package com.mermela.nearby.core.language

fun normalizedAppLanguageCode(languageCode: String?): String {
    val normalized = languageCode?.lowercase().orEmpty()
    return when (normalized) {
        "tr", "de", "it", "fr", "ru", "pt", "es" -> normalized
        else -> "en"
    }
}

fun speechLocaleTagForLanguage(languageCode: String): String {
    return when (normalizedAppLanguageCode(languageCode)) {
        "tr" -> "tr-TR"
        "de" -> "de-DE"
        "it" -> "it-IT"
        "fr" -> "fr-FR"
        "ru" -> "ru-RU"
        "pt" -> "pt-PT"
        "es" -> "es-ES"
        else -> "en-US"
    }
}
