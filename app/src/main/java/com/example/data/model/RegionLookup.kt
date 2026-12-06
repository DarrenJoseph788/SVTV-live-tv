package com.example.data.model

object RegionLookup {

    const val REGION_AFRICA = "Africa"
    const val REGION_AMERICAS = "Americas"
    const val REGION_ASIA = "Asia"
    const val REGION_EUROPE = "Europe"
    const val REGION_OCEANIA = "Oceania"
    const val REGION_OTHER = "Other"

    val filterRegions = listOf(
        REGION_AFRICA,
        REGION_AMERICAS,
        REGION_ASIA,
        REGION_EUROPE,
        REGION_OCEANIA
    )

    private val africaCodes = setOf(
        "AO", "BF", "BI", "BJ", "BW", "CD", "CF", "CG", "CI", "CM", "CV", "DJ", "DZ",
        "EG", "EH", "ER", "ET", "GA", "GH", "GM", "GN", "GQ", "GW", "KE", "KM", "LR",
        "LS", "LY", "MA", "MG", "ML", "MR", "MU", "MW", "MZ", "NA", "NE", "NG", "RE",
        "RW", "SC", "SD", "SH", "SL", "SN", "SO", "SS", "ST", "SZ", "TD", "TG", "TN",
        "TZ", "UG", "YT", "ZA", "ZM", "ZW"
    )

    private val americasCodes = setOf(
        "AG", "AI", "AR", "AW", "BB", "BL", "BM", "BO", "BQ", "BR", "BS", "BZ", "CA",
        "CL", "CO", "CR", "CU", "CW", "DM", "DO", "EC", "FK", "GD", "GF", "GL", "GP",
        "GT", "GY", "HN", "HT", "JM", "KN", "KY", "LC", "MF", "MQ", "MS", "MX", "NI",
        "PA", "PE", "PM", "PR", "PY", "SR", "SV", "SX", "TC", "TT", "US", "UY", "VC",
        "VE", "VG", "VI"
    )

    private val asiaCodes = setOf(
        "AE", "AF", "AM", "AZ", "BD", "BH", "BN", "BT", "CN", "CY", "GE", "HK", "ID",
        "IL", "IN", "IQ", "IR", "JO", "JP", "KG", "KH", "KP", "KR", "KW", "KZ", "LA",
        "LB", "LK", "MM", "MN", "MO", "MV", "MY", "NP", "OM", "PH", "PK", "PS", "QA",
        "SA", "SG", "SY", "TH", "TJ", "TL", "TM", "TR", "TW", "UZ", "VN", "YE"
    )

    private val europeCodes = setOf(
        "AD", "AL", "AT", "AX", "BA", "BE", "BG", "BY", "CH", "CZ", "DE", "DK", "EE",
        "ES", "FI", "FO", "FR", "GB", "GG", "GI", "GR", "HR", "HU", "IE", "IM", "IS",
        "IT", "JE", "LI", "LT", "LU", "LV", "MC", "MD", "ME", "MK", "MT", "NL", "NO",
        "PL", "PT", "RO", "RS", "RU", "SE", "SI", "SJ", "SK", "SM", "UA", "UK", "VA",
        "XK"
    )

    private val oceaniaCodes = setOf(
        "AS", "AU", "CK", "FJ", "FM", "GU", "KI", "MH", "MP", "NC", "NF", "NR", "NU",
        "NZ", "PF", "PG", "PN", "PW", "SB", "TK", "TO", "TV", "UM", "VU", "WF", "WS"
    )

    fun regionForCountryCode(code: String): String {
        val upper = code.trim().uppercase()
        return when {
            upper in africaCodes -> REGION_AFRICA
            upper in americasCodes -> REGION_AMERICAS
            upper in asiaCodes -> REGION_ASIA
            upper in europeCodes -> REGION_EUROPE
            upper in oceaniaCodes -> REGION_OCEANIA
            else -> REGION_OTHER
        }
    }

    fun flagEmoji(code: String, providedFlag: String?): String {
        if (!providedFlag.isNullOrBlank()) return providedFlag
        val upper = code.trim().uppercase()
        if (upper.length != 2 || !upper.all { it in 'A'..'Z' }) return "🌐"
        val first = Character.codePointAt(upper, 0) - 'A'.code + 0x1F1E6
        val second = Character.codePointAt(upper, 1) - 'A'.code + 0x1F1E6
        return String(Character.toChars(first)) + String(Character.toChars(second))
    }
}
