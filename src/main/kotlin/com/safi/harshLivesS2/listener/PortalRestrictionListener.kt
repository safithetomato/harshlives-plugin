package com.safi.harshLivesS2.listener

import com.safi.harshLivesS2.HarshLivesS2
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerPortalEvent
import org.bukkit.event.player.PlayerTeleportEvent

class PortalRestrictionListener(private val plugin: HarshLivesS2) : Listener {

    @EventHandler
    fun onPlayerPortal(event: PlayerPortalEvent) {
        // Only check if it is an END_PORTAL cause
        if (event.cause == PlayerTeleportEvent.TeleportCause.END_PORTAL) {

            // Logic: Check if they meet your Bingo/Session requirements
            // Replace 'hasUnlockedEnd()' with your actual logic
            if (plugin.closedEnd) {

                // 1. Cancel the teleportation
                event.isCancelled = true

                // 2. Optional: Send them a message
                event.player.sendMessage(
                    Component.text("The End is Closed", NamedTextColor.RED)
                )

                // 3. Optional: Play a sound so they know it failed
                event.player.playSound(
                    net.kyori.adventure.sound.Sound.sound(
                        org.bukkit.Sound.ENTITY_ENDERMAN_AMBIENT,
                        net.kyori.adventure.sound.Sound.Source.PLAYER,
                        1f, 0.5f
                    )
                )
            }
        }
    }

}
