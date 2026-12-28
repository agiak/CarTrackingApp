package com.agcoding.cartrackingapp.presentation.carform

import com.agcoding.cartrackingapp.domain.model.Car
import com.agcoding.cartrackingapp.util.formatNumber
import com.agcoding.cartrackingapp.util.parseLocalizedDouble
import kotlin.math.roundToLong

private const val MAX_NAME = 50
private const val MAX_PLATE = 20
private const val MAX_ODOMETER = 9_999_999.0

/** A car while it is being typed. */
data class CarDraft(
    val name: String = "",
    val plate: String = "",
    val odometer: String = "",
    val insurance: Long? = null,
    val kteo: Long? = null,
    val emissions: Long? = null,
    val roadTax: String = "",
    val roadTaxUntil: Long? = null,
    val lastService: Long? = null,
    val lastTyreChange: Long? = null,
    val tyreBrand: String = "",
    val tyreSize: String = "",
    val tyresSince: Long? = null,
) {
    val km: Double? get() = odometer.toDoubleOrNull()

    /** The two things a car cannot do without. */
    val missing: Boolean get() = name.isBlank() || km == null

    val tooFar: Boolean get() = (km ?: 0.0) > MAX_ODOMETER

    /** What a keyboard may put in, kept within what the app can store. */
    fun tidy() = copy(
        name = name.take(MAX_NAME),
        plate = plate.uppercase().take(MAX_PLATE),
        odometer = odometer.filter(Char::isDigit).take(8),
        roadTax = roadTax.filter { it.isDigit() || it == ',' || it == '.' }.take(9),
    )

    fun into(car: Car): Car = car.copy(
        name = name.trim(),
        licensePlate = plate.trim(),
        // Untouched, it keeps the metres that the field does not show.
        currentOdometer = if (odometer == car.odometerText()) car.currentOdometer else km ?: 0.0,
        insuranceExpirationDate = insurance,
        kteoExpirationDate = kteo,
        emissionsCardExpirationDate = emissions,
        roadTaxAmount = roadTax.parseLocalizedDouble(),
        roadTaxDueDate = roadTaxUntil,
        lastServiceDate = lastService,
        lastTireChangeDate = lastTyreChange,
        tireBrand = tyreBrand.trim().ifEmpty { null },
        tireDimensions = tyreSize.trim().ifEmpty { null },
        tireInstallationDate = tyresSince,
    )
}

private fun Car.odometerText() = currentOdometer.roundToLong().toString()

fun Car.asDraft() = CarDraft(
    name = name,
    plate = licensePlate,
    odometer = odometerText(),
    insurance = insuranceExpirationDate,
    kteo = kteoExpirationDate,
    emissions = emissionsCardExpirationDate,
    roadTax = roadTaxAmount?.formatNumber(2)?.replace(".", "").orEmpty(),
    roadTaxUntil = roadTaxDueDate,
    lastService = lastServiceDate,
    lastTyreChange = lastTireChangeDate,
    tyreBrand = tireBrand.orEmpty(),
    tyreSize = tireDimensions.orEmpty(),
    tyresSince = tireInstallationDate,
)

/** "ΙΖΧ-4821", "ιζχ 4821" and "IZX4821" are the same plate on the same car. */
fun samePlate(a: String, b: String): Boolean {
    val plain = a.plainPlate()
    return plain.isNotEmpty() && plain == b.plainPlate()
}

/** Greek plates only use letters that look the same in both alphabets. */
private fun String.plainPlate(): String = uppercase().filter(Char::isLetterOrDigit).map { letter ->
    val index = "ΑΒΕΖΗΙΚΜΝΟΡΤΥΧ".indexOf(letter)
    if (index < 0) letter else "ABEZHIKMNOPTYX"[index]
}.joinToString("")
