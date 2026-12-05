package com.mermela.nearby.core.language

import android.content.res.Resources
import java.util.Currency
import java.util.Locale

private val fallbackCountryByLanguage = mapOf(
    "tr" to "TR",
    "de" to "DE",
    "fr" to "FR",
    "es" to "ES",
    "it" to "IT",
    "pt" to "PT",
    "ru" to "RU",
    "en" to "US"
)

fun resolvedAppCountryCode(languageCode: String? = null): String {
    val systemLocale = runCatching { Resources.getSystem().configuration.locales[0] }.getOrNull()
    val systemCountry = systemLocale
        ?.country
        ?.takeIf { it.length == 2 }
        ?.uppercase(Locale.ROOT)

    val defaultCountry = Locale.getDefault()
        .country
        .takeIf { it.length == 2 }
        ?.uppercase(Locale.ROOT)

    return systemCountry
        ?: defaultCountry
        ?: fallbackCountryByLanguage[normalizedAppLanguageCode(languageCode)]
        ?: "US"
}

fun resolvedAppCurrencyCode(languageCode: String? = null): String {
    val countryCode = resolvedAppCountryCode(languageCode)
    return runCatching {
        Currency.getInstance(Locale("", countryCode)).currencyCode
    }.getOrElse {
        when (countryCode) {
            "TR" -> "TRY"
            "GB" -> "GBP"
            "DE", "FR", "ES", "IT", "PT" -> "EUR"
            else -> "USD"
        }
    }
}
