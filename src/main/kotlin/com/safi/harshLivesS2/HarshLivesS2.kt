package com.safi.harshLivesS2

import com.safi.harshLivesS2.data.BingoBoard
import com.safi.harshLivesS2.listener.BingoGuiListener
import com.safi.harshLivesS2.listener.PlayerListener
import com.safi.harshLivesS2.listener.PortalRestrictionListener
import com.safi.harshLivesS2.manager.JsonFileManager
import com.safi.harshLivesS2.manager.LivesManager
import com.safi.harshLivesS2.manager.PlayTimeManager
import com.safi.harshLivesS2.manager.SessionManager
import com.safi.harshLivesS2.manager.EventsManager
import com.safi.harshLivesS2.util.BingoUtil
import com.safi.harshLivesS2.util.FormatUtils
import com.safi.harshLivesS2.util.PlayerStatsUtil
import dev.jorel.commandapi.CommandAPI
import dev.jorel.commandapi.CommandAPICommand
import dev.jorel.commandapi.CommandAPIPaperConfig
import dev.jorel.commandapi.CommandPermission
import dev.jorel.commandapi.arguments.ArgumentSuggestions
import dev.jorel.commandapi.arguments.BooleanArgument
import dev.jorel.commandapi.arguments.IntegerArgument
import dev.jorel.commandapi.arguments.LongArgument
import dev.jorel.commandapi.arguments.MultiLiteralArgument
import dev.jorel.commandapi.arguments.StringArgument
import dev.jorel.commandapi.executors.CommandExecutor
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.event.ClickEvent
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.TextColor
import org.bukkit.Bukkit
import org.bukkit.Difficulty
import org.bukkit.entity.Player
import org.bukkit.plugin.java.JavaPlugin
import java.lang.System.currentTimeMillis
import java.util.ArrayList
class HarshLivesS2 : JavaPlugin() {

    lateinit var playerListener: PlayerListener
    lateinit var jsonFileManager: JsonFileManager
    lateinit var livesManager: LivesManager
    lateinit var sessionManager: SessionManager
    lateinit var playTimeManager: PlayTimeManager
    lateinit var eventsManager: EventsManager
    lateinit var bingoGuiListener: BingoGuiListener
    lateinit var bingoUtil: BingoUtil
    lateinit var portalRestrictionListener: PortalRestrictionListener

    var playersLives: HashMap<String,Int> = HashMap()
    var closedEnd: Boolean = true
    var closedNether: Boolean = true

    var requiredPlaytime: Long = 3600L

    override fun onLoad() {
        CommandAPI.onLoad(CommandAPIPaperConfig(this))
        registerCommands()
    }

    override fun onEnable() {

        CommandAPI.onEnable()

        jsonFileManager = JsonFileManager(this)
        jsonFileManager.initializeFileManager()
        this.logger.info("jsonFileManager has been initialized successfully!")

        livesManager = LivesManager(this)
        this.logger.info("livesManager has been initialized successfully!")
        bingoUtil = BingoUtil(this,jsonFileManager)
        playTimeManager = PlayTimeManager(this, jsonFileManager, livesManager)
        eventsManager = EventsManager(this,jsonFileManager,livesManager)
        this.logger.info("playTimeManager has been initialized successfully!")
        sessionManager = SessionManager(this, jsonFileManager, playTimeManager,eventsManager)
        this.logger.info("sessionManager has been initialized successfully!")
        playerListener = PlayerListener(this, jsonFileManager, livesManager, playTimeManager, sessionManager, eventsManager)
        this.logger.info("playerListener has been initialized successfully!")
        bingoGuiListener = BingoGuiListener()
        portalRestrictionListener = PortalRestrictionListener(this)
        Bukkit.getPluginManager().registerEvents(playerListener, this)
        Bukkit.getPluginManager().registerEvents(bingoGuiListener, this)
        Bukkit.getPluginManager().registerEvents(portalRestrictionListener, this)
        this.logger.info("all listeners has been initialized successfully!")

        sessionManager.startSession()

        Bukkit.getScheduler().runTaskTimer(this, Runnable {
            playerListener.tickCheck()
        }, 0L, 20L)

        this.logger.info("session started successfully!")
        this.logger.info(this.name + " has been enabled and initialized successfully!")
    }

    override fun onDisable() {
        playerListener.scoreboard.close();
        if (sessionManager.sessionStarted) {
            sessionManager.pauseSession()
        }
        CommandAPI.onDisable()

    }

    fun registerCommands() {
        registerLivesCommand()
        registerSessionCommand()
        registerPlayerCommand()
        registerDayCommand()
        registerBingoCommand()
        registerHarshLivesCommand()
    }

