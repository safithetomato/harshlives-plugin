package com.safi.harshLivesS2.util

import org.bukkit.Sound
import org.bukkit.Bukkit
import org.bukkit.Location
import org.bukkit.entity.Player

object AudioUtil {

    /**
     * Plays a sound for every player online.
     * Example: AudioUtil.playGlobal(Sound.sound(org.bukkit.Sound.ENTITY_EXPERIENCE_ORB_PICKUP, Sound.Source.MASTER, 1f, 1f))
     */
    fun playGlobal(sound: Sound) {
        val soundIt = net.kyori.adventure.sound.Sound.sound(sound, net.kyori.adventure.sound.Sound.Source.MASTER, 1f, 1f)
        for (player in Bukkit.getOnlinePlayers()) {
            player.playSound(soundIt)
        }
    }

    /**
     * Plays a sound at a specific location for everyone nearby to hear.
     * Example: AudioUtil.playAt(location, Sound.sound(org.bukkit.Sound.BLOCK_END_PORTAL_FRAME_FILL, Sound.Source.BLOCK, 1f, 1f))
     */
    fun playAt(location: Location, sound: Sound) {
        val soundIt = net.kyori.adventure.sound.Sound.sound(sound, net.kyori.adventure.sound.Sound.Source.MASTER, 1f, 1f)
        location.world?.playSound(soundIt, location.x, location.y, location.z)
    }

    fun playFor(player: Player, sound: Sound) {
        val soundIt = net.kyori.adventure.sound.Sound.sound(sound, net.kyori.adventure.sound.Sound.Source.MASTER, 1f, 1f)
        player.playSound(soundIt)
    }
}
