package com.example.myapplication.data.model

import com.google.firebase.firestore.DocumentId

data class User(
    @DocumentId val id: String = "",
    val nom: String = "",
    val prenom: String = "",
    val email: String = "",
    val role: RoleUtilisateur = RoleUtilisateur.SPECTATEUR,
    val avatarURL: String = "",
    val deviceToken: String = ""
)

enum class RoleUtilisateur {
    ADMIN, ARBITRE, RESPONSABLE_TV, SPECTATEUR
}