    fun registerHarshLivesCommand(){
        CommandAPICommand("harshlives")
            .withAliases("harshlife")
            .withPermission(CommandPermission.NONE)
            .executes(CommandExecutor {sender, args ->
                sender.sendMessage(Component.text("======= ")
                    .append(Component.text("HarshLives").color(NamedTextColor.RED))
                    .append(Component.text(" ======")))
                sender.sendMessage(Component.text("   ❤Lives❤   ").color(NamedTextColor.RED).clickEvent(ClickEvent.runCommand("/lives me")))
                sender.sendMessage(Component.text("   ☻Player☻   ").color(NamedTextColor.GOLD).clickEvent(ClickEvent.runCommand("/player")))
                sender.sendMessage(Component.text("   ☹Players☹   ").color(NamedTextColor.AQUA).clickEvent(ClickEvent.runCommand("/lives list")))


            })
            .register()
    }

    fun registerLivesCommand() {
        val offlinePlayersArgument = StringArgument("target").replaceSuggestions(
            ArgumentSuggestions.strings { _ ->
                val names = ArrayList<String>()
                for (offlinePlayer in server.offlinePlayers) {
                    val name = offlinePlayer.name
                    if (name != null) names.add(name)
                }
                names.toArray(arrayOfNulls<String>(names.size))
            }
        )

        CommandAPICommand("lives")
            .withAliases("live","life")
            .withArguments(MultiLiteralArgument("action", "set", "add", "reduce"))
            .withArguments(offlinePlayersArgument)
            .withArguments(IntegerArgument("amount"))
            .withPermission(CommandPermission.OP)
            .executes(CommandExecutor { sender, args ->
                val action = args["action"] as String
                val target = args["target"] as String
                val amount = args["amount"] as Int

                when (action) {
                    "set" -> {
                        livesManager.getLives(target)
                        livesManager.setLives(target, amount)
                        sender.sendMessage(
                            Component.text("$target lives has been set to $amount").color(
                                TextColor.color(NamedTextColor.YELLOW)
                            )
                        )

                    }

                    "add" -> {
                        livesManager.increaseLives(target, amount)
                        sender.sendMessage(
                            Component.text("$target lives has been increased by $amount").color(
                                TextColor.color(NamedTextColor.GREEN)
                            )
                        )

                    }

                    "reduce" -> {
                        livesManager.decreaseLives(target, amount)
                        sender.sendMessage(
                            Component.text("$target lives has been decreased by $amount").color(
                                TextColor.color(NamedTextColor.RED)
                            )
                        )

                    }

                }
            })
            .register()
        CommandAPICommand("lives")
            .withAliases("live","life")
            .withArguments(MultiLiteralArgument("action", "reset", "get", "status"))
            .withArguments(offlinePlayersArgument)
            .withPermission(CommandPermission.OP)
            .executes(CommandExecutor { sender, args ->
                val action = args["action"] as String
                val target = args["target"] as String

                when (action) {
                    "reset" -> {
                        livesManager.resetLives(target)
                        sender.sendMessage(
                            Component.text("$target lives has been reset to default").color(
                                TextColor.color(NamedTextColor.GOLD)
                            )
                        )

                    }

                    "get" -> {
                        sender.sendMessage(
                            Component.text("$target has ${livesManager.getLives(target)} lives").color(
                                TextColor.color(NamedTextColor.GRAY)
                            )
                        )

                    }
                }
            })
            .register()
        CommandAPICommand("lives")
            .withAliases("live","life")
            .withArguments(MultiLiteralArgument("action","me","list"))
            .withPermission(CommandPermission.NONE)
            .executes(CommandExecutor { sender, args ->
                val action = args["action"] as String
                when (action) {

                    "me" -> {
                        var color: NamedTextColor = NamedTextColor.GRAY
                        color = when (livesManager.getLives(sender.name)) {
                            5 -> NamedTextColor.DARK_GREEN
                            4 -> NamedTextColor.GREEN
                            3 -> NamedTextColor.GREEN
                            2 -> NamedTextColor.YELLOW
                            1 -> NamedTextColor.RED
                            0 -> NamedTextColor.GRAY

                            else -> NamedTextColor.LIGHT_PURPLE
                        }

                        sender.sendMessage(
                            Component.text("${sender.name} has ${livesManager.getLives(sender.name.toString())}")
                                .color(color)
                        )
                    }
                    "list" -> {
                        for (player in Bukkit.getOfflinePlayers()) {
                            var color: NamedTextColor = NamedTextColor.GRAY
                            color = when (livesManager.getLives(player.name as String)) {
                                5 -> NamedTextColor.DARK_GREEN
                                4 -> NamedTextColor.GREEN
                                3 -> NamedTextColor.GREEN
                                2 -> NamedTextColor.YELLOW
                                1 -> NamedTextColor.RED
                                0 -> NamedTextColor.GRAY

                                else -> NamedTextColor.LIGHT_PURPLE
                            }

                            sender.sendMessage(
                                Component.text("${player.name} has ${livesManager.getLives(player.name.toString())}")
                                    .color(color)
                            )
                        }
                    }
                }
            })
            .register()


    }

