package com.example.myapplication.data.repository

import com.example.myapplication.data.model.Tournament
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class TournamentRepository(private val firestore: FirebaseFirestore) {

    fun getTournaments(): Flow<List<Tournament>> = callbackFlow {
        val listener = firestore.collection("tournaments")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val tournaments = snapshot.documents.mapNotNull { it.toObject(Tournament::class.java)?.copy(id = it.id) }
                    trySend(tournaments)
                }
            }
        awaitClose { listener.remove() }
    }

    fun addTournament(tournament: Tournament, onSuccess: (String) -> Unit, onFailure: (Exception) -> Unit) {
        firestore.collection("tournaments")
            .add(tournament)
            .addOnSuccessListener { onSuccess(it.id) }
            .addOnFailureListener { onFailure(it) }
    }

    fun updateTournamentTeams(tournamentId: String, teamIds: List<String>, onSuccess: () -> Unit) {
        firestore.collection("tournaments").document(tournamentId)
            .update("equipesIds", teamIds)
            .addOnSuccessListener { onSuccess() }
    }

    fun deleteTournament(tournamentId: String, onSuccess: () -> Unit) {
        firestore.collection("tournaments").document(tournamentId)
            .delete()
            .addOnSuccessListener { onSuccess() }
    }

    fun markMatchesGenerated(tournamentId: String, generated: Boolean = true, onSuccess: () -> Unit) {
        firestore.collection("tournaments").document(tournamentId)
            .update("matchesGenerated", generated)
            .addOnSuccessListener { onSuccess() }
    }
}
