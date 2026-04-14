package com.example.myapplication.data.model

enum class SportType(
    val displayName: String,
    val emoji: String,
    val hasTime: Boolean,
    val periodCount: Int,
    val periodDurationMin: Int,
    val minPlayersOnField: Int
) {
    FOOTBALL("Football", "⚽", true, 2, 45, 11),
    HANDBALL("Handball", "🤾", true, 2, 30, 7),
    BASKETBALL("Basketball", "🏀", true, 4, 10, 5),
    VOLLEYBALL("Volleyball", "🏐", false, 5, 0, 6);

    companion object {
        fun fromString(name: String): SportType {
            return values().find { it.displayName.equals(name, ignoreCase = true) } ?: FOOTBALL
        }
    }
}