    fun registerSessionCommand() {
        CommandAPICommand("session")
            .withAliases("sessions")
            .withArguments(MultiLiteralArgument("action", "start", "pause", "end"))
            .withPermission(CommandPermission.OP)
            .executes(CommandExecutor { sender, args ->
                val action = args["action"] as String

                when (action) {
                    "start" -> {
                        if (sessionManager.sessionStarted) {
                            sender.sendMessage("§c§lSession is already running!")
                        } else {
                            sessionManager.startSession()
                            sender.sendMessage("§a§lSession started! §r§eDay §f${sessionManager.currentDay} §ehas begun.")
                        }
                    }

                    "pause" -> {
                        if (!sessionManager.sessionStarted) {
                            sender.sendMessage("§c§lNo session is currently running.")
                        } else {
                            sessionManager.pauseSession()
                            sender.sendMessage("§e§lSession paused. §r§fProgress has been saved.")
                        }
                    }

                    "end" -> {
                        if (!sessionManager.sessionStarted) {
                            sender.sendMessage("§c§lNo session is currently running.")
                        } else {
                            sessionManager.endSession()
//                            sender.sendMessage("§c§lSession ended. §r§fServer will shut down in 10 seconds.")
                        }
                    }
                }
            })
            .register()
        CommandAPICommand("session")
            .withAliases("sessions")
            .withArguments(MultiLiteralArgument("action","status"))
            .withPermission(CommandPermission.NONE)
            .executes(CommandExecutor { sender, args ->
                val action = args["action"] as String

                when (action) {
                    "status" -> {
                        val now = currentTimeMillis()
                        val elapsedMs = now - sessionManager.sessionStartTime
                        val elapsedMinutes = (elapsedMs / 1000 / 60).toInt()
                        val elapsedSeconds = (elapsedMs / 1000 % 60).toInt()
                        val remainingMs = sessionManager.sessionEndTime - now
                        val remainingMinutes = (remainingMs / 1000 / 60).toInt()
                        val remainingSeconds = (remainingMs / 1000 % 60).toInt()
                        val timeFormat = java.text.SimpleDateFormat("HH:mm:ss")

                        sender.sendMessage("§6§l======= Session Status =======")
                        sender.sendMessage("§eDay:         §f${sessionManager.currentDay}")
                        sender.sendMessage("§eRunning for: §f${elapsedMinutes}m ${elapsedSeconds}s")
                        sender.sendMessage("§eCloses in:   §f${remainingMinutes}m ${remainingSeconds}s")
                        sender.sendMessage("§eStarted at:  §f${timeFormat.format(java.util.Date(sessionManager.sessionStartTime))}")
                        sender.sendMessage("§eEnds at:     §f${timeFormat.format(java.util.Date(sessionManager.sessionEndTime))}")
                        sender.sendMessage("§eOnline:      §f${Bukkit.getOnlinePlayers().size} players")
                        sender.sendMessage("§6§l==============================")

                    }
                }
            })
            .register()
        CommandAPICommand("session")
            .withAliases("sessions")
            .withPermission(CommandPermission.NONE)
            .executes(CommandExecutor { sender, args ->

                val now = currentTimeMillis()
                val elapsedMs = now - sessionManager.sessionStartTime
                val elapsedMinutes = (elapsedMs / 1000 / 60).toInt()
                val elapsedSeconds = (elapsedMs / 1000 % 60).toInt()
                val remainingMs = sessionManager.sessionEndTime - now
                val remainingMinutes = (remainingMs / 1000 / 60).toInt()
                val remainingSeconds = (remainingMs / 1000 % 60).toInt()
                val timeFormat = java.text.SimpleDateFormat("HH:mm:ss")

                sender.sendMessage("§6§l======= Session Status =======")
                sender.sendMessage("§eDay:         §f${sessionManager.currentDay}")
                sender.sendMessage("§eRunning for: §f${elapsedMinutes}m ${elapsedSeconds}s")
                sender.sendMessage("§eCloses in:   §f${remainingMinutes}m ${remainingSeconds}s")
                sender.sendMessage("§eStarted at:  §f${timeFormat.format(java.util.Date(sessionManager.sessionStartTime))}")
                sender.sendMessage("§eEnds at:     §f${timeFormat.format(java.util.Date(sessionManager.sessionEndTime))}")
                sender.sendMessage("§eOnline:      §f${Bukkit.getOnlinePlayers().size} players")
                sender.sendMessage("§6§l==============================")

            })
            .register()
        CommandAPICommand("session")
            .withAliases("sessions")
            .withArguments(MultiLiteralArgument("action", "set"))
            .withArguments(IntegerArgument("day"))
            .withPermission(CommandPermission.OP)
            .executes(CommandExecutor { sender, args ->
                val action = args["action"] as String
                val day = args["day"] as Int

                when (action) {
                    "set" -> {
                        if (sessionManager.sessionStarted){
                            sender.sendMessage(Component.text("Session is already started pause before editing").color(
                                TextColor.color(NamedTextColor.RED)
                            ))
                            return@CommandExecutor
                        }
                        sessionManager.setSession(day)
                        sender.sendMessage(
                            Component.text("session day has been set to $day").color(
                                TextColor.color(NamedTextColor.LIGHT_PURPLE)
                            )
                        )

                    }
                }
            })
            .register()
        CommandAPICommand("harshlives")
            .withAliases("harshlife")
            .withArguments(MultiLiteralArgument("action", "edit"))
            .withArguments(BooleanArgument("kickDeadPlayers"))
            .withPermission(CommandPermission.OP)
            .executes(CommandExecutor { sender, args ->
                val action = args["action"] as String
                val check = args["kickDeadPlayers"] as Boolean
                when (action) {
                    "edit" -> {
                        jsonFileManager.editSettings(check)
                        sender.sendMessage(
                            Component.text("kicking dead players has been set to ${jsonFileManager.readSettings().kickDeadPlayers}").color(
                                TextColor.color(NamedTextColor.LIGHT_PURPLE)
                            )
                        )
                    }
                }
            })
            .register()
        CommandAPICommand("harshlives")
            .withAliases("harshlife")
            .withArguments(MultiLiteralArgument("action", "reset","confirm"))
            .withPermission(CommandPermission.OP)
            .executes(CommandExecutor { sender, args ->
                val action = args["action"] as String
                val check = args["kickDeadPlayers"] as Boolean
                when (action) {
                    "rest" -> {
                        sender.sendMessage(
                            Component.text("are you sure?").color(
                                TextColor.color(NamedTextColor.LIGHT_PURPLE)
                            ).clickEvent(ClickEvent.runCommand("harshlives confirm"))
                        )
                    }
                    "confirm" -> {
                        jsonFileManager.resetConfigFiles()
                        Bukkit.getServer().restart()
                    }
                }
            })
            .register()
    }

