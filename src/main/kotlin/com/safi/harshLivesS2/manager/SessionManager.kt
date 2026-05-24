package com.safi.harshLivesS2.manager

import com.safi.harshLivesS2.HarshLivesS2
import com.safi.harshLivesS2.util.AudioUtil
import com.safi.harshLivesS2.util.FormatUtils
import com.safi.harshLivesS2.util.FormatUtils.formatTime
import com.safi.harshLivesS2.util.FormatUtils.formatClock
import com.safi.harshLivesS2.util.PlayerStatsUtil
import io.papermc.paper.dialog.Dialog
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.TextColor
import net.kyori.adventure.text.format.TextDecoration
import net.kyori.adventure.title.Title
import net.megavex.scoreboardlibrary.api.sidebar.Sidebar
import org.bukkit.Bukkit
import org.bukkit.Color
import org.bukkit.Sound
import org.bukkit.entity.Player
import java.lang.System.currentTimeMillis
import java.time.Duration

class SessionManager(
    private val plugin: HarshLivesS2,
    private val jsonFileManager: JsonFileManager,
    private val playTimeManager: PlayTimeManager,
    private val eventsManager: EventsManager

) {
    var sessionStartTime: Long = 0
    var sessionEndTime: Long = 0
    var currentDay: Int = 0
    var sessionStarted: Boolean = false
    var tickId: Int = -1
    val playerSidebars = mutableMapOf<String, Sidebar>()
//    val dialog: Dialog = Dialog.create(
//        builder -> builder.empty()
//    .base(DialogBase.builder(Component.text("Title")).build())
//    .type(DialogType.notice())

    fun startSession() {
        if (sessionStarted) return
        Bukkit.getScheduler().runTaskLater(plugin, Runnable {

            val session = jsonFileManager.getSession()
            currentDay = session.currentDay
            val day = jsonFileManager.getOrAddDay(currentDay)
            playTimeManager.sessionDay = currentDay


            var sessionDuration: Long = day.sessionDuration.toLong()
            sessionStartTime = currentTimeMillis()
            if (session.inSession) {

                sessionDuration -= session.timeInSession
            } else {
                jsonFileManager.editSession(currentDay, 0L, false)
            }

            sessionDuration = sessionDuration.coerceAtLeast(0L)
            sessionEndTime = sessionStartTime + (sessionDuration * 1000L)

            for (player in Bukkit.getOnlinePlayers()) {
                playTimeManager.playerJoined(player.name)
            }
            if (day.dayNumber != 7) {
                plugin.requiredPlaytime = ((day.sessionDuration / 3).toLong()).coerceAtMost(3600L)
            }
            if (day.dayNumber == 7) {
                plugin.requiredPlaytime = ((day.sessionDuration - (day.sessionDuration / 4)).toLong()).coerceAtLeast((day.sessionDuration * 0.8).toLong())
            }

            eventsManager.runEvent()

            sessionStarted = true

            if (tickId == -1){
                sessionTick()
            }

            AudioUtil.playGlobal(Sound.BLOCK_AMETHYST_CLUSTER_PLACE)
            plugin.logger.info("session ticked successfully!")
            for (player in Bukkit.getOnlinePlayers()){
                val times = Title.Times.times(
                    Duration.ofMillis(0),    // Fade In
                    Duration.ofSeconds(7),   // Stay
                    Duration.ofMillis(1000)  // Fade Out
                )


                val title = Title.title(Component.text("Day ${currentDay}"), Component.text(jsonFileManager.getOrAddDay(currentDay).title).color(NamedTextColor.YELLOW), times)
                player.showTitle(title)

            }

        }, 200L)

    }

    fun endSession(){

        // warn players 10 seconds before shutting down
        if (currentDay !=7){
            Bukkit.broadcastMessage("§c§lSession has ended! Server shutting down in 10 seconds...")
            Bukkit.getScheduler().runTaskLater(plugin, Runnable {
                for(player in Bukkit.getOnlinePlayers()){
                    if (currentDay < 7) player.kick(Component.text("Session Ended").color(NamedTextColor.AQUA)
                        .append(Component.text(" See you Tomorrow!").color(NamedTextColor.WHITE)).decorate(
                            TextDecoration.BOLD))
                }
                Bukkit.shutdown()
            }, 200L) // 200 ticks = 10 seconds
        }else {
            endingSequence()
        }

        jsonFileManager.editSession(currentDay + 1, 0L, false)

        sessionStarted = false
        AudioUtil.playGlobal(Sound.AMBIENT_CAVE)

    }

    fun pauseSession(){
        saveSessionTime()
        // pause: stop the tick, save online players' playtime, and mark session as paused
        sessionStarted = false
        for (player in Bukkit.getOnlinePlayers()) {
            playTimeManager.playerQuit(player.name)
        }
        plugin.logger.info("Session paused at day $currentDay")

    }

    fun saveSessionTime() {
        if (!sessionStarted) return
        val elapsed = ((System.currentTimeMillis() - sessionStartTime) / 1000L).coerceAtLeast(0L)
        jsonFileManager.editSession(currentDay, elapsed, true)
    }


    fun setSession(day: Int){

        val sessionRemainingSeconds: Long = (sessionEndTime - currentTimeMillis()) / 1000L

        val elapsed = jsonFileManager.getOrAddDay(currentDay).sessionDuration - sessionRemainingSeconds

        jsonFileManager.editSession(day,elapsed,jsonFileManager.getSession().inSession)
        currentDay = day
    }

    fun getRemainingTime(): Long {
        val sessionRemainingSeconds: Long =  (sessionEndTime - currentTimeMillis()) / 1000L
        return sessionRemainingSeconds
    }

    fun getPassedTime(): Long {
        val sessionRemainingSeconds: Long = (sessionEndTime - currentTimeMillis()) / 1000L
        val day = jsonFileManager.getOrAddDay(currentDay)

        var sessionDuration: Long = day.sessionDuration.toLong()

        return sessionDuration - sessionRemainingSeconds
    }

    fun sessionTick() {
        tickId = Bukkit.getScheduler().runTaskTimer(plugin, Runnable {
            val requiredPlayTimeSeconds = plugin.requiredPlaytime // 1 hour in seconds
            val sessionRemainingSeconds = getRemainingTime()
            val remainingHours = sessionRemainingSeconds / 3600
            val remainingMinutes = (sessionRemainingSeconds % 3600) / 60
            val remainingSeconds = sessionRemainingSeconds % 60

            if (!sessionStarted){
                return@Runnable
            }
            for (player in Bukkit.getOnlinePlayers()) {
                val joinTime = playTimeManager.joinTimes[player.name] ?: continue
                val accumulatedTime = playTimeManager.accumulatedTimes[player.name] ?: continue
                val playTime: Long = (accumulatedTime + (currentTimeMillis() - joinTime)) / 1000L

                val playedHours = playTime / 3600
                val playedMinutes = (playTime % 3600) / 60
                val playedSeconds = playTime % 60

                val playtimeColor: TextColor = if (playTime < requiredPlayTimeSeconds) {
                    TextColor.color(NamedTextColor.WHITE)
                } else {
                    TextColor.color(NamedTextColor.GREEN)
                }
//                val boogyePlayer: Player? = Bukkit.getPlayer(eventsManager.currentBoogyman!!)
//                if (boogyePlayer != null ){
//                    if (eventsManager.boogymanKillCount == 0){
//                        boogyePlayer.sendActionBar(Component.text("You are the boogyeman, Get a Kill or Lose 2 Lives").color(
//                            NamedTextColor.RED
//                        ))
//                    }else{
//                        boogyePlayer.sendActionBar(Component.text("You have got a kill, Success!").color(
//                            NamedTextColor.GREEN
//                        ))
//
//                    }
//
//                }
                val sidebar: Sidebar = playerSidebars[player.name]!!

                sidebar.line(
                    1, Component.text("Day:  ").color(TextColor.color(NamedTextColor.GREEN)).append(
                        Component.text("$currentDay").color(NamedTextColor.WHITE)
                            .append(Component.text("▶").color(NamedTextColor.GREEN))
                    )
                )
                sidebar.line(
                    2, Component.text("Lives: ").color(TextColor.color(NamedTextColor.RED))
                        .append(Component.text("${plugin.playersLives[player.name]}").color(NamedTextColor.WHITE)
                        .append(Component.text("❤").color(NamedTextColor.RED))
                        )
                )
                sidebar.line(
                    5, Component.text("⌚").color(TextColor.color(NamedTextColor.AQUA)).append(
                    Component.text(formatClock(playedHours,playedMinutes, playedSeconds), playtimeColor)
                        .append(Component.text(" / ${formatClock(plugin.requiredPlaytime)}").color(TextColor.color(NamedTextColor.GRAY)))
                ))
                sidebar.line(
                    8,
                    Component.text("   ")
                        .append(Component.text("⌛").color(NamedTextColor.GOLD))
                        .append(Component.text(formatClock(remainingHours, remainingMinutes, remainingSeconds),
                        NamedTextColor.WHITE)
                            ))
                sidebar.addPlayer(player)

            }

//            plugin.logger.info("Session running for ${elapsedMinutes}m ${elapsedSeconds}s | Closes in ${remainingMinutes}m ${remainingSeconds}s")
            // warn players at 10 minutes and 1 minute remaining
            if (sessionRemainingSeconds == 600L) {
                Bukkit.broadcastMessage("§e§lSession ends in 10 minutes!")
            }
            if (sessionRemainingSeconds == 60L) {
                Bukkit.broadcastMessage("§c§lSession ends in 1 minute!")
            }

            if (currentTimeMillis() > sessionEndTime) {
                endSession()
                plugin.logger.info("Session ended!")
            }

        }, 0L, 20L).taskId
    }
    fun endingSequence() {

        val playersKills = Runnable{
            for (player in Bukkit.getOfflinePlayers()) {
                val kills = PlayerStatsUtil.getOfflineStatistic(player,"minecraft:custom","minecraft:player_kills")
                Bukkit.broadcast(Component.text("${player.name} has: ").color(NamedTextColor.GOLD)
                    .append(Component.text(kills))
                    .append(Component.text(" kills!").color(NamedTextColor.GOLD)))
            }
        }
        val playersPlaytime = Runnable{
            for (player in Bukkit.getOfflinePlayers()) {
                val playtime = PlayerStatsUtil.getOfflineStatistic(player,"minecraft:custom","minecraft:play_time")/20
                Bukkit.broadcast(Component.text("${player.name} has played for: ").color(NamedTextColor.GOLD)
                    .append(Component.text(formatClock(playtime))))
            }

        }

        // Phase 1 - Thanks message with fanfare
        AudioUtil.playGlobal(Sound.UI_TOAST_CHALLENGE_COMPLETE)
        Bukkit.broadcast(
            Component.text("⭐ Thanks Everyone for Playing! ⭐")
                .color(NamedTextColor.GOLD)
                .decorate(TextDecoration.BOLD)
        )

        // Phase 2 - Stats intro
        Bukkit.getScheduler().runTaskLater(plugin, Runnable {
            AudioUtil.playGlobal(Sound.BLOCK_NOTE_BLOCK_CHIME)
            Bukkit.broadcast(Component.newline())
            Bukkit.broadcast(
                Component.text("▬▬▬▬▬ And now... with the players stats! ▬▬▬▬▬")
                    .color(NamedTextColor.AQUA)
                    .decorate(TextDecoration.BOLD)
            )
            Bukkit.broadcast(Component.newline())
        }, 80L)

        // Phase 3 - Kills
        Bukkit.getScheduler().runTaskLater(plugin, Runnable {
            AudioUtil.playGlobal(Sound.ENTITY_ARROW_HIT_PLAYER)
            Bukkit.broadcast(
                Component.text("⚔ Player Kills ⚔")
                    .color(NamedTextColor.RED)
                    .decorate(TextDecoration.BOLD)
            )
            playersKills.run()
        }, 150L)

        // Phase 4 - Playtime
        Bukkit.getScheduler().runTaskLater(plugin, Runnable {
            AudioUtil.playGlobal(Sound.BLOCK_NOTE_BLOCK_BELL)
            Bukkit.broadcast(Component.newline())
            Bukkit.broadcast(
                Component.text("⏱ Player Playtime ⏱")
                    .color(NamedTextColor.GREEN)
                    .decorate(TextDecoration.BOLD)
            )
            playersPlaytime.run()
        }, 350L)

        // Phase 5 - Goodbye
        Bukkit.getScheduler().runTaskLater(plugin, Runnable {
            AudioUtil.playGlobal(Sound.UI_TOAST_CHALLENGE_COMPLETE)
            Bukkit.broadcast(Component.newline())
            Bukkit.broadcast(
                Component.text("▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬")
                    .color(NamedTextColor.GOLD)
                    .decorate(TextDecoration.BOLD)
            )
            Bukkit.broadcast(
                Component.text("  See you next time! 👋")
                    .color(NamedTextColor.YELLOW)
                    .decorate(TextDecoration.BOLD)
            )
            Bukkit.broadcast(
                Component.text("▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬▬")
                    .color(NamedTextColor.GOLD)
                    .decorate(TextDecoration.BOLD)
            )
        }, 550L)

        // Phase 6 - Kick players
        Bukkit.getScheduler().runTaskLater(plugin, Runnable {
            for (player in Bukkit.getOnlinePlayers()) {
                player.kick(
                    Component.text("⭐ Thanks for Playing! ⭐\n")
                        .color(NamedTextColor.GOLD)
                        .decorate(TextDecoration.BOLD)
                )
            }
            Bukkit.shutdown()
        }, 700L)
    }
}