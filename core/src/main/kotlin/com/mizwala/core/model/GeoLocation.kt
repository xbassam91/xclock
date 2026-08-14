package com.mizwala.core.model

/** A point on Earth plus the time zone used to present its times. */
data class GeoLocation(
    val latitudeDeg: Double,
    val longitudeDeg: Double,
    val elevationMeters: Double = 0.0,
    val timeZoneId: String = "UTC",
    val nameAr: String = "",
    val nameEn: String = "",
) {
    init {
        require(latitudeDeg in -90.0..90.0) { "latitude out of range: $latitudeDeg" }
        require(longitudeDeg in -180.0..180.0) { "longitude out of range: $longitudeDeg" }
    }

    companion object {
        val MAKKAH = GeoLocation(21.4225, 39.8262, 277.0, "Asia/Riyadh", "مكة المكرمة", "Makkah")
        val RIYADH = GeoLocation(24.7136, 46.6753, 612.0, "Asia/Riyadh", "الرياض", "Riyadh")
    }
}
