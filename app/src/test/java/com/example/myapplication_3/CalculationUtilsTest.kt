package com.example.myapplication_3.utils
import org.junit.Test
import org.junit.Assert.*
import java.util.Calendar

class CalculationUtilsTest {

    private val utils = CalculationUtils()

    @Test
    fun getAge_calculatesCorrectAge_returnsCorrectString() {
        val calendar = Calendar.getInstance()
        calendar.add(Calendar.YEAR, -2)
        val birthDate = calendar.time

        val result = utils.getAge(birthDate)

        assertEquals("2 anni", result)
    }

    @Test
    fun getAge_withNullDate_returnsDefaultString() {
        val result = utils.getAge(null)

        assertEquals("Età non disponibile", result)
    }
}