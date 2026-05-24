package com.safi.harshLivesS2.manager

import com.safi.harshLivesS2.HarshLivesS2
import com.safi.harshLivesS2.util.AudioUtil
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import org.bukkit.Bukkit
import org.bukkit.GameMode
import org.bukkit.Sound
import org.bukkit.entity.Player
import java.lang.System.currentTimeMillis
import java.util.HashMap

class PlayTimeManager(
    private val plugin: HarshLivesS2,
    private val jsonFileManager: JsonFileManager,
    private val livesManager: LivesManager,
)
{
    var sessionDay: Int = 0

    var joinTimes: HashMap<String,Long> = HashMap()
    var accumulatedTimes: HashMap<String, Long> = HashMap()

    fun playerJoined(player: String) {
        punishmentCheck(player)
    }
    fun playerQuit(player: String) {
        val joinTime: Long = joinTimes.getOrDefault(player, currentTimeMillis())
        val elapsed: Long = currentTimeMillis() - joinTime
        val total: Long = accumulatedTimes.getOrDefault(player, 0L) + elapsed
        val playerPlayTime: Long = total / 1000L
        jsonFileManager.editPlayer(player, "timeInSession", playerPlayTime)
        accumulatedTimes[player] = playerPlayTime * 1000L
        joinTimes[player] = currentTimeMillis()
    }
    fun playerEdit(player: String, attribute: String, time: Long,format: String){

        if (joinTimes.containsKey(player)) {
            playerQuit(player)
        }
        var playerFile = jsonFileManager.getOrAddPlayer(player)
        var timeFormated: Long
        timeFormated = when (format){
            "s" -> {
                time
            }
            "m" -> {
                time * 60L
            }
            "h" -> {
                time * 60L * 60L

                }
            else -> 0L
            }
        when (attribute){
            "add" -> {
                jsonFileManager.editPlayer(player,"timeInSession",playerFile.timeInSession + timeFormated)
            }
            "reduce" -> {
                jsonFileManager.editPlayer(player,"timeInSession",playerFile.timeInSession - timeFormated)
            }
            "set" -> {
                jsonFileManager.editPlayer(player,"timeInSession",timeFormated)
            }

        }
        var playerNewFile = jsonFileManager.getOrAddPlayer(player)

        accumulatedTimes.put(player,playerNewFile.timeInSession*1000L)
        joinTimes.put(player,currentTimeMillis())
    }
    fun punishmentCheck(player: String){
        var lastJoinedDay: Int = jsonFileManager.getOrAddPlayer(player).lastJoinedDay
        var decreaseAmount: Int = 0
        var punished: Boolean = false
        var playerEntity: Player? = Bukkit.getPlayer(player)!!
        if (playerEntity!!.gameMode == GameMode.SPECTATOR) playerEntity = null
        if (lastJoinedDay < sessionDay){
            if (sessionDay == 7){
                plugin.logger.info("${plugin.sessionManager.getPassedTime()} + ${(plugin.sessionManager.getPassedTime() > plugin.requiredPlaytime/4)}")
                if (plugin.sessionManager.getPassedTime() > plugin.requiredPlaytime/4){
                    punished = true
                    decreaseAmount++
                    decreaseAmount++
                    playerEntity!!.sendMessage(
                        Component.text("You have lost 2 lives for being late to the final day").color(
                            NamedTextColor.DARK_RED
                        )
                    )

                }
            }

        }

        while (lastJoinedDay < sessionDay){
            plugin.logger.info("Punishing $player, lastJoinedDay: $lastJoinedDay")
            if(jsonFileManager.getOrAddPlayer(player).timeInSession < plugin.requiredPlaytime){
                decreaseAmount++
                punished = true
                playerEntity!!.sendMessage(
                    Component.text("You have lost a life for missing a day or not completing required time").color(
                        NamedTextColor.DARK_RED
                    )
                )

            }
            jsonFileManager.editPlayer(player,"timeInSession",0L)
            lastJoinedDay++
        }
        plugin.logger.info("decreasing $decreaseAmount")

        if (playerEntity != null) {
            when(punished){
                true -> AudioUtil.playFor(playerEntity, Sound.ENTITY_ZOMBIE_INFECT)
                false -> AudioUtil.playFor(playerEntity, Sound.ENTITY_ALLAY_ITEM_GIVEN)
            }

        }
        livesManager.decreaseLives(player,decreaseAmount)
        jsonFileManager.editPlayer(player,"lastJoinedDay",lastJoinedDay)
        val savedTime: Long = jsonFileManager.getOrAddPlayer(player).timeInSession * 1000L // convert seconds to ms
        accumulatedTimes[player] = savedTime
        joinTimes[player] = currentTimeMillis()

    }

}