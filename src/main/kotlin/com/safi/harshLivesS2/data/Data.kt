package com.safi.harshLivesS2.data

import org.bukkit.Difficulty
import org.bukkit.Material
import java.util.Collections.emptyList

data class BingoCell(
    val row: Int = 0,
    val col: Int = 0,
    val advancementKey: String = "",
    val completed: Boolean = false
)

data class BingoBoard(
    val cells: List<BingoCell> = emptyList()
)

data class playerData(
    val name: String = "",
    var lives: Int = 5,
    var lastJoinedDay: Int = 1,
    var timeInSession: Long = 0L,
    var boogyeman: Boolean = false,
    var rewardStage: Int = 0,
)

data class dayData(
    val dayNumber: Int = 1,
    var borderSize: Int = 10000,
    var sessionDuration: Int = 10800,
    var dayDifficulty: Difficulty = Difficulty.EASY,
    var title: String = "First we mine Then we craft Let's Minecraft!",
    var event: String = "NoFighting"
)

data class sessionData(
    var currentDay:Int = 1,
    var timeInSession: Long = 0L,
    var inSession: Boolean = false,
)

data class serverSettings(
    var kickDeadPlayers: Boolean = false
)

data class Reward(
    var order: Int = 0,
    var material: Material? = Material.PAPER,
    var amount: Int = 1
)