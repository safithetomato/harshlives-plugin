package com.safi.harshLivesS2.util

import org.bukkit.Bukkit
import org.bukkit.Location
import org.bukkit.Sound
import org.bukkit.World
import org.bukkit.entity.Player

object RandomTpUtil {
    fun tpRandomlyFromEnd(borderSize: Int) {
        var overworld: World? = null
        for (world in Bukkit.getWorlds()) {
            if (world.environment == World.Environment.NORMAL) {
                overworld = world
            }
            if (world.environment == World.Environment.THE_END && overworld != null) {
                for (player in world.players) {
                    val range = borderSize / 2
                    val x = IntRange(-range, range).random()
                    val z = IntRange(-range, range).random()

                    val y = overworld.getHighestBlockAt(x, z).y + 1.1

                    val targetLocation = Location(overworld, x - 1.1, y, z - 1.1)
                    player.teleport(targetLocation)
                }
            }

        }

    }

    fun tpRandomlyFromNether(borderSize: Int) {
        var overworld: World? = null
        for (world in Bukkit.getWorlds()) {
            if (world.environment == World.Environment.NORMAL) {
                overworld = world
            }
            if (world.environment == World.Environment.NETHER && overworld != null) {
                for (player in world.players) {
                    val range = borderSize / 2
                    val x = IntRange(-range, range).random()
                    val z = IntRange(-range, range).random()

                    val y = overworld.getHighestBlockAt(x, z).y + 1.1

                    val targetLocation = Location(overworld, x - 1.1, y, z - 1.1)
                    player.teleport(targetLocation)
                }
            }

        }

    }

    fun tpRandomlyInOverworld(borderSize: Int, player: Player) {
        var overworld: World? = Bukkit.getWorlds().find { it.environment == World.Environment.NORMAL }
        if (overworld!!.environment == World.Environment.NORMAL) {
            val range = borderSize / 2
            val x = IntRange(-range, range).random()
            val z = IntRange(-range, range).random()

            val y = overworld.getHighestBlockAt(x, z).y + 1.1

            val targetLocation = Location(overworld, x - 1.1, y, z - 1.1)
            player.teleport(targetLocation)
            AudioUtil.playFor(player, Sound.ENTITY_PLAYER_TELEPORT)

        }
    }
}
