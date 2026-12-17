package com.vutaride.app

/** Vehicle-specific routing metadata. Provider capabilities are deliberately explicit:
 * the current public OSRM endpoint is a generic driving graph and does not accept
 * per-request motorcycle or heavy-vehicle dimensions. */
enum class RideVehicle(val label: String, val fallbackSpeedKmh: Double, val routingProvider: String) {
    BICYCLE("Xe đạp", 15.0, "BRouter"),
    MOTORCYCLE("Xe máy", 25.0, "OSRM · motor-vehicle baseline"),
    PASSENGER_CAR("Ô tô con", 35.0, "OSRM · car baseline"),
    LARGE_VEHICLE("Xe lớn", 25.0, "OSRM · generic fallback only");

    val isMotorized: Boolean get() = this != BICYCLE
    val requiresDimensionValidation: Boolean get() = this == LARGE_VEHICLE

    companion object {
        fun fromLabel(value: String?): RideVehicle = when (value?.trim()) {
            "Xe máy" -> MOTORCYCLE
            "Ô tô", "Ô tô con", "Car" -> PASSENGER_CAR
            "Xe lớn", "Xe tải", "Large vehicle" -> LARGE_VEHICLE
            else -> BICYCLE
        }
    }
}

data class LargeVehicleDimensions(
    val heightCm: Int,
    val widthCm: Int,
    val weightKg: Int
) {
    fun isValid(): Boolean = heightCm in 100..600 && widthCm in 100..300 && weightKg in 500..60000
}

data class CalculatedRoute(
    val points: List<org.osmdroid.util.GeoPoint>,
    val providerDurationMinutes: Int? = null,
    val providerProfile: String? = null,
    val restrictionsVerified: Boolean = false
)

fun estimateRouteMinutes(distanceKm: Double, vehicle: RideVehicle): Int =
    (distanceKm / vehicle.fallbackSpeedKmh * 60.0).toInt().coerceAtLeast(1)
