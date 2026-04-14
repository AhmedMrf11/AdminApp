package com.example.myapplication.data.model

import com.google.firebase.firestore.DocumentId

enum class TournamentFormat {
    LEAGUE, GROUPS_PHASE, SINGLE_ELIMINATION
}

data class Tournament(
    @DocumentId val id: String = "",
    val nom: String = "",
    val description: String = "",
    val logoUrl: String = "",
    val categorie: String = "Football",
    val organisateur_id: String = "",
    val format: TournamentFormat = TournamentFormat.LEAGUE,
    val season: String = "2025",
    val pointsWin: Int = 3,
    val pointsDraw: Int = 1,
    val pointsLoss: Int = 0,
    val maxTeams: Int = 16,
    val groupCount: Int = 4,        // For GROUPS_PHASE
    val homeAndAway: Boolean = true, // For LEAGUE: 2 legs per fixture
    val thirdPlaceMatch: Boolean = true, // For SINGLE_ELIMINATION
    val equipesIds: List<String> = emptyList(),
    val matchesGenerated: Boolean = false
)