    fun registerPlayerCommand() {
        val offlinePlayersArgument = StringArgument("target").replaceSuggestions(
            ArgumentSuggestions.strings { _ ->
                val names = ArrayList<String>()
                for (offlinePlayer in server.offlinePlayers) {
                    val name = offlinePlayer.name
                    if (name != null) names.add(name)
                }
                names.toArray(arrayOfNulls<String>(names.size))
            }
        )

        CommandAPICommand("player")
            .withArguments(offlinePlayersArgument)
            .withArguments(MultiLiteralArgument("action", "status"))
            .withPermission(CommandPermission.OP)
            .executes(CommandExecutor { sender, args ->
                val action = args["action"] as String

                when (action) {
                    "status" -> {
                        val player: String = args[0] as String
                        playTimeManager.playerQuit(player)
                        val playerFile = jsonFileManager.getOrAddPlayer(player)
                        val elapsedSeconds = playerFile.timeInSession - 10800L
                        val elapsedMs = elapsedSeconds * 1000L
                        val timeFormat = java.text.SimpleDateFormat("HH:mm:ss")

                        sender.sendMessage("§6§l======= $player Status =======")
                        sender.sendMessage("§eLast Joined :§f${playerFile.lastJoinedDay} Day")
                        sender.sendMessage("§eLives       :§f${playerFile.lives}")
                        sender.sendMessage("§ePlaying for :§f${timeFormat.format(java.util.Date(elapsedMs))}")
                        sender.sendMessage("§eOnline      :§f${Bukkit.getPlayer(player) is Player}")
                        sender.sendMessage("§eBoogyeman   :§f${playerFile.boogyeman}")
                        sender.sendMessage("§6§l==============================")

                    }
                }
            })
            .register()
        CommandAPICommand("player")
            .withPermission(CommandPermission.NONE)
            .executes(CommandExecutor { sender, args ->

                val player: String = sender.name
                playTimeManager.playerQuit(player)
                val playerFile = jsonFileManager.getOrAddPlayer(player)
                val elapsedSeconds = playerFile.timeInSession - 10800L
                val elapsedMs = elapsedSeconds * 1000L
                val timeFormat = java.text.SimpleDateFormat("HH:mm:ss")

                sender.sendMessage("§6§l======= $player Status =======")
                sender.sendMessage("§eLast Joined :§f${playerFile.lastJoinedDay} Day")
                sender.sendMessage("§eLives       :§f${playerFile.lives}")
                sender.sendMessage("§ePlaying for :§f${timeFormat.format(java.util.Date(elapsedMs))}")
                sender.sendMessage("§eOnline      :§f${Bukkit.getPlayer(player) is Player}")
                sender.sendMessage("§eBoogyeman   :§f${playerFile.boogyeman}")
                sender.sendMessage("§6§l==============================")

            })
            .register()
        CommandAPICommand("player")
            .withArguments(offlinePlayersArgument)
            .withArguments(MultiLiteralArgument("action", "lives", "lastjoinedday","rewardStage"))
            .withArguments(MultiLiteralArgument("value", "set", "add", "reduce"))
            .withArguments(IntegerArgument("amount"))
            .withPermission(CommandPermission.OP)
            .executes(CommandExecutor { sender, args ->
                val action = args["action"] as String
                val value = args["value"] as String
                val target = args["target"] as String
                val amount = args["amount"] as Int

                when (action) {
                    "lives" -> {
                        when (value) {
                            "set" -> {
                                livesManager.setLives(target, amount)
                                sender.sendMessage(
                                    Component.text("$target lives has been set to $amount").color(
                                        TextColor.color(NamedTextColor.YELLOW)
                                    )
                                )

                            }

                            "add" -> {
                                livesManager.increaseLives(target, amount)
                                sender.sendMessage(
                                    Component.text("$target lives has been increased by $amount").color(
                                        TextColor.color(NamedTextColor.GREEN)
                                    )
                                )

                            }

                            "reduce" -> {
                                livesManager.decreaseLives(target, amount)
                                sender.sendMessage(
                                    Component.text("$target lives has been decreased by $amount").color(
                                        TextColor.color(NamedTextColor.RED)
                                    )
                                )

                            }

                        }
                    }

                    "lastjoinedday" -> {
                        when (value) {
                            "set" -> {
                                jsonFileManager.editPlayer(target, "lastJoinedDay", amount)
                                sender.sendMessage(
                                    Component.text("$target lastjoinedday has been set to $amount").color(
                                        TextColor.color(NamedTextColor.YELLOW)
                                    )
                                )

                            }

                            "add" -> {
                                jsonFileManager.editPlayer(
                                    target,
                                    "lastJoinedDay",
                                    jsonFileManager.getOrAddPlayer(target).lastJoinedDay + amount
                                )
                                sender.sendMessage(
                                    Component.text("$target lastjoinedday has been increased by $amount").color(
                                        TextColor.color(NamedTextColor.GREEN)
                                    )
                                )

                            }

                            "reduce" -> {
                                jsonFileManager.editPlayer(
                                    target,
                                    "lastJoinedDay",
                                    jsonFileManager.getOrAddPlayer(target).lastJoinedDay - amount
                                )
                                sender.sendMessage(
                                    Component.text("$target lastjoinedday has been decreased by $amount").color(
                                        TextColor.color(NamedTextColor.RED)
                                    )
                                )

                            }

                        }

                    }
                    "rewardStage" -> {
                        when (value) {
                            "set" -> {
                                jsonFileManager.editPlayer(target, "rewardStage", amount)
                                sender.sendMessage(
                                    Component.text("$target rewardStage has been set to $amount").color(
                                        TextColor.color(NamedTextColor.YELLOW)
                                    )
                                )

                            }

                            "add" -> {
                                jsonFileManager.editPlayer(
                                    target,
                                    "rewardStage",
                                    jsonFileManager.getOrAddPlayer(target).rewardStage + amount
                                )
                                sender.sendMessage(
                                    Component.text("$target rewardStage has been increased by $amount").color(
                                        TextColor.color(NamedTextColor.GREEN)
                                    )
                                )

                            }

                            "reduce" -> {
                                jsonFileManager.editPlayer(
                                    target,
                                    "rewardStage",
                                    jsonFileManager.getOrAddPlayer(target).rewardStage - amount
                                )
                                sender.sendMessage(
                                    Component.text("$target rewardStage has been decreased by $amount").color(
                                        TextColor.color(NamedTextColor.RED)
                                    )
                                )

                            }

                        }


                    }
                }
            })
            .register()
        CommandAPICommand("player")
            .withArguments(offlinePlayersArgument)
            .withArguments(MultiLiteralArgument("action", "playtime"))
            .withArguments(MultiLiteralArgument("value", "set", "add", "reduce"))
            .withArguments(LongArgument("time"))
            .withArguments(MultiLiteralArgument("format", "s", "m", "h"))
            .withPermission(CommandPermission.OP)
            .executes(CommandExecutor { sender, args ->
                val action = args["action"] as String
                val value = args["value"] as String
                val target = args["target"] as String
                val time = args["time"] as Long
                val format = args["format"] as String

                when (action) {
                    "playtime" -> {
                        when (value) {
                            "set" -> {
                                playTimeManager.playerQuit(target)
                                playTimeManager.playerEdit(target, "set", time, format)
                            }

                            "add" -> {
                                playTimeManager.playerQuit(target)
                                playTimeManager.playerEdit(target, "add", time, format)
                            }

                            "reduce" -> {
                                playTimeManager.playerQuit(target)
                                playTimeManager.playerEdit(target, "reduce", time, format)
                            }
                        }
                    }
                }
            })
            .register()
        CommandAPICommand("player")
            .withArguments(offlinePlayersArgument)
            .withArguments(MultiLiteralArgument("action", "boogyeman"))
            .withArguments(MultiLiteralArgument("value", "set"))
            .withArguments(BooleanArgument("check"))
            .withPermission(CommandPermission.OP)
            .executes(CommandExecutor { sender, args ->
                val action = args["action"] as String
                val value = args["value"] as String
                val target = args["target"] as String
                val check = args["check"] as Boolean
                when (action) {
                    "boogyeman" -> {
                        when (value) {
                            "set" -> {
                                jsonFileManager.editPlayer(target, "boogyeman", check)
                                sender.sendMessage("$target boogye status has been set to $check ")
                            }
                        }
                    }
                }
            })
            .register()
        CommandAPICommand("player")
            .withArguments(offlinePlayersArgument)
            .withArguments(MultiLiteralArgument("action", "boogye"))
            .withArguments(MultiLiteralArgument("value", "get"))
            .withPermission(CommandPermission.OP)
            .executes(CommandExecutor { sender, args ->
                val action = args["action"] as String
                val value = args["value"] as String
                val target = args["target"] as String
                when (action) {
                    "boogye" -> {
                        when (value) {
                            "get" -> {
                                sender.sendMessage("$target boogye status is ${jsonFileManager.getOrAddPlayer(target).boogyeman} ")
                            }

                        }
                    }
                }
            })
            .register()

    }

