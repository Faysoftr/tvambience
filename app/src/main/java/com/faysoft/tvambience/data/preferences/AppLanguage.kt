package com.faysoft.tvambience.data.preferences

import java.util.Locale

enum class AppLanguage(val tag: String, val nativeName: String) {
    SYSTEM("", ""),
    TURKISH("tr", "Türkçe"),
    ENGLISH("en", "English"),
    CHINESE("zh", "中文"),
    HINDI("hi", "हिन्दी"),
    SPANISH("es", "Español"),
    ARABIC("ar", "العربية"),
    FRENCH("fr", "Français"),
    PORTUGUESE("pt", "Português"),
    RUSSIAN("ru", "Русский"),
    GERMAN("de", "Deutsch"),
    JAPANESE("ja", "日本語");

    companion object {
        val SUPPORTED_LANGUAGE_CODES: Set<String> =
            entries.mapNotNull { it.tag.ifEmpty { null } }.toSet()

        fun fromTag(tag: String?): AppLanguage {
            val normalized = tag?.trim()?.lowercase(Locale.ROOT).orEmpty()
            return entries.firstOrNull { it.tag == normalized } ?: SYSTEM
        }

        fun step(current: AppLanguage, delta: Int): AppLanguage {
            val all = entries
            if (all.isEmpty()) return SYSTEM
            val idx = all.indexOf(current).coerceAtLeast(0)
            val nextIdx = ((idx + delta) % all.size + all.size) % all.size
            return all[nextIdx]
        }

        fun resolveEffectiveCode(savedTag: String?, systemLocaleLanguage: String?): String {
            val explicit = savedTag?.trim()?.lowercase(Locale.ROOT).orEmpty()
            if (explicit.isNotEmpty() && explicit in SUPPORTED_LANGUAGE_CODES) {
                return explicit
            }
            val sys = systemLocaleLanguage
                ?.trim()
                ?.lowercase(Locale.ROOT)
                ?.substringBefore('-')
                ?.substringBefore('_')
                .orEmpty()
            return if (sys in SUPPORTED_LANGUAGE_CODES) sys else "en"
        }

        fun isRtl(langCode: String): Boolean = langCode.equals("ar", ignoreCase = true)
    }
}
