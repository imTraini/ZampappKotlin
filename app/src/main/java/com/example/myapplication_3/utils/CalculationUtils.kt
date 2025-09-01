package com.example.myapplication_3.utils

import java.util.Calendar
import java.util.Date

class CalculationUtils {
    fun getAge(birthDate: Date?): String {
        if (birthDate == null) return "Età non disponibile"
        val birthCal = Calendar.getInstance().apply { time = birthDate }
        val todayCal = Calendar.getInstance()

        var age = todayCal.get(Calendar.YEAR) - birthCal.get(Calendar.YEAR)
        if (todayCal.get(Calendar.DAY_OF_YEAR) < birthCal.get(Calendar.DAY_OF_YEAR)) {
            age--
        }
        return "$age anni"
    }
}