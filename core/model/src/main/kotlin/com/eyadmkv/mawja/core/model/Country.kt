package com.eyadmkv.mawja.core.model

/**
 * A market the directory can be asked for: the code Radio Browser filters on, and the Arabic name
 * the switcher shows. The list is static on purpose. The directory's own country names are in
 * English, and the app is Arabic only.
 */
data class Country(val code: String, val arabicName: String)

object Countries {

    /** Egypt first: it is the default and the market the app was built for. */
    val all: List<Country> = listOf(
        Country("EG", "مصر"),
        Country("SA", "السعودية"),
        Country("AE", "الإمارات"),
        Country("KW", "الكويت"),
        Country("QA", "قطر"),
        Country("BH", "البحرين"),
        Country("OM", "عُمان"),
        Country("JO", "الأردن"),
        Country("LB", "لبنان"),
        Country("SY", "سوريا"),
        Country("PS", "فلسطين"),
        Country("IQ", "العراق"),
        Country("YE", "اليمن"),
        Country("SD", "السودان"),
        Country("LY", "ليبيا"),
        Country("TN", "تونس"),
        Country("DZ", "الجزائر"),
        Country("MA", "المغرب"),
        Country("MR", "موريتانيا"),
        Country("SO", "الصومال"),
        Country("TR", "تركيا"),
        Country("GB", "بريطانيا"),
        Country("FR", "فرنسا"),
        Country("DE", "ألمانيا"),
        Country("US", "الولايات المتحدة"),
    )

    val default: Country = all.first()

    fun byCode(code: String?): Country? = all.firstOrNull { it.code == code }

    fun nameOf(code: String?): String = byCode(code)?.arabicName ?: default.arabicName
}
