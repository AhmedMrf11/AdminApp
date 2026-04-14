package com.example.myapplication.data.repository

import com.example.myapplication.data.model.*
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.map

class TournamentStatsRepository(
    private val matchRepository: MatchRepository,
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {

    fun getTournamentStandings(tournament: Tournament): Flow<List<TeamStats>> {
        return matchRepository.getMatches().map { matches ->
            val filteredMatches = matches.filter { it.tournament_id == tournament.id }
            calculateStandings(filteredMatches, tournament)
        }
    }

    fun getTopScorers(tournamentId: String): Flow<List<TopScorer>> = callbackFlow {
        val matchListener = firestore.collection("matches")
            .whereEqualTo("tournament_id", tournamentId)
            .addSnapshotListener { matchSnapshot, matchError ->
                if (matchError != null) { close(matchError); return@addSnapshotListener }
                val matchIds = matchSnapshot?.documents?.map { it.id } ?: emptyList()
                if (matchIds.isEmpty()) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }

                // Query match_events directly for each match to avoid collectionGroup index requirements
                val allScorers = mutableMapOf<String, TopScorer>()
                var pending = matchIds.size

                if (pending == 0) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }

                matchIds.forEach { matchId ->
                    firestore.collection("matches").document(matchId)
                        .collection("match_events")
                        .whereIn("typeEvenement", listOf(TypeEvenement.BUT.name, TypeEvenement.PENALTY_GOAL.name))
                        .get()
                        .addOnSuccessListener { snapshot ->
                            snapshot.documents.forEach { doc ->
                                val teamId = doc.getString("team_id") ?: ""
                                val playerDescRaw = doc.getString("description") ?: ""
                                
                                // Clean up the prefix so it displays nicely
                                var playerDesc = playerDescRaw
                                    .replace("⚽ BUT! ", "", ignoreCase = true)
                                    .replace("BUT! ", "", ignoreCase = true)
                                    .replace("PENALTY! ", "", ignoreCase = true)
                                    .trim()
                                    
                                if (playerDesc.isBlank()) {
                                    playerDesc = doc.getString("player_id") ?: "Inconnu"
                                }
                                    
                                val key = "$teamId::$playerDesc"
                                val existing = allScorers[key]
                                allScorers[key] = (existing ?: TopScorer(
                                    teamId = teamId,
                                    teamName = teamId, // Will be resolved by ViewModel
                                    playerDescription = playerDesc
                                )).copy(goals = (existing?.goals ?: 0) + 1)
                            }
                            pending--
                            if (pending == 0) {
                                trySend(allScorers.values.sortedByDescending { it.goals })
                            }
                        }
                        .addOnFailureListener {
                            pending--
                            if (pending == 0) {
                                trySend(allScorers.values.sortedByDescending { it.goals })
                            }
                        }
                }
            }
        awaitClose { matchListener.remove() }
    }

    private fun calculateStandings(matches: List<Match>, tournament: Tournament): List<TeamStats> {
        val statsMap = mutableMapOf<String, TeamStats>()
        val pWin = tournament.pointsWin
        val pDraw = tournament.pointsDraw
        val pLoss = tournament.pointsLoss

        matches.forEach { match ->
            if (match.equipeDomicile_id.isNotEmpty())
                statsMap.putIfAbsent(match.equipeDomicile_id, TeamStats(match.equipeDomicile_id, match.equipeDomicile_id))
            if (match.equipeExterieur_id.isNotEmpty())
                statsMap.putIfAbsent(match.equipeExterieur_id, TeamStats(match.equipeExterieur_id, match.equipeExterieur_id))
        }

        matches.filter {
            it.statut == StatutMatch.TERMINE || it.statut == StatutMatch.EN_COURS || it.statut == StatutMatch.MI_TEMPS
        }.forEach { match ->
            val a = statsMap[match.equipeDomicile_id]
            val b = statsMap[match.equipeExterieur_id]
            if (a != null && b != null) {
                a.played++; b.played++
                a.goalsFor += match.scoreEquipeA; a.goalsAgainst += match.scoreEquipeB
                b.goalsFor += match.scoreEquipeB; b.goalsAgainst += match.scoreEquipeA
                when {
                    match.scoreEquipeA > match.scoreEquipeB -> { a.won++; a.points += pWin; b.lost++; b.points += pLoss }
                    match.scoreEquipeB > match.scoreEquipeA -> { b.won++; b.points += pWin; a.lost++; a.points += pLoss }
                    else -> { a.drawn++; a.points += pDraw; b.drawn++; b.points += pDraw }
                }
            }
        }
        return statsMap.values.sortedWith(
            compareByDescending<TeamStats> { it.points }
                .thenByDescending { it.goalDifference }
                .thenByDescending { it.goalsFor }
        )
    }
}
