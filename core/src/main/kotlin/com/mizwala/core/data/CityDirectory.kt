package com.mizwala.core.data

import com.mizwala.core.model.GeoLocation

/**
 * Offline city list used when the phone has no location permission, no GPS fix, or the
 * user simply prefers to pick a place by hand. Coordinates are city-centre values; the
 * seasonal hours change by only a few seconds across a city, so this is plenty.
 */
object CityDirectory {

    val cities: List<GeoLocation> = listOf(
        // --- Saudi Arabia ---------------------------------------------------------------
        city(21.4225, 39.8262, 277.0, "Asia/Riyadh", "مكة المكرمة", "Makkah"),
        city(24.4686, 39.6142, 608.0, "Asia/Riyadh", "المدينة المنورة", "Madinah"),
        city(24.7136, 46.6753, 612.0, "Asia/Riyadh", "الرياض", "Riyadh"),
        city(21.4858, 39.1925, 12.0, "Asia/Riyadh", "جدة", "Jeddah"),
        city(26.4207, 50.0888, 5.0, "Asia/Riyadh", "الدمام", "Dammam"),
        city(26.3060, 50.2083, 7.0, "Asia/Riyadh", "الخبر", "Khobar"),
        city(25.3548, 49.5866, 160.0, "Asia/Riyadh", "الأحساء", "Al Ahsa"),
        city(18.2164, 42.5053, 2270.0, "Asia/Riyadh", "أبها", "Abha"),
        city(21.2703, 40.4158, 1879.0, "Asia/Riyadh", "الطائف", "Taif"),
        city(26.3260, 43.9750, 648.0, "Asia/Riyadh", "بريدة", "Buraidah"),
        city(27.5236, 41.6957, 980.0, "Asia/Riyadh", "حائل", "Hail"),
        city(28.3838, 36.5550, 779.0, "Asia/Riyadh", "تبوك", "Tabuk"),
        city(16.8892, 42.5511, 8.0, "Asia/Riyadh", "جازان", "Jazan"),
        city(17.4924, 44.1277, 1550.0, "Asia/Riyadh", "نجران", "Najran"),
        city(29.9697, 40.2064, 690.0, "Asia/Riyadh", "سكاكا", "Sakaka"),
        city(31.3260, 37.3750, 550.0, "Asia/Riyadh", "عرعر", "Arar"),
        city(20.0129, 41.4677, 2270.0, "Asia/Riyadh", "الباحة", "Al Baha"),
        city(28.0000, 34.6667, 5.0, "Asia/Riyadh", "نيوم", "NEOM"),

        // --- Gulf and Arab world --------------------------------------------------------
        city(25.2048, 55.2708, 5.0, "Asia/Dubai", "دبي", "Dubai"),
        city(24.4539, 54.3773, 27.0, "Asia/Dubai", "أبوظبي", "Abu Dhabi"),
        city(25.2854, 51.5310, 10.0, "Asia/Qatar", "الدوحة", "Doha"),
        city(29.3759, 47.9774, 55.0, "Asia/Kuwait", "الكويت", "Kuwait City"),
        city(26.2285, 50.5860, 10.0, "Asia/Bahrain", "المنامة", "Manama"),
        city(23.5880, 58.3829, 15.0, "Asia/Muscat", "مسقط", "Muscat"),
        city(15.3694, 44.1910, 2250.0, "Asia/Aden", "صنعاء", "Sanaa"),
        city(31.9454, 35.9284, 780.0, "Asia/Amman", "عمّان", "Amman"),
        city(31.7683, 35.2137, 754.0, "Asia/Hebron", "القدس", "Jerusalem"),
        city(31.5017, 34.4668, 14.0, "Asia/Hebron", "غزة", "Gaza"),
        city(33.8938, 35.5018, 56.0, "Asia/Beirut", "بيروت", "Beirut"),
        city(33.5138, 36.2765, 680.0, "Asia/Damascus", "دمشق", "Damascus"),
        city(33.3152, 44.3661, 34.0, "Asia/Baghdad", "بغداد", "Baghdad"),
        city(30.0444, 31.2357, 23.0, "Africa/Cairo", "القاهرة", "Cairo"),
        city(31.2001, 29.9187, 5.0, "Africa/Cairo", "الإسكندرية", "Alexandria"),
        city(15.5007, 32.5599, 385.0, "Africa/Khartoum", "الخرطوم", "Khartoum"),
        city(32.8872, 13.1913, 81.0, "Africa/Tripoli", "طرابلس", "Tripoli"),
        city(36.8065, 10.1815, 4.0, "Africa/Tunis", "تونس", "Tunis"),
        city(36.7538, 3.0588, 24.0, "Africa/Algiers", "الجزائر", "Algiers"),
        city(33.5731, -7.5898, 56.0, "Africa/Casablanca", "الدار البيضاء", "Casablanca"),
        city(34.0209, -6.8416, 75.0, "Africa/Casablanca", "الرباط", "Rabat"),
        city(11.5891, 43.1450, 15.0, "Africa/Djibouti", "جيبوتي", "Djibouti"),
        city(2.0469, 45.3182, 12.0, "Africa/Mogadishu", "مقديشو", "Mogadishu"),
        city(18.0735, -15.9582, 7.0, "Africa/Nouakchott", "نواكشوط", "Nouakchott"),

        // --- Wider Muslim world ---------------------------------------------------------
        city(41.0082, 28.9784, 39.0, "Europe/Istanbul", "إسطنبول", "Istanbul"),
        city(39.9334, 32.8597, 938.0, "Europe/Istanbul", "أنقرة", "Ankara"),
        city(35.6892, 51.3890, 1200.0, "Asia/Tehran", "طهران", "Tehran"),
        city(33.6844, 73.0479, 540.0, "Asia/Karachi", "إسلام آباد", "Islamabad"),
        city(24.8607, 67.0011, 8.0, "Asia/Karachi", "كراتشي", "Karachi"),
        city(28.6139, 77.2090, 216.0, "Asia/Kolkata", "دلهي", "Delhi"),
        city(23.8103, 90.4125, 4.0, "Asia/Dhaka", "دكا", "Dhaka"),
        city(3.1390, 101.6869, 56.0, "Asia/Kuala_Lumpur", "كوالالمبور", "Kuala Lumpur"),
        city(-6.2088, 106.8456, 8.0, "Asia/Jakarta", "جاكرتا", "Jakarta"),
        city(41.2995, 69.2401, 429.0, "Asia/Tashkent", "طشقند", "Tashkent"),
        city(34.5553, 69.2075, 1790.0, "Asia/Kabul", "كابل", "Kabul"),
        city(40.4093, 49.8671, -28.0, "Asia/Baku", "باكو", "Baku"),

        // --- Europe, Americas, Asia-Pacific ---------------------------------------------
        city(51.5074, -0.1278, 11.0, "Europe/London", "لندن", "London"),
        city(48.8566, 2.3522, 35.0, "Europe/Paris", "باريس", "Paris"),
        city(52.5200, 13.4050, 34.0, "Europe/Berlin", "برلين", "Berlin"),
        city(41.9028, 12.4964, 21.0, "Europe/Rome", "روما", "Rome"),
        city(40.4168, -3.7038, 667.0, "Europe/Madrid", "مدريد", "Madrid"),
        city(52.3676, 4.9041, -2.0, "Europe/Amsterdam", "أمستردام", "Amsterdam"),
        city(55.7558, 37.6173, 156.0, "Europe/Moscow", "موسكو", "Moscow"),
        city(59.3293, 18.0686, 28.0, "Europe/Stockholm", "ستوكهولم", "Stockholm"),
        city(59.9139, 10.7522, 23.0, "Europe/Oslo", "أوسلو", "Oslo"),
        city(69.6496, 18.9560, 10.0, "Europe/Oslo", "ترومسو", "Tromso"),
        city(40.7128, -74.0060, 10.0, "America/New_York", "نيويورك", "New York"),
        city(43.6532, -79.3832, 76.0, "America/Toronto", "تورونتو", "Toronto"),
        city(41.8781, -87.6298, 181.0, "America/Chicago", "شيكاغو", "Chicago"),
        city(34.0522, -118.2437, 71.0, "America/Los_Angeles", "لوس أنجلوس", "Los Angeles"),
        city(-23.5505, -46.6333, 760.0, "America/Sao_Paulo", "ساو باولو", "Sao Paulo"),
        city(35.6762, 139.6503, 40.0, "Asia/Tokyo", "طوكيو", "Tokyo"),
        city(39.9042, 116.4074, 44.0, "Asia/Shanghai", "بكين", "Beijing"),
        city(1.3521, 103.8198, 15.0, "Asia/Singapore", "سنغافورة", "Singapore"),
        city(-33.8688, 151.2093, 58.0, "Australia/Sydney", "سيدني", "Sydney"),
        city(-1.2921, 36.8219, 1795.0, "Africa/Nairobi", "نيروبي", "Nairobi"),
        city(6.5244, 3.3792, 41.0, "Africa/Lagos", "لاغوس", "Lagos"),
        city(-26.2041, 28.0473, 1753.0, "Africa/Johannesburg", "جوهانسبرغ", "Johannesburg"),
    )

