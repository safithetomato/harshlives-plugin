package com.safi.harshLivesS2.util

import org.bukkit.Bukkit
import org.bukkit.attribute.Attribute
import org.bukkit.entity.Player

object LocatorBarUtil {
    fun hideLocatorBarForPlayer(player: Player) {
        dispatchSet(player,0.0)
    }
    fun showLocatorBarForPlayer(player: Player) {
        dispatchSet(player,14000.0)
    }
    fun showPlayersOnLocatorBar() {
        for (player in Bukkit.getOnlinePlayers()) {
            transmitSet(player,14000.0)
        }
    }

    private fun dispatchSet(player: Player, value: Double) {
        Bukkit.dispatchCommand(
            Bukkit.getConsoleSender(),
            String.format(
                "attribute %s minecraft:waypoint_receive_range base set %s",
                player.getName(), value
            )
        )
    }
    private fun transmitSet(player: Player, value: Double) {
        Bukkit.dispatchCommand(
            Bukkit.getConsoleSender(),
            String.format(
                "attribute %s minecraft:waypoint_transmit_range base set %s",
                player.getName(), value
            )
        )
    }

}