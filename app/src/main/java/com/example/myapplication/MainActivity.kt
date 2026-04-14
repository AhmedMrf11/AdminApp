package com.example.myapplication

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.myapplication.data.repository.MatchRepository
import com.example.myapplication.data.repository.TeamRepository
import com.example.myapplication.data.repository.TournamentRepository
import com.example.myapplication.data.repository.TournamentStatsRepository
import com.example.myapplication.ui.match.TournamentStatsScreen
import com.example.myapplication.ui.match.TournamentStatsViewModel
import com.example.myapplication.ui.match.LiveMatchViewModel
import com.example.myapplication.ui.match.LiveMatchScreen
import com.example.myapplication.ui.match.MatchListViewModel
import com.example.myapplication.ui.match.MatchListScreen
import com.example.myapplication.ui.theme.MyApplicationTheme
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val firestore = FirebaseFirestore.getInstance()
        val auth = FirebaseAuth.getInstance()

        setContent {
            MyApplicationTheme {
                // Anonymous auth (same as admin) – required for Firestore security rules
                var isReady by remember { mutableStateOf(auth.currentUser != null) }

                androidx.compose.runtime.LaunchedEffect(Unit) {
                    if (auth.currentUser == null) {
                        auth.signInAnonymously().addOnCompleteListener {
                            isReady = true
                        }
                    } else {
                        isReady = true
                    }
                }

                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                    val permissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
                        contract = androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
                        onResult = { /* Permission handled */ }
                    )
                    androidx.compose.runtime.LaunchedEffect(Unit) {
                        permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    }
                }

                if (!isReady) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                    return@MyApplicationTheme
                }

                val navController = rememberNavController()

                val matchRepository = MatchRepository(firestore)
                val teamRepository = TeamRepository(firestore)
                val tournamentRepository = TournamentRepository(firestore)
                val statsRepository = TournamentStatsRepository(matchRepository, firestore)
                val favoriteTeamRepository = com.example.myapplication.data.repository.FavoriteTeamRepository(applicationContext)

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    NavHost(
                        navController = navController,
                        startDestination = "match_list",
                        modifier = Modifier.padding(innerPadding)
                    ) {
                        // 1. Home: matches by sport
                        composable("match_list") {
                            val factory = object : ViewModelProvider.Factory {
                                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                                    MatchListViewModel(applicationContext, matchRepository, tournamentRepository, teamRepository, favoriteTeamRepository) as T
                            }
                            MatchListScreen(
                                viewModel = viewModel(factory = factory),
                                onMatchClick = { matchId ->
                                    when {
                                        matchId.startsWith("SHOW_STATS:") -> {
                                            val parts = matchId.split(":")
                                            val tid = parts.getOrNull(1) ?: "default"
                                            val tname = parts.getOrNull(2) ?: "Tournoi"
                                            navController.navigate("tournament_stats/$tid/$tname")
                                        }
                                        matchId == "SHOW_STATS" -> navController.navigate("tournament_stats/default")
                                        else -> navController.navigate("live_match/$matchId")
                                    }
                                }
                            )
                        }

                        // 2. Tournament Stats
                        composable("tournament_stats/{tournamentId}/{tournamentName}") { back ->
                            val id = back.arguments?.getString("tournamentId") ?: ""
                            val name = back.arguments?.getString("tournamentName") ?: "Compétition"
                            val factory = object : ViewModelProvider.Factory {
                                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                                    val t = com.example.myapplication.data.model.Tournament(id = id, nom = name)
                                    return TournamentStatsViewModel(statsRepository, t, teamRepository) as T
                                }
                            }
                            TournamentStatsScreen(
                                viewModel = viewModel(factory = factory, key = id),
                                tournamentName = name,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable("tournament_stats/{tournamentId}") { back ->
                            val id = back.arguments?.getString("tournamentId") ?: ""
                            val factory = object : ViewModelProvider.Factory {
                                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                                    val t = com.example.myapplication.data.model.Tournament(id = id)
                                    return TournamentStatsViewModel(statsRepository, t, teamRepository) as T
                                }
                            }
                            TournamentStatsScreen(
                                viewModel = viewModel(factory = factory, key = id),
                                onBack = { navController.popBackStack() }
                            )
                        }

                        // 3. Live Match Screen
                        composable("live_match/{matchId}") { back ->
                            val matchId = back.arguments?.getString("matchId") ?: return@composable
                            val factory = object : ViewModelProvider.Factory {
                                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                                    LiveMatchViewModel(matchRepository, matchId, teamRepository, tournamentRepository) as T
                            }
                            LiveMatchScreen(viewModel = viewModel(factory = factory))
                        }
                    }
                }
            }
        }
    }
}
