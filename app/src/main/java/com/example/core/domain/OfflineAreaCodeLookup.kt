package com.example.core.domain

/**
 * Lightweight 100% offline country & area code lookup for live in-call caller tags.
 */
object OfflineAreaCodeLookup {

    private val countryPrefixes = listOf(
        "+91" to "India",
        "+1" to "US / Canada",
        "+44" to "United Kingdom",
        "+61" to "Australia",
        "+49" to "Germany",
        "+33" to "France",
        "+81" to "Japan",
        "+65" to "Singapore",
        "+971" to "UAE",
        "+966" to "Saudi Arabia",
        "+55" to "Brazil",
        "+34" to "Spain",
        "+39" to "Italy",
        "+31" to "Netherlands",
        "+46" to "Sweden",
        "+41" to "Switzerland",
        "+64" to "New Zealand",
        "+82" to "South Korea",
        "+86" to "China",
        "+27" to "South Africa",
        "+52" to "Mexico",
        "+62" to "Indonesia",
        "+60" to "Malaysia",
        "+66" to "Thailand",
        "+63" to "Philippines"
    )

    private val indiaCities = mapOf(
        "11" to "Delhi, IN",
        "22" to "Mumbai, IN",
        "80" to "Bengaluru, IN",
        "44" to "Chennai, IN",
        "40" to "Hyderabad, IN",
        "33" to "Kolkata, IN",
        "20" to "Pune, IN",
        "79" to "Ahmedabad, IN",
        "140" to "Telemarketer"
    )

    private val usAreas = mapOf(
        "212" to "New York, NY",
        "646" to "New York, NY",
        "415" to "San Francisco, CA",
        "310" to "Los Angeles, CA",
        "312" to "Chicago, IL",
        "206" to "Seattle, WA",
        "512" to "Austin, TX",
        "617" to "Boston, MA",
        "305" to "Miami, FL",
        "404" to "Atlanta, GA",
        "800" to "Toll-Free",
        "888" to "Toll-Free",
        "877" to "Toll-Free"
    )

    fun lookup(rawNumber: String): String? {
        val compact = rawNumber.filter { it.isDigit() || it == '+' }
        if (compact.length < 3) return null

        if (compact.startsWith("140")) return "Telemarketer"
        if (compact.startsWith("+91")) {
            val rest = compact.removePrefix("+91")
            if (rest.startsWith("140")) return "Telemarketer"
            if (rest.length >= 2) {
                indiaCities[rest.take(3)]?.let { return it }
                indiaCities[rest.take(2)]?.let { return it }
            }
            return "India"
        }
        if (compact.startsWith("+1") && compact.length >= 5) {
            val area = compact.substring(2, 5)
            return usAreas[area] ?: "US / Canada"
        }
        if (compact.length == 10 && compact.all { it.isDigit() }) {
            usAreas[compact.take(3)]?.let { return it }
        }
        for ((prefix, label) in countryPrefixes) {
            if (compact.startsWith(prefix)) return label
        }
        return null
    }
}
