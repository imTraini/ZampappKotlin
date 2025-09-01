package com.example.myapplication_3.models

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId

data class AdoptionRequest(
    @DocumentId
    var id: String = "",
    val richiedenteId: String? = null,
    val canileId: String? = null,
    val caneId: String? = null,
    val dataRichiesta: Timestamp = Timestamp.now(),
    var status: String = "In elaborazione",
    val dataAggiornamentoStato: Timestamp? = null
)