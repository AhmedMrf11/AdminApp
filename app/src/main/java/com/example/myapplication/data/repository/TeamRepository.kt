package com.example.myapplication.data.repository

import com.example.myapplication.data.model.Team
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class TeamRepository(private val firestore: FirebaseFirestore) {
    fun getTeams(): Flow<List<Team>> = callbackFlow {
        val listener = firestore.collection("teams")
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val teams = snapshot.documents.mapNotNull { 
                        it.toObject(Team::class.java)?.copy(id = it.id) 
                    }
                    trySend(teams)
                }
            }
        awaitClose { listener.remove() }
    }

    fun addTeam(team: Team, onSuccess: () -> Unit) {
        firestore.collection("teams")
            .add(team)
            .addOnSuccessListener { onSuccess() }
    }

    fun updateTeam(teamId: String, updates: Map<String, Any>, onSuccess: () -> Unit) {
        firestore.collection("teams").document(teamId)
            .update(updates)
            .addOnSuccessListener { onSuccess() }
    }

    fun deleteTeam(teamId: String, onSuccess: () -> Unit) {
        firestore.collection("teams").document(teamId)
            .delete()
            .addOnSuccessListener { onSuccess() }
    }
}
