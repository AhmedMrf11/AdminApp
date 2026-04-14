package com.example.myapplication.data.model

import com.google.firebase.firestore.DocumentId
import java.util.Date

data class LiveStream(
    val plateforme: String = "Custom",
    val url_StreamDirect: String = "",
    val resolution: String = "1080p",
    val estEnDirect: Boolean = false
)

data class Match(
    @DocumentId val id: String = "",
    val tournament_id: String = "",
    val group_id: String = "", // For group stage
    val stage: MatchStage = MatchStage.GROUP,
    val phase_id: String = "",
    val equipeDomicile_id: String = "",
    val equipeExterieur_id: String = "",
    val dateHeurePrevue: Date? = null,
    val lieuTerrain: String = "",
    val statut: StatutMatch = StatutMatch.PLANIFIE,
    val scoreEquipeA: Int = 0,
    val scoreEquipeB: Int = 0,
    val extraTimeScoreA: Int = 0,
    val extraTimeScoreB: Int = 0,
    val penaltiesScoreA: Int = 0,
    val penaltiesScoreB: Int = 0,
    val chronoActuel: String = "00:00",
    val tempsAdditionnel: Int = 0,
    val possessionA_Pourcent: Int = 50,
    val possessionB_Pourcent: Int = 50,
    val liveStream: LiveStream? = null,
    val timerStartTimeMs: Long? = null,
    val elapsedPausedTimeMs: Long = 0L,
    val minScoreA: Int = 0,
    val minScoreB: Int = 0,
    val miTempsStartTimeMs: Long? = null
)

enum class MatchStage {
    GROUP, ROUND_OF_16, QUARTER_FINAL, SEMI_FINAL, FINAL
}

enum class StatutMatch {
    PLANIFIE, EN_COURS, MI_TEMPS, TERMINE, ANNULE
}
