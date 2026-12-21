package com.eyadmkv.mawja.core.model

/**
 * A market the directory can be asked for: the code Radio Browser filters on, and the name the
 * switcher shows in each of the app's two languages. The list is static on purpose, so a market
 * does not appear or disappear with a directory response.
 */
data class Country(val code: String, val arabicName: String, val englishName: String) {

    /** The name for a language tag: English for an English build, Arabic for everything else. */
    fun name(language: String): String = if (language == "en") englishName else arabicName
}

object Countries {

    /** Egypt first: it is the default and the market the app was built for. */
    val all: List<Country> = listOf(
        Country("EG", "مصر", "Egypt"),
        Country("SA", "السعودية", "Saudi Arabia"),
        Country("AE", "الإمارات", "United Arab Emirates"),
        Country("KW", "الكويت", "Kuwait"),
        Country("QA", "قطر", "Qatar"),
        Country("BH", "البحرين", "Bahrain"),
        Country("OM", "عُمان", "Oman"),
        Country("JO", "الأردن", "Jordan"),
        Country("LB", "لبنان", "Lebanon"),
        Country("SY", "سوريا", "Syria"),
        Country("PS", "فلسطين", "Palestine"),
        Country("IQ", "العراق", "Iraq"),
        Country("YE", "اليمن", "Yemen"),
        Country("SD", "السودان", "Sudan"),
        Country("LY", "ليبيا", "Libya"),
        Country("TN", "تونس", "Tunisia"),
        Country("DZ", "الجزائر", "Algeria"),
        Country("MA", "المغرب", "Morocco"),
        Country("MR", "موريتانيا", "Mauritania"),
        Country("SO", "الصومال", "Somalia"),
        Country("TR", "تركيا", "Turkey"),
        Country("GB", "بريطانيا", "Britain"),
        Country("FR", "فرنسا", "France"),
        Country("DE", "ألمانيا", "Germany"),
        Country("US", "الولايات المتحدة", "United States"),
    )

    val default: Country = all.first()

    fun byCode(code: String?): Country? = all.firstOrNull { it.code == code }

    /** The market's name in [language]; an unknown code reads as the default market. */
    fun nameOf(code: String?, language: String): String =
        (byCode(code) ?: default).name(language)
}
