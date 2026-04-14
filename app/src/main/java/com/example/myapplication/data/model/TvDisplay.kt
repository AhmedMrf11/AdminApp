package com.example.myapplication.data.model

import com.google.firebase.firestore.DocumentId

data class TvDisplay(
    @DocumentId val id: String = "",
    val nomEmplacement: String = "",
    val codeAppairage: String = "",
    val modeAffichage: String = "LIVE_MATCH", // LIVE_MATCH, STANDINGS, SPONSORS
    val adresseIP: String = "",
    val current_match_id: String? = null
)
