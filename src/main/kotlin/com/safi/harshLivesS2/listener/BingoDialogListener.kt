//package com.safi.harshLivesS2.listener
//
//import com.safi.harshLivesS2.manager.JsonFileManager
//import com.safi.harshLivesS2.util.BingoDialogUtil
//import io.papermc.paper.event.player.PlayerCustomClickEvent
//import net.kyori.adventure.key.Key
//import io.papermc.paper.connection.PlayerGameConnection
//import org.bukkit.event.EventHandler
//import org.bukkit.event.Listener
//
//class BingoDialogListener(
//    private val jsonFileManager: JsonFileManager
//) : Listener {
//
//    @EventHandler
//    fun onBingoOpen(event: PlayerCustomClickEvent) {
//        if (!event.identifier.equals(Key.key("harshlivess2:bingo/open"))) return
//
//        val connection = event.commonConnection
//        if (connection !is PlayerGameConnection) return
//
//        val player = connection.player
//        val playerData = jsonFileManager.getOrAddPlayer(player.name)
//
//        BingoDialogUtil.showBingoDialog(player)
//    }
//}