    fun registerDayCommand() {
        CommandAPICommand("day")
            .withArguments(MultiLiteralArgument("action", "info"))
            .withArguments(IntegerArgument("day"))
            .withPermission(CommandPermission.NONE)
            .executes(CommandExecutor { sender, args ->
                val action = args["action"] as String
                val day = args["day"] as Int
                val dayData = jsonFileManager.getOrAddDay(day)
                val time: Int = dayData.sessionDuration
                when(action){
                    "info" -> {
                        sender.sendMessage("§6§l======= Day $day Information =======")
                        sender.sendMessage("§eDuration      :§f${FormatUtils.formatClock(time)}")
                        sender.sendMessage("§eDifficulty    :§f${dayData.dayDifficulty}")
                        sender.sendMessage("§eBorder Size   :§f${dayData.borderSize}")
                        sender.sendMessage("§eTitle         :§f${dayData.title}")
                        sender.sendMessage("§eEvent         :§f${dayData.event}")
                        sender.sendMessage("§6§l==============================")
                    }
                }
            })
            .register()
        CommandAPICommand("day")
            .withPermission(CommandPermission.NONE)
            .executes(CommandExecutor { sender, args ->
                val dayData = jsonFileManager.getOrAddDay(sessionManager.currentDay)
                val time: Int = dayData.sessionDuration
                sender.sendMessage("§6§l======= Day ${sessionManager.currentDay} Information =======")
                sender.sendMessage("§eDuration      :§f${FormatUtils.formatClock(time)}")
                sender.sendMessage("§eDifficulty    :§f${dayData.dayDifficulty}")
                sender.sendMessage("§eBorder Size   :§f${dayData.borderSize}")
                sender.sendMessage("§eTitle         :§f${dayData.title}")
                sender.sendMessage("§eEvent         :§f${dayData.event}")
                sender.sendMessage("§6§l==============================")

            })
            .register()
        CommandAPICommand("day")
            .withArguments(MultiLiteralArgument("action", "info"))
            .withPermission(CommandPermission.OP)
            .executes(CommandExecutor { sender, args ->
                val action = args["action"] as String
                val day = sessionManager.currentDay
                val dayData = jsonFileManager.getOrAddDay(day)
                val time: Int = dayData.sessionDuration
                when(action){
                    "info" -> {
                        sender.sendMessage("§6§l======= Day $day Information =======")
                        sender.sendMessage("§eDuration      :§f${FormatUtils.formatClock(time)}")
                        sender.sendMessage("§eDifficulty    :§f${dayData.dayDifficulty}")
                        sender.sendMessage("§eBorder Size   :§f${dayData.borderSize}")
                        sender.sendMessage("§eTitle         :§f${dayData.title}")
                        sender.sendMessage("§eEvent         :§f${dayData.event}")
                        sender.sendMessage("§6§l==============================")
                    }
                }
            })
            .register()
        CommandAPICommand("day")
            .withArguments(MultiLiteralArgument("action", "edit"))
            .withArguments(IntegerArgument("day"))
            .withArguments(MultiLiteralArgument("value", "sessionDuration","borderSize"))
            .withArguments(IntegerArgument("amount"))
            .withPermission(CommandPermission.OP)
            .executes(CommandExecutor { sender, args ->
                val action = args["action"] as String
                val value = args["value"] as String
                val day = args["day"] as Int
                val amount = args["amount"] as Int
                when(action){
                    "edit" -> {
                        if (sessionManager.sessionStarted && day == sessionManager.currentDay){
                            sender.sendMessage(Component.text("Session is already started pause before editing").color(
                                TextColor.color(NamedTextColor.RED)
                            ))
                            return@CommandExecutor
                        }

                        when (value){
                            "sessionDuration" -> {
                                jsonFileManager.editDay(day,"sessionDuration",amount)
                            }
                            "dayDifficulty" -> {
                                jsonFileManager.editDay(day,"dayDifficulty",amount)
                            }
                            "borderSize" -> {
                                jsonFileManager.editDay(day,"borderSize",amount)
                            }
                        }
                    }
                }
            })
            .register()
        CommandAPICommand("day")
            .withArguments(MultiLiteralArgument("action", "edit"))
            .withArguments(IntegerArgument("day"))
            .withArguments(MultiLiteralArgument("value", "dayDifficulty"))
            .withArguments(MultiLiteralArgument("difficulty", "PEACEFUL","EASY","NORMAL","HARD"))
            .withPermission(CommandPermission.OP)
            .executes(CommandExecutor { sender, args ->
                val action = args["action"] as String
                val value = args["value"] as String
                val day = args["day"] as Int
                val difficulty =when (args["difficulty"] as String){
                    "PEACEFUL" -> Difficulty.PEACEFUL
                    "EASY" -> Difficulty.EASY
                    "NORMAL" -> Difficulty.NORMAL
                    "HARD" -> Difficulty.HARD
                    else -> Difficulty.EASY
                }
                when(action){
                    "edit" -> {
                        if (sessionManager.sessionStarted && day == sessionManager.currentDay){
                            sender.sendMessage(Component.text("Session is already started pause before editing").color(
                                TextColor.color(NamedTextColor.RED)
                            ))
                            return@CommandExecutor
                        }

                        when (value){
                            "dayDifficulty" -> {
                                jsonFileManager.editDay(day,"dayDifficulty",difficulty)
                            }
                        }
                    }
                }
            })
            .register()
        CommandAPICommand("day")
            .withArguments(MultiLiteralArgument("action", "edit"))
            .withArguments(IntegerArgument("day"))
            .withArguments(MultiLiteralArgument("value", "event"))
            .withArguments(MultiLiteralArgument("event", "NoFighting","NetherOpen","EndOpen","UHC","EndClosing","BoogyeHunts","SuddenDeath"))
            .withPermission(CommandPermission.OP)
            .executes(CommandExecutor { sender, args ->
                val action = args["action"] as String
                val value = args["value"] as String
                val day = args["day"] as Int
                val event = args["event"] as String
                when(action){
                    "edit" -> {
                        if (sessionManager.sessionStarted && day == sessionManager.currentDay){
                            sender.sendMessage(Component.text("Session is already started pause before editing").color(
                                TextColor.color(NamedTextColor.RED)
                            ))
                            return@CommandExecutor
                        }

                        when (value){
                            "event" -> {
                                val pastValue = jsonFileManager.getOrAddDay(day).event
                                jsonFileManager.editDay(day,"event",event)
                                sender.sendMessage(Component.text("Day $day $value changed $pastValue from to ${jsonFileManager.getOrAddDay(day).event}"))
                            }
                        }
                    }
                }
            })
            .register()

        CommandAPICommand("day")
            .withArguments(MultiLiteralArgument("action", "edit"))
            .withArguments(MultiLiteralArgument("value", "sessionDuration","borderSize"))
            .withArguments(IntegerArgument("amount"))
            .withPermission(CommandPermission.OP)
            .executes(CommandExecutor { sender, args ->
                val action = args["action"] as String
                val value = args["value"] as String
                val day = sessionManager.currentDay
                val amount = args["amount"] as Int
                when(action){
                    "edit" -> {
                        if (sessionManager.sessionStarted){
                            sender.sendMessage(Component.text("Session is already started pause before editing").color(
                                TextColor.color(NamedTextColor.RED)
                            ))
                            return@CommandExecutor
                        }

                        when (value){
                            "sessionDuration" -> {
                                jsonFileManager.editDay(day,"sessionDuration",amount)
                            }
                            "dayDifficulty" -> {
                                jsonFileManager.editDay(day,"dayDifficulty",amount)
                            }
                            "borderSize" -> {
                                jsonFileManager.editDay(day,"borderSize",amount)
                            }
                        }
                    }
                }
            })
            .register()
        CommandAPICommand("day")
            .withArguments(MultiLiteralArgument("action", "edit"))
            .withArguments(MultiLiteralArgument("value", "dayDifficulty"))
            .withArguments(MultiLiteralArgument("difficulty", "PEACEFUL","EASY","NORMAL","HARD"))
            .withPermission(CommandPermission.OP)
            .executes(CommandExecutor { sender, args ->
                val action = args["action"] as String
                val value = args["value"] as String
                val day = sessionManager.currentDay
                val difficulty =when (args["difficulty"] as String){
                    "PEACEFUL" -> Difficulty.PEACEFUL
                    "EASY" -> Difficulty.EASY
                    "NORMAL" -> Difficulty.NORMAL
                    "HARD" -> Difficulty.HARD
                    else -> Difficulty.EASY
                }
                when(action){
                    "edit" -> {
                        if (sessionManager.sessionStarted){
                            sender.sendMessage(Component.text("Session is already started pause before editing").color(
                                TextColor.color(NamedTextColor.RED)
                            ))
                            return@CommandExecutor
                        }

                        when (value){
                            "dayDifficulty" -> {
                                jsonFileManager.editDay(day,"dayDifficulty",difficulty)
                            }
                        }
                    }
                }
            })
            .register()
        CommandAPICommand("day")
            .withArguments(MultiLiteralArgument("action", "edit"))
            .withArguments(MultiLiteralArgument("value", "event"))
            .withArguments(MultiLiteralArgument("event", "NoFighting","NetherOpen","Bingo","UHC","EndClosing","BoogyeHunts","SuddenDeath"))
            .withPermission(CommandPermission.OP)
            .executes(CommandExecutor { sender, args ->
                val action = args["action"] as String
                val value = args["value"] as String
                val day = sessionManager.currentDay
                val event = args["event"] as String
                when(action){
                    "edit" -> {
                        if (sessionManager.sessionStarted){
                            sender.sendMessage(Component.text("Session is already started pause before editing").color(
                                TextColor.color(NamedTextColor.RED)
                            ))
                            return@CommandExecutor
                        }

                        when (value){
                            "event" -> {
                                val pastValue = jsonFileManager.getOrAddDay(day).event
                                jsonFileManager.editDay(day,"event",event)
                                sender.sendMessage(Component.text("Day $day $value changed $pastValue from to ${jsonFileManager.getOrAddDay(day).event}"))
                            }
                        }
                    }
                }
            })
            .register()

    }

    fun registerDaysCommand(){

    }

    fun registerBingoCommand(){
        CommandAPICommand("bingo")
            .withPermission(CommandPermission.NONE)
            .executes(CommandExecutor { sender, _ ->
                if (sender !is Player) {
                    sender.sendMessage("§cOnly players can use this command.")
                    return@CommandExecutor
                }
//                BingoDialogUtil.showBingoDialog(sender)
                if (bingoUtil.currentBoard == BingoBoard(emptyList())){
                    sender.sendMessage("§cBingo has not started.")
                    return@CommandExecutor
                }
                bingoUtil.showBingoGUI(sender)
            })
            .register()
    }
}