package com.safi.harshLivesS2.data

import org.bukkit.inventory.Inventory
import org.bukkit.inventory.InventoryHolder

class BingoInventoryHolder : InventoryHolder {
    override fun getInventory(): Inventory = throw UnsupportedOperationException()
}
