package com.example.myapplication.data.model

data class Player(
    val id: String = "",
    val nom: String = "",
    val prenom: String = "",
    val numero: Int = 0,
    val poste: String = "Milieu", // Gardien, Défenseur, Milieu, Attaquant
    val nationalite: String = ""
)
