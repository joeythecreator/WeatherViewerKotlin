package com.example.weatherviewerkotlin

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.*

data class Weather(
    val dayOfWeek: String,
    val minTemp: String,
    val maxTemp: String,
    val humidity: String,
    val description: String,
    val iconURL: String
) {
    constructor(timeStamp: Long, minTemp: Double, maxTemp: Double,
                humidityPercent: Double, description: String, iconName: String)
            : this(
        dayOfWeek = convertTimeStampToDay(timeStamp),
        minTemp = "${NumberFormat.getInstance().apply { maximumFractionDigits = 0 }.format(minTemp)}°F",
        maxTemp = "${NumberFormat.getInstance().apply { maximumFractionDigits = 0 }.format(maxTemp)}°F",
        humidity = NumberFormat.getPercentInstance().format(humidityPercent / 100.0),
        description = description,
        iconURL = "https://openweathermap.org/img/w/$iconName.png"
    )

    companion object {
        private fun convertTimeStampToDay(timeStamp: Long): String {
            val calendar = Calendar.getInstance()
            calendar.timeInMillis = timeStamp * 1000
            val tz = TimeZone.getDefault()
            calendar.add(Calendar.MILLISECOND, tz.getOffset(calendar.timeInMillis))
            val formatter = SimpleDateFormat("EEEE", Locale.getDefault())
            return formatter.format(calendar.time)
        }
    }
}