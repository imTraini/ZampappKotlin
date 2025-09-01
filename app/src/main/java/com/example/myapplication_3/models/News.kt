package com.example.myapplication_3.models

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.ServerTimestamp

data class News(
    @DocumentId
    val id: String = "",
    val titolo: String = "",
    val descrizione: String = "",
    val urlImmagine: String = "",
    val autoreId: String = "",

    @ServerTimestamp
    val dataCreazione: Timestamp? = null
)