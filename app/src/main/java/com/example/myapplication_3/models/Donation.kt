// models/Donation.kt
package com.example.myapplication_3.models

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId

data class Donation(
    @DocumentId
    val id: String = "",
    val donatoreId: String = "",
    val donatoreNome: String = "",
    val riceventeId: String = "",
    val riceventeNome: String = "",
    val importo: Long = 0,
    val dataDonazione: Timestamp? = null
)