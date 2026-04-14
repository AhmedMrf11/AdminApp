const functions = require("firebase-functions");
const admin = require("firebase-admin");
admin.initializeApp();

// Triggered when a match document is updated (Started or Finished)
exports.onMatchUpdate = functions.firestore
    .document("matches/{matchId}")
    .onUpdate(async (change, context) => {
        const after = change.after.data();
        const before = change.before.data();

        // 1. MATCH STARTED
        if (before.statut !== "EN_COURS" && after.statut === "EN_COURS") {
            const teamA = after.equipeDomicile_id;
            const teamB = after.equipeExterieur_id;
            
            // Build the message
            const message = {
                notification: {
                    title: "Le match commence ! ⚽",
                    body: `${teamA} vs ${teamB} est en direct. Suivez le score !`
                }
            };
            
            // Send to both teams' topics using Condition
            const condition = `'team_${teamA}' in topics || 'team_${teamB}' in topics`;
            try {
                await admin.messaging().send({
                    ...message,
                    condition: condition
                });
                console.log(`Sent match start notification for ${teamA} vs ${teamB}`);
            } catch (err) {
                console.error("Error sending match start notification:", err);
            }
        }
        
        // 2. MATCH FINISHED
        if (before.statut !== "TERMINE" && after.statut === "TERMINE") {
            const teamA = after.equipeDomicile_id;
            const teamB = after.equipeExterieur_id;
            const scoreA = after.scoreEquipeA;
            const scoreB = after.scoreEquipeB;
            
            const message = {
                notification: {
                    title: "Match Terminé 🏁",
                    body: `${teamA} ${scoreA} - ${scoreB} ${teamB}`
                }
            };
            
            const condition = `'team_${teamA}' in topics || 'team_${teamB}' in topics`;
            try {
                await admin.messaging().send({
                    ...message,
                    condition: condition
                });
                console.log(`Sent match finished notification for ${teamA} vs ${teamB}`);
            } catch (err) {
                console.error("Error sending match finished notification:", err);
            }
        }
        
        return null;
    });

// Triggered when a new match_event is added (like a Goal)
exports.onMatchEventCreated = functions.firestore
    .document("matches/{matchId}/match_events/{eventId}")
    .onCreate(async (snap, context) => {
        const event = snap.data();
        
        if (event.typeEvenement === "BUT" || event.typeEvenement === "PENALTY_GOAL") {
            const teamId = event.team_id;
            let player = event.description || event.player_id || "Un joueur";
            
            // Clean up player description if prefixed
            player = player.replace(/⚽ BUT! /gi, "").replace(/BUT! /gi, "").replace(/PENALTY! /gi, "").trim();

            const message = {
                notification: {
                    title: `⚽ BUUUUT pour ${teamId} !`,
                    body: `${player} vient de marquer !`
                },
                topic: `team_${teamId}`
            };
            
            try {
                await admin.messaging().send(message);
                console.log(`Sent goal notification for ${teamId}`);
            } catch (err) {
                console.error("Error sending goal notification:", err);
            }
        }
        
        return null;
    });
