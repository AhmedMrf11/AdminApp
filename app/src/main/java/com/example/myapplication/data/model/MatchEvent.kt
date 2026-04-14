package com.example.myapplication.data.model

import com.google.firebase.firestore.DocumentId
import java.util.Date

data class MatchEvent(
    @DocumentId val id: String = "",
    val match_id: String = "",
    val typeEvenement: TypeEvenement = TypeEvenement.BUT,
    val minuteHeureJeux: String = "0",
    val extraTimeMinute: String = "", // e.g., "90+3"
    val description: String = "",
    val clipVideoURL: String = "",
    val player_id: String = "", // Replaces acteurPrincipal_id
    val player_out_id: String = "", // For substitutions
    val assist_id: String? = null,
    val team_id: String = "", // Useful to quickly know which team got the card/goal
    val timestamp: Date = Date()
)

enum class TypeEvenement {
    BUT, OWN_GOAL, CARTON_JAUNE, CARTON_ROUGE, SUBSTITUTION, PENALTY_GOAL, MISSED_PENALTY, MATCH_START, MI_TEMPS, MATCH_END
}
