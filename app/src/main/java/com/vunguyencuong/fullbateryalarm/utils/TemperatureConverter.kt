package com.vunguyencuong.fullbateryalarm.utils

import android.content.Context
import androidx.core.text.util.LocalePreferences
import com.vunguyencuong.fullbateryalarm.utils.Constant.KEY_TEMPERATURE_UNIT

object TemperatureConverter {
    fun celsiusToFahrenheit(celsius: Double): Int {
        return ((celsius * 9 / 5) + 32).toInt()
    }

    fun convertTemperature(value: Double, unit: String): Double {
        return when (unit) {
            LocalePreferences.TemperatureUnit.CELSIUS -> value
            LocalePreferences.TemperatureUnit.FAHRENHEIT -> celsiusToFahrenheit(value).toDouble()
            else -> value // Mặc định trả về Celsius nếu unit không hợp lệ
        }
    }

    fun convertTemperatureToString(value: Double, unit: String): String {
        return when (unit) {
            LocalePreferences.TemperatureUnit.CELSIUS -> "${value.toInt()}°C"
            LocalePreferences.TemperatureUnit.FAHRENHEIT -> "${celsiusToFahrenheit(value)}°F"
            else -> "${value.toInt()}°C" // Mặc định trả về Celsius nếu unit không hợp lệ
        }
    }

    fun formatTemperature(context: Context, spManager: SpManager, temperatureCelsius: Float): String {
        val isCelsius = spManager.getBoolean(KEY_TEMPERATURE_UNIT, true)
        val unit = if (isCelsius) LocalePreferences.TemperatureUnit.CELSIUS else LocalePreferences.TemperatureUnit.FAHRENHEIT
        return when (unit) {
            LocalePreferences.TemperatureUnit.CELSIUS -> "${temperatureCelsius.toInt()}°C"
            LocalePreferences.TemperatureUnit.FAHRENHEIT -> "${celsiusToFahrenheit(temperatureCelsius.toDouble())}°F"
            else -> String.format("%.1f°C", temperatureCelsius) // Default to Celsius
        }
    }

    fun formatTemperatureText( context: Context, spManager: SpManager, batteryTempValue: Int): String {
        val isCelsius = spManager.getBoolean(Constant.KEY_TEMPERATURE_UNIT, true)
        val temperatureText = if (isCelsius) {
            "$batteryTempValue°C"
        } else {
            val fahrenheit = TemperatureConverter.celsiusToFahrenheit(batteryTempValue.toDouble())
            "${fahrenheit.toInt()}°F"
        }
        return when {
            batteryTempValue <= Constant.TEMPERATURE_EXTREME_LOW -> "< $temperatureText"
            batteryTempValue > Constant.TEMPERATURE_EXTREME_LOW && batteryTempValue <= Constant.TEMPERATURE_DEFAULT ->
                temperatureText
            batteryTempValue in Constant.TEMPERATURE_DEFAULT + 1..Constant.TEMPERATURE_HIGH ->
                "> $temperatureText"
            batteryTempValue in Constant.TEMPERATURE_HIGH + 1..Constant.TEMPERATURE_VERY_HIGH ->
                "> $temperatureText"
            batteryTempValue in Constant.TEMPERATURE_VERY_HIGH + 1..Constant.TEMPERATURE_EXTREME_HIGH ->
                "> $temperatureText"
            batteryTempValue > Constant.TEMPERATURE_EXTREME_HIGH ->
                "> $temperatureText"
            else -> temperatureText
        }
    }
}