package com.example.myapplication.ui.match

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.ui.theme.AppColors.AccentPink
import com.example.myapplication.ui.theme.AppColors.BgCard
import com.example.myapplication.ui.theme.AppColors.BgCardLight
import com.example.myapplication.ui.theme.AppColors.BgDark
import com.example.myapplication.ui.theme.AppColors.Divider
import com.example.myapplication.ui.theme.AppColors.Teal
import com.example.myapplication.ui.theme.AppColors.TextPrimary
import com.example.myapplication.ui.theme.AppColors.TextSecond

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TournamentStatsScreen(
    viewModel: TournamentStatsViewModel,
    tournamentName: String = "Classement & Stats",
    onBack: () -> Unit
) {
    val standings by viewModel.standings.collectAsState()
    val topScorers by viewModel.topScorers.collectAsState()
    var selectedTab by remember { mutableStateOf(0) }
    val tabs = listOf("CLASSEMENT", "BUTEURS")

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tournamentName, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text("< Retour", color = AccentPink, fontWeight = FontWeight.Bold)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = TextPrimary
                )
            )
        },
        containerColor = Color.Transparent
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF0A0D18), BgDark)))
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(modifier = Modifier
                .fillMaxHeight()
                .widthIn(max = 840.dp)
            ) {
                // Modern Tab Row
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(BgCardLight)
                ) {
                    Row(modifier = Modifier.fillMaxWidth().padding(4.dp)) {
                        tabs.forEachIndexed { index, title ->
                            val isSelected = selectedTab == index
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) Teal.copy(alpha=0.15f) else Color.Transparent)
                                    .padding(vertical = 10.dp)
                                    .clickable(
                                        interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                                        indication = null,
                                        onClick = { selectedTab = index }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    title,
                                    color = if (isSelected) Teal else TextSecond,
                                    fontWeight = if (isSelected) FontWeight.Black else FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    letterSpacing = 1.sp
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp)
                        .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                        .background(BgCard)
                ) {
                    when (selectedTab) {
                        0 -> StandingsTab(standings)
                        1 -> TopScorersTab(topScorers)
                    }
                }
            }
        }
    }
}

