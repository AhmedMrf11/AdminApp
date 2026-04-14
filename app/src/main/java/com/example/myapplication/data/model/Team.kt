package com.example.myapplication.data.model

import com.google.firebase.firestore.DocumentId

data class Team(
    @DocumentId val id: String = "",
    val nomEquipe: String = "",
    val acronyme: String = "",
    val logoURL: String = "",
    val couleurPrincipale: String = "#E91E63",
    val couleurSecondaire: String = "#1E1E1E",
    val ville: String = "",
    val joueurs: List<Player> = emptyList()
)
