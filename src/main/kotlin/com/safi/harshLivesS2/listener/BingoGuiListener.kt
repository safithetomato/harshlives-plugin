package com.safi.harshLivesS2.listener

import com.safi.harshLivesS2.data.BingoInventoryHolder
import net.kyori.adventure.text.Component
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.event.inventory.InventoryType

class BingoGuiListener : Listener {

    @EventHandler
    fun onInventoryClick(event: InventoryClickEvent) {
        // Check if the title matches your Bingo Board
        // Using plain text is easiest, but if you used Components, use .title()
        val title = event.view.title()
        if (event.inventory.holder is BingoInventoryHolder) {
            event.isCancelled = true
        }
    }
}