package com.example.myapplication_3.models

import android.os.Parcelable
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.GeoPoint
import kotlinx.parcelize.Parcelize
import kotlinx.parcelize.RawValue


@Parcelize
data class Dog(
    @DocumentId
    var id: String = "",
    val nome: String = "",
    val razza: String = "",
    val dataNascita: Timestamp? = null,
    val descrizione: String = "",
    val urlImmagine: String = "",
    val sesso: String = "",
    val taglia: String = "",
    val dataAggiunta: Timestamp? = null,
    val proprietarioId: String? = null,
    val status: String = "di_proprieta",
    val dataSmarrimento: Timestamp? = null,
    val posizioneSmarrimento: @RawValue GeoPoint? = null,
    var telefonoProprietario: String? = null
) : Parcelable