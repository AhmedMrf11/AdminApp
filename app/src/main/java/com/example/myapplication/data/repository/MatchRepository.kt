package com.example.myapplication.data.repository

import com.example.myapplication.data.model.Match
import com.example.myapplication.data.model.MatchEvent
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class MatchRepository(private val firestore: FirebaseFirestore) {

    suspend fun getMatchesByTournamentSync(tournamentId: String): List<Match> {
        return try {
            val snapshot = firestore.collection("matches")
                .whereEqualTo("tournament_id", tournamentId)
                .get()
                .await()
            snapshot.documents.mapNotNull { it.toObject(Match::class.java)?.copy(id = it.id) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    suspend fun getMatchSync(matchId: String): Match? {
        return try {
            val snapshot = firestore.collection("matches").document(matchId).get().await()
            snapshot.toObject(Match::class.java)?.copy(id = snapshot.id)
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Fixed: uses two listeners (like Admin) to capture both dated and undated matches.
     */
    fun getMatches(): Flow<List<Match>> = callbackFlow {
        val allMatches = mutableMapOf<String, Match>()

        // Query 1: matches WITH a scheduled date (ordered by date desc)
        val datedListener = firestore.collection("matches")
            .orderBy("dateHeurePrevue", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                snapshot?.documents?.forEach { doc ->
                    try {
                        doc.toObject(Match::class.java)?.copy(id = doc.id)?.let {
                            allMatches[doc.id] = it
                        }
                    } catch (_: Exception) {}
                }
                trySend(allMatches.values.toList())
            }

        // Query 2: matches WITHOUT dateHeurePrevue (EN_COURS with no date)
        val undatedListener = firestore.collection("matches")
            .whereEqualTo("dateHeurePrevue", null)
            .addSnapshotListener { snapshot, error ->
                if (error != null) return@addSnapshotListener
                snapshot?.documents?.forEach { doc ->
                    try {
                        doc.toObject(Match::class.java)?.copy(id = doc.id)?.let {
                            allMatches[doc.id] = it
                        }
                    } catch (_: Exception) {}
                }
                trySend(allMatches.values.toList())
            }

        awaitClose {
            datedListener.remove()
            undatedListener.remove()
        }
    }

    fun getLiveMatchDetails(matchId: String): Flow<Match?> = callbackFlow {
        val listener = firestore.collection("matches").document(matchId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(null)
                    return@addSnapshotListener
                }
                if (snapshot != null && snapshot.exists()) {
                    val match = snapshot.toObject(Match::class.java)
                    trySend(match)
                } else {
                    trySend(null)
                }
            }
        awaitClose { listener.remove() }
    }

    fun getMatchEvents(matchId: String): Flow<List<MatchEvent>> = callbackFlow {
        val listener = firestore.collection("matches")
            .document(matchId)
            .collection("match_events")
            .orderBy("minuteHeureJeux", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                if (snapshot != null) {
                    val events = snapshot.documents.mapNotNull {
                        it.toObject(MatchEvent::class.java)
                    }
                    trySend(events)
                }
            }
        awaitClose { listener.remove() }
    }

    fun getMatchesByTournament(tournamentId: String): Flow<List<Match>> = callbackFlow {
        val listener = firestore.collection("matches")
            .whereEqualTo("tournament_id", tournamentId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) { trySend(emptyList()); return@addSnapshotListener }
                val matches = snapshot?.documents?.mapNotNull {
                    try { it.toObject(Match::class.java)?.copy(id = it.id) } catch (e: Exception) { null }
                } ?: emptyList()
                trySend(matches)
            }
        awaitClose { listener.remove() }
    }
}
