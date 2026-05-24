package com.safi.harshLivesS2.util

import com.google.gson.Gson
import com.google.gson.JsonObject
import org.bukkit.Bukkit
import org.bukkit.OfflinePlayer
import java.io.File
import java.io.FileReader

object PlayerStatsUtil {
    val gson = Gson()

    fun getOfflineStatistic(player: OfflinePlayer, category: String, statKey: String): Long {
        val statsFolder = File(Bukkit.getServer().worldContainer, "world/players/stats")
        val playerFile = File(statsFolder, "${player.uniqueId}.json")

        if (!statsFolder.exists()) return 399L
        if (!playerFile.exists()) return 400L

        return try {
            FileReader(playerFile).use { reader ->
                // 1. Read the entire file as a JsonObject
                val root = gson.fromJson(reader, JsonObject::class.java)

                // 2. Drill down into "stats" -> category -> statKey
                val stats = root.getAsJsonObject("stats")
                val categoryObj = stats.getAsJsonObject(category)

                // 3. Return the Long value
                categoryObj.get(statKey)?.asLong ?: 0L
            }
        } catch (e: Exception) {
            // Log the error if you want to debug why it failed
            e.printStackTrace()
            401L
        }
    }
}