    val default: GeoLocation get() = cities.first()

    /** Case-insensitive search over both Arabic and English names. */
    fun search(query: String): List<GeoLocation> {
        val needle = query.trim()
        if (needle.isEmpty()) return cities
        val folded = needle.lowercase().foldArabic()
        return cities.filter {
            it.nameEn.lowercase().contains(folded) || it.nameAr.foldArabic().contains(folded)
        }
    }

    fun findByName(nameAr: String): GeoLocation? = cities.firstOrNull { it.nameAr == nameAr }

    /** The listed city closest to a set of coordinates, used to label a GPS fix. */
    fun nearest(latitudeDeg: Double, longitudeDeg: Double): GeoLocation =
        cities.minBy { candidate ->
            val dLat = candidate.latitudeDeg - latitudeDeg
            val dLon = (candidate.longitudeDeg - longitudeDeg) *
                Math.cos(Math.toRadians((candidate.latitudeDeg + latitudeDeg) / 2))
            dLat * dLat + dLon * dLon
        }

    private fun city(
        lat: Double,
        lon: Double,
        elevation: Double,
        zone: String,
        nameAr: String,
        nameEn: String,
    ) = GeoLocation(lat, lon, elevation, zone, nameAr, nameEn)

    /**
     * Normalises the Arabic letters that users type inconsistently, so that "الاحساء"
     * finds "الأحساء" and "مكه" finds "مكة".
     */
    private fun String.foldArabic(): String = buildString(length) {
        for (character in this@foldArabic) {
            when (character) {
                'أ', 'إ', 'آ', 'ٱ' -> append('ا')
                'ى' -> append('ي')
                'ة' -> append('ه')
                'ؤ' -> append('و')
                'ئ' -> append('ي')
                // Arabic diacritics and the tatweel carry no search value.
                in 'ً'..'ْ', 'ـ' -> Unit
                else -> append(character)
            }
        }
    }
}
