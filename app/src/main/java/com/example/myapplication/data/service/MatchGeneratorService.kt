package com.example.myapplication.data.service

import com.example.myapplication.data.model.*

/**
 * Pure logic service — no dependencies on Android or Firebase.
 * Generates Match objects based on tournament format.
 */
object MatchGeneratorService {

    /**
     * Entry point: generates all matches for a tournament based on its format.
     * @param tournament The tournament with format and config.
     * @param teamIds Ordered list of participating team IDs.
     * @param teamNames Map of teamId to teamName for display.
     * @return List of Match objects ready to save to Firestore.
     */
    fun generateMatches(
        tournament: Tournament,
        teamIds: List<String>,
        teamNames: Map<String, String> = emptyMap()
    ): List<Match> {
        if (teamIds.size < 2) return emptyList()
        return when (tournament.format) {
            TournamentFormat.LEAGUE -> generateLeagueMatches(tournament, teamIds)
            TournamentFormat.GROUPS_PHASE -> generateGroupsPhaseMatches(tournament, teamIds)
            TournamentFormat.SINGLE_ELIMINATION -> generateKnockoutMatches(tournament, teamIds)
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // LEAGUE: every team plays every other team (home + away if homeAndAway)
    // ─────────────────────────────────────────────────────────────────────────
    private fun generateLeagueMatches(tournament: Tournament, teamIds: List<String>): List<Match> {
        val matches = mutableListOf<Match>()
        val n = teamIds.size

        for (i in 0 until n) {
            for (j in i + 1 until n) {
                // First leg: i (home) vs j (away)
                matches.add(createMatch(tournament.id, teamIds[i], teamIds[j], MatchStage.GROUP, matchday = computeMatchday(i, j, n)))
                // Second leg: j (home) vs i (away) — only if homeAndAway
                if (tournament.homeAndAway) {
                    matches.add(createMatch(tournament.id, teamIds[j], teamIds[i], MatchStage.GROUP, matchday = computeMatchday(j, i, n) + n - 1))
                }
            }
        }
        return matches
    }

    private fun computeMatchday(i: Int, j: Int, n: Int): Int {
        // round-robin algorithm: matchday approximation
        return (i + j) % (n - 1) + 1
    }

    // ─────────────────────────────────────────────────────────────────────────
    // GROUPS PHASE: split teams into groups → round-robin → knockout
    // ─────────────────────────────────────────────────────────────────────────
    private fun generateGroupsPhaseMatches(tournament: Tournament, teamIds: List<String>): List<Match> {
        val matches = mutableListOf<Match>()
        val shuffled = teamIds.shuffled()
        val groups = splitIntoGroups(shuffled, tournament.groupCount)

        // Group stage — round robin within each group
        groups.forEachIndexed { groupIndex, groupTeams ->
            val groupId = "group_${('A' + groupIndex)}"
            for (i in groupTeams.indices) {
                for (j in i + 1 until groupTeams.size) {
                    matches.add(createMatch(tournament.id, groupTeams[i], groupTeams[j], MatchStage.GROUP, groupId = groupId))
                }
            }
        }

        // Knockout placeholders (teams TBD after groups finish)
        val numGroupWinners = groups.size // 1 winner per group to QF/SF/Final
        val knockoutTeams = List(numGroupWinners) { "TBD" }
        matches.addAll(generateKnockoutMatches(tournament, knockoutTeams, groupPhase = true))

        return matches
    }

    private fun splitIntoGroups(teams: List<String>, groupCount: Int): List<List<String>> {
        val actual = minOf(groupCount, teams.size / 2).coerceAtLeast(1)
        val chunkSize = teams.size / actual
        return (0 until actual).map { i ->
            teams.subList(i * chunkSize, minOf((i + 1) * chunkSize, teams.size))
        }
    }

    // ─────────────────────────────────────────────────────────────────────────
    // SINGLE ELIMINATION / KNOCKOUT BRACKET
    // ─────────────────────────────────────────────────────────────────────────
    fun generateKnockoutMatches(
        tournament: Tournament,
        teamIds: List<String>,
        groupPhase: Boolean = false
    ): List<Match> {
        val matches = mutableListOf<Match>()
        val shuffled = if (groupPhase) teamIds else teamIds.shuffled()
        val n = nextPowerOf2(shuffled.size)
        val padded = shuffled + List(n - shuffled.size) { "BYE" }

        // Determine stage names in order
        val stageOrder = listOf(
            MatchStage.ROUND_OF_16,
            MatchStage.QUARTER_FINAL,
            MatchStage.SEMI_FINAL,
            MatchStage.FINAL
        )
        // Find starting stage
        val rounds = Integer.numberOfTrailingZeros(n)
        val startStageIndex = stageOrder.size - rounds

        var currentRoundTeams = padded
        var stageIndex = maxOf(0, startStageIndex)

        while (currentRoundTeams.size > 1 && stageIndex < stageOrder.size) {
            val stage = stageOrder[stageIndex]
            val nextRound = mutableListOf<String>()
            for (k in 0 until currentRoundTeams.size step 2) {
                val teamA = currentRoundTeams[k]
                val teamB = currentRoundTeams[k + 1]
                if (teamA != "BYE" && teamB != "BYE") {
                    matches.add(createMatch(tournament.id, teamA, teamB, stage))
                }
                nextRound.add("TBD")  // winner advances
            }
            // 3rd place match at semi-final stage
            if (stage == MatchStage.SEMI_FINAL && tournament.thirdPlaceMatch && !groupPhase) {
                matches.add(createMatch(tournament.id, "TBD", "TBD", MatchStage.SEMI_FINAL, note = "3ème Place"))
            }
            currentRoundTeams = nextRound
            stageIndex++
        }
        return matches
    }

    // ─────────────────────────────────────────────────────────────────────────
    // Helpers
    // ─────────────────────────────────────────────────────────────────────────
    private fun createMatch(
        tournamentId: String,
        homeId: String,
        awayId: String,
        stage: MatchStage,
        groupId: String = "",
        matchday: Int = 0,
        note: String = ""
    ) = Match(
        tournament_id = tournamentId,
        group_id = groupId,
        stage = stage,
        equipeDomicile_id = homeId,
        equipeExterieur_id = awayId,
        statut = StatutMatch.PLANIFIE,
        phase_id = if (matchday > 0) "J$matchday" else note
    )

    private fun nextPowerOf2(n: Int): Int {
        var p = 1
        while (p < n) p *= 2
        return p
    }
}
