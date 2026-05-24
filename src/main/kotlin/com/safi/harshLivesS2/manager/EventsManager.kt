package com.safi.harshLivesS2.manager

import com.safi.harshLivesS2.HarshLivesS2
import com.safi.harshLivesS2.util.AudioUtil
import com.safi.harshLivesS2.util.FormatUtils
import com.safi.harshLivesS2.util.LocatorBarUtil
import com.safi.harshLivesS2.util.RandomTpUtil
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import org.bukkit.Sound
import org.bukkit.Bukkit
import org.bukkit.Difficulty
import org.bukkit.GameRules
import org.bukkit.WorldBorder
import org.bukkit.entity.Player
import java.util.ArrayList
import java.util.Random

class EventsManager(
    private val plugin: HarshLivesS2,
    private val jsonFileManager: JsonFileManager,
    private val livesManager: LivesManager
) {

    var currentBoogyman: String? = null
    var boogymanKillCount: Int = 0
    private var boogymanTaskId: Int = -1
    var boogyemanStartTime: Long = 0L

    // =====================
    //    BORDER
    // =====================

    fun startBorderShrink() {
        val day = jsonFileManager.getOrAddDay(jsonFileManager.getSession().currentDay)
        val targetSize = day.borderSize.toDouble()
        val sessionDurationSeconds = plugin.requiredPlaytime

        // if mid-session (crash recovery), subtract already elapsed time
        val session = jsonFileManager.getSession()
        val elapsedSeconds = if (session.inSession) session.timeInSession / 1000L else 0L
        var remainingSeconds = (sessionDurationSeconds - elapsedSeconds)

        val world = Bukkit.getWorlds()[0]
        val border: WorldBorder = world.worldBorder

        // start from current size and shrink to target over remaining time
        val currentSize = border.size
        if (remainingSeconds < 0) {
            remainingSeconds = 0
        }
        border.changeSize(targetSize, remainingSeconds * 16L)

        plugin.logger.info("Border shrinking from $currentSize to $targetSize over ${remainingSeconds}s")
    }

    fun setBorderSize(size: Int) {
        val world = Bukkit.getWorlds()[0]
        val border: WorldBorder = world.worldBorder
        border.size = size.toDouble()
        plugin.logger.info("Border set to $size")
    }

    // =====================
    //    DIFFICULTY
    // =====================

    fun setDifficulty(difficulty: Difficulty) {
        for (world in Bukkit.getWorlds()) {
            world.difficulty = difficulty
        }
        plugin.logger.info("Difficulty set to ${difficulty.name}")
    }

    // =====================
    //    TITLE & EVENT
    // =====================

//    fun showDayTitle() {
//        val day = jsonFileManager.getOrAddDay(sessionManager.currentDay)
//        val titleLines = day.title.split("\n")
//        val titleText = titleLines.getOrElse(0) { "" }
//        val subtitleText = titleLines.getOrElse(1) { "" }
//
//        for (player in Bukkit.getOnlinePlayers()) {
//            player.sendTitle(
//                "§6§l$titleText",
//                "§e$subtitleText",
//                20,  // fade in ticks
//                80,  // stay ticks
//                20   // fade out ticks
//            )
//            // send event description as chat message after title
//            Bukkit.getScheduler().runTaskLater(plugin, Runnable {
//                player.sendMessage("§6§l======= Day ${sessionManager.currentDay} =======")
//                player.sendMessage("§e${day.event}")
//                player.sendMessage("§6§l==============================")
//            }, 60L) // send after 3 seconds so title is visible first
//        }
//    }

    fun runEvent() {
        val day = jsonFileManager.getOrAddDay(jsonFileManager.getSession().currentDay)
        val pastDay = jsonFileManager.getOrAddDay(jsonFileManager.getSession().currentDay - 1)
        when (day.event) {
            // add events here, matching the event string in dayData
            "NoFighting" -> {
                for (world in Bukkit.getWorlds()) {
                    world.setGameRule(GameRules.PVP, false)
                    world.setGameRule(GameRules.LOCATOR_BAR, true)
                    world.setGameRule(GameRules.ALLOW_ENTERING_NETHER_USING_PORTALS, false)
                    LocatorBarUtil.showPlayersOnLocatorBar()
                    world.setGameRule(GameRules.KEEP_INVENTORY, true)
                    world.setGameRule(GameRules.NATURAL_HEALTH_REGENERATION, true)
                }
                plugin.closedNether = true
                plugin.closedEnd = true

            }

            "NetherOpen" -> {
                for (world in Bukkit.getWorlds()) {
                    world.setGameRule(GameRules.PVP, true)
                    world.setGameRule(GameRules.LOCATOR_BAR, false)
                    world.setGameRule(GameRules.ALLOW_ENTERING_NETHER_USING_PORTALS, true)
                    world.setGameRule(GameRules.KEEP_INVENTORY, true)
                    world.setGameRule(GameRules.NATURAL_HEALTH_REGENERATION, true)
                }
                plugin.closedNether = false
                plugin.closedEnd = true
            }

            "EndOpen" -> {
                for (world in Bukkit.getWorlds()) {
                    world.setGameRule(GameRules.PVP, true)
                    world.setGameRule(GameRules.LOCATOR_BAR, false)
                    world.setGameRule(GameRules.ALLOW_ENTERING_NETHER_USING_PORTALS, true)
                    world.setGameRule(GameRules.KEEP_INVENTORY, true)
                    world.setGameRule(GameRules.NATURAL_HEALTH_REGENERATION, true)
                }
                plugin.closedNether = false
                plugin.closedEnd = false

            }

            "UHC" -> {
                for (world in Bukkit.getWorlds()) {
                    world.setGameRule(GameRules.PVP, true)
                    world.setGameRule(GameRules.LOCATOR_BAR, false)
                    world.setGameRule(GameRules.ALLOW_ENTERING_NETHER_USING_PORTALS, true)
                    world.setGameRule(GameRules.KEEP_INVENTORY, true)
                    world.setGameRule(GameRules.NATURAL_HEALTH_REGENERATION, false)
                    world.setGameRule(GameRules.SPAWN_PHANTOMS, false)
                }
                plugin.closedNether = false
                plugin.closedEnd = false

//                Bukkit.getOnlinePlayers().forEach { player ->
//                    Bukkit.getServer().advancementIterator().forEach { advancement ->
//                        val progress = player.getAdvancementProgress(advancement)
//                        progress.awardedCriteria.forEach { criteria ->
//                            progress.revokeCriteria(criteria)
//                        }
//                    }
//                }
                plugin.bingoUtil.currentBoard = jsonFileManager.getOrAddBingo()

            }

            "EndClosing" -> {

                for (world in Bukkit.getWorlds()) {
                    world.setGameRule(GameRules.PVP, false)
                    world.setGameRule(GameRules.LOCATOR_BAR, false)
                    world.setGameRule(GameRules.ALLOW_ENTERING_NETHER_USING_PORTALS, true)
                    world.setGameRule(GameRules.NATURAL_HEALTH_REGENERATION, true)
                    world.setGameRule(GameRules.KEEP_INVENTORY, true)
                }

                RandomTpUtil.tpRandomlyFromEnd(day.borderSize)

                plugin.closedNether = false
                plugin.closedEnd = true
            }

            "BoogyeHunts" -> {
                for (world in Bukkit.getWorlds()) {
                    world.setGameRule(GameRules.PVP, true)
                    world.setGameRule(GameRules.LOCATOR_BAR, true)
                    world.setGameRule(GameRules.ALLOW_ENTERING_NETHER_USING_PORTALS, false)
                    world.setGameRule(GameRules.NATURAL_HEALTH_REGENERATION, true)
                    world.setGameRule(GameRules.KEEP_INVENTORY, true)

                }
                RandomTpUtil.tpRandomlyFromEnd(day.borderSize)
                RandomTpUtil.tpRandomlyFromNether(day.borderSize)
                plugin.closedNether = true
                plugin.closedEnd = true

                LocatorBarUtil.showPlayersOnLocatorBar()
                for (player in Bukkit.getOnlinePlayers()) {
                    if (player.name != currentBoogyman) LocatorBarUtil.hideLocatorBarForPlayer(player)
                }

                startBoogymanCycle()

            }

            "SuddenDeath" -> {
                for (world in Bukkit.getWorlds()) {
                    world.setGameRule(GameRules.PVP, true)
                    world.setGameRule(GameRules.LOCATOR_BAR, true)
                    world.setGameRule(GameRules.ALLOW_ENTERING_NETHER_USING_PORTALS, false)
                    world.setGameRule(GameRules.NATURAL_HEALTH_REGENERATION, true)
                    world.setGameRule(GameRules.KEEP_INVENTORY, true)

                }
                RandomTpUtil.tpRandomlyFromEnd(day.borderSize)
                RandomTpUtil.tpRandomlyFromNether(day.borderSize)

                LocatorBarUtil.showPlayersOnLocatorBar()
                for (player in Bukkit.getOnlinePlayers()) {
                    LocatorBarUtil.showLocatorBarForPlayer(player)
                }

                plugin.closedNether = true
                plugin.closedEnd = true
            }

            else -> {
                plugin.logger.info("No handler for event: ${day.event}")

            }
        }
        setDifficulty(day.dayDifficulty)
        setBorderSize(pastDay.borderSize)
        startBorderShrink()
        for (world in Bukkit.getWorlds()) {
            world.setGameRule(GameRules.IMMEDIATE_RESPAWN,true)
        }

    }
    // =====================
    //    BOOGYMAN
    // =====================

    fun startBoogymanCycle() {
//        TODO fix session pause punishing the boogye early
        // runs every 20 minutes (20min * 60s * 20ticks = 24000 ticks)
        plugin.logger.info("startBoogymanCycle")
        boogymanTaskId = Bukkit.getScheduler().runTaskTimer(plugin, Runnable {
            plugin.logger.info("BoogymanCycleTick")
            checkBoogymanPunishment()
            assignNewBoogyman()
        },200L, 1800*20L).taskId
    }

    fun stopBoogymanCycle() {
        if (boogymanTaskId != -1) {
            Bukkit.getScheduler().cancelTask(boogymanTaskId)
            boogymanTaskId = -1
        }
        currentBoogyman = null
        boogymanKillCount = 0
    }

    fun onBoogymanKill(killer: String) {
        if (killer == currentBoogyman) {
            AudioUtil.playGlobal(
                Sound.ENTITY_ENDER_DRAGON_GROWL
            )
            boogymanKillCount++
        }
    }

    private fun checkBoogymanPunishment() {
        val boogyman = currentBoogyman ?: return
        if (boogymanKillCount < 1) {
            // no kill in the last 20 mins — lose a life
            livesManager.decreaseLives(boogyman, 1)
            Bukkit.broadcastMessage("§4§l☠ $boogyman §r§cfailed to get a kill as the Boogyman and lost a life!")
        }
    }

    private fun assignNewBoogyman() {
        val onlinePlayersBukkit = Bukkit.getOnlinePlayers()
        val onlinePlayers: ArrayList<Player> = ArrayList(onlinePlayersBukkit)
        if (onlinePlayers.size < 3) {

            Bukkit.getScheduler().runTaskLater(plugin, Runnable{
                assignNewBoogyman()
            },100L)
            plugin.logger.info("Cant find a player to assign as a boogyeman, retrying after 5 seconds.")
            return
        }
        val random = Random()
        val randomIndex = random.nextInt(onlinePlayers.size)
        val newBoogyman: Player = onlinePlayers[randomIndex]

        boogyemanStartTime = System.currentTimeMillis()
        currentBoogyman = newBoogyman.name
        boogymanKillCount = 0
        val boogyeActionBar = Runnable{
            val elapsedSec = (System.currentTimeMillis() - boogyemanStartTime)/1000L
            val remainSec = 1800 - elapsedSec
            val boogye = Bukkit.getOnlinePlayers().find { it.name == currentBoogyman}
            if (boogye != null && boogymanKillCount == 0){
                boogye.sendActionBar(Component.text("☠ BOOGYMAN ☠, You have ").color(NamedTextColor.DARK_RED)
                    .append(Component.text(FormatUtils.formatClock(remainSec)))
                    .append(Component.text(" to get a kill or get punished").color(NamedTextColor.DARK_RED))
                )
            }
        }
        Bukkit.getScheduler().runTaskTimer(plugin, Runnable{
            Bukkit.getScheduler().runTaskLater(plugin, boogyeActionBar,0L)
            Bukkit.getScheduler().runTaskLater(plugin, boogyeActionBar,20L)
            Bukkit.getScheduler().runTaskLater(plugin, boogyeActionBar,40L)
            Bukkit.getScheduler().runTaskLater(plugin, boogyeActionBar,60L)
            Bukkit.getScheduler().runTaskLater(plugin, boogyeActionBar,80L)
            Bukkit.getScheduler().runTaskLater(plugin, boogyeActionBar,100L)
        } ,200L,2000L)
        // notify the boogyman privately
        newBoogyman.sendMessage("§4§l☠ You are the Boogyman! §r§cGet a kill in the next 30 minutes or lose a life!, note: Try not to share your screen >:)")
        newBoogyman.sendTitle("§4§l☠ BOOGYMAN ☠", "§cGet a kill or lose a life!", 20, 10*20, 20)

        // broadcast to everyone else
        for (player in onlinePlayers) {
            LocatorBarUtil.hideLocatorBarForPlayer(player)
            if (player.name != newBoogyman.name) {
                player.sendMessage("§4§l☠ A new Boogyman has been chosen... §r§cGood luck.")
            }else{
                LocatorBarUtil.showLocatorBarForPlayer(player)
            }
        }
        plugin.logger.info("New boogyman assigned: ${newBoogyman.name}")
    }
}