@Composable
private fun StandingsTab(standings: List<com.example.myapplication.data.model.TeamStats>) {
    if (standings.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("📊", fontSize = 48.sp, modifier = Modifier.padding(bottom = 16.dp))
                Text("Aucun match joué", color = TextPrimary, fontWeight = FontWeight.Bold)
                Text("Le classement sera mis à jour après le 1er match", color = TextSecond, fontSize = 13.sp)
            }
        }
    } else {
        Column(modifier = Modifier.fillMaxSize()) {
            // Table Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BgCardLight)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("#", color = TextSecond, fontWeight = FontWeight.Black, modifier = Modifier.weight(0.5f), fontSize = 11.sp, textAlign = TextAlign.Center)
                Spacer(Modifier.width(8.dp))
                Text("ÉQUIPE", color = TextSecond, fontWeight = FontWeight.Black, modifier = Modifier.weight(3f), fontSize = 11.sp)
                Text("J", color = TextSecond, fontWeight = FontWeight.Black, modifier = Modifier.weight(0.5f), textAlign = TextAlign.Center, fontSize = 11.sp)
                Text("V", color = TextSecond, fontWeight = FontWeight.Black, modifier = Modifier.weight(0.5f), textAlign = TextAlign.Center, fontSize = 11.sp)
                Text("D", color = TextSecond, fontWeight = FontWeight.Black, modifier = Modifier.weight(0.5f), textAlign = TextAlign.Center, fontSize = 11.sp)
                Text("+/-", color = TextSecond, fontWeight = FontWeight.Black, modifier = Modifier.weight(0.8f), textAlign = TextAlign.Center, fontSize = 11.sp)
                Text("PTS", color = Teal, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 11.sp)
            }
            
            Box(Modifier.fillMaxWidth().height(1.dp).background(Divider))

            LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 16.dp)) {
                itemsIndexed(standings) { index, stat ->
                    val isTopThree = index < 3
                    val rankColor = when (index) {
                        0 -> Color(0xFFFFD700)
                        1 -> Color(0xFFC0C0C0)
                        2 -> Color(0xFFCD7F32)
                        else -> TextSecond
                    }
                    val rowBg = if (index % 2 == 0) Color.Transparent else BgCardLight.copy(alpha=0.3f)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(rowBg)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Rank Indicator
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(0.5f)) {
                            if (isTopThree) {
                                Box(
                                    modifier = Modifier.size(24.dp).clip(CircleShape).background(rankColor.copy(alpha=0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("${index + 1}", color = rankColor, fontWeight = FontWeight.Black, fontSize = 12.sp)
                                }
                            } else {
                                Text("${index + 1}", color = rankColor, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                        
                        Spacer(Modifier.width(8.dp))
                        
                        // Team Name & Badge Concept
                        Row(modifier = Modifier.weight(3f), verticalAlignment = Alignment.CenterVertically) {
                            val initials = stat.teamName.take(2).uppercase()
                            Box(
                                modifier = Modifier.size(24.dp).clip(CircleShape).background(Divider),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(initials, color = TextPrimary, fontSize = 9.sp, fontWeight = FontWeight.Black)
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(stat.teamName, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1)
                        }

                        Text("${stat.played}", color = TextSecond, modifier = Modifier.weight(0.5f), textAlign = TextAlign.Center, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        Text("${stat.won}", color = Color(0xFF4CAF50), modifier = Modifier.weight(0.5f), textAlign = TextAlign.Center, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text("${stat.lost}", color = Color(0xFFFF5252), modifier = Modifier.weight(0.5f), textAlign = TextAlign.Center, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        
                        val diff = stat.goalDifference
                        Text(
                            if (diff > 0) "+$diff" else "$diff",
                            color = if (diff > 0) Color(0xFF4CAF50) else if (diff < 0) Color(0xFFFF5252) else TextSecond,
                            modifier = Modifier.weight(0.8f),
                            textAlign = TextAlign.Center,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        
                        Text("${stat.points}", color = Teal, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 15.sp)
                    }
                    if (index < standings.lastIndex) {
                        Box(Modifier.fillMaxWidth().height(1.dp).background(Divider))
                    }
                }
            }
        }
    }
}

@Composable
private fun TopScorersTab(scorers: List<com.example.myapplication.data.model.TopScorer>) {
    if (scorers.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("👟", fontSize = 48.sp, modifier = Modifier.padding(bottom = 16.dp))
                Text("Aucun buteur", color = TextPrimary, fontWeight = FontWeight.Bold)
                Text("Les buteurs s'afficheront ici", color = TextSecond, fontSize = 13.sp)
            }
        }
    } else {
        Column(modifier = Modifier.fillMaxSize()) {
            // Table Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(BgCardLight)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("#", color = TextSecond, fontWeight = FontWeight.Black, modifier = Modifier.weight(0.5f), fontSize = 11.sp, textAlign = TextAlign.Center)
                Spacer(Modifier.width(8.dp))
                Text("JOUEUR", color = TextSecond, fontWeight = FontWeight.Black, modifier = Modifier.weight(3f), fontSize = 11.sp)
                Text("BUTS", color = AccentPink, fontWeight = FontWeight.Black, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 11.sp)
            }
            
            Box(Modifier.fillMaxWidth().height(1.dp).background(Divider))

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                itemsIndexed(scorers) { index, scorer ->
                    val isTopThree = index < 3
                    val rankColor = when (index) {
                        0 -> Color(0xFFFFD700)
                        1 -> Color(0xFFC0C0C0)
                        2 -> Color(0xFFCD7F32)
                        else -> TextSecond
                    }
                    val rowBg = if (index % 2 == 0) Color.Transparent else BgCardLight.copy(alpha=0.3f)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(rowBg)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Rank Indicator
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.weight(0.5f)) {
                            if (isTopThree) {
                                Box(
                                    modifier = Modifier.size(24.dp).clip(CircleShape).background(rankColor.copy(alpha=0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("${index + 1}", color = rankColor, fontWeight = FontWeight.Black, fontSize = 12.sp)
                                }
                            } else {
                                Text("${index + 1}", color = rankColor, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                        
                        Spacer(Modifier.width(8.dp))

                        Column(modifier = Modifier.weight(3f)) {
                            Text(scorer.playerDescription, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text(scorer.teamName, color = Teal, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top=2.dp))
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(AccentPink.copy(alpha=0.15f))
                                .padding(vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("${scorer.goals}", color = AccentPink, fontWeight = FontWeight.Black, fontSize = 16.sp)
                                Spacer(Modifier.width(4.dp))
                                Text("⚽", fontSize = 12.sp)
                            }
                        }
                    }
                    if (index < scorers.lastIndex) {
                        Box(Modifier.fillMaxWidth().height(1.dp).background(Divider))
                    }
                }
            }
        }
    }
}
