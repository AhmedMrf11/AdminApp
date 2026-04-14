package com.example.myapplication.data.model

data class TeamStats(
    val teamId: String,
    val teamName: String, // Resolving ID to Name for display
    var played: Int = 0,
    var won: Int = 0,
    var drawn: Int = 0,
    var lost: Int = 0,
    var goalsFor: Int = 0,
    var goalsAgainst: Int = 0,
    var points: Int = 0
) {
    val goalDifference: Int get() = goalsFor - goalsAgainst
}
