package com.safi.harshLivesS2.listener

import com.safi.harshLivesS2.HarshLivesS2
import com.safi.harshLivesS2.data.BingoBoard
import com.safi.harshLivesS2.manager.JsonFileManager
import com.safi.harshLivesS2.manager.LivesManager
import com.safi.harshLivesS2.manager.PlayTimeManager
import com.safi.harshLivesS2.manager.SessionManager
import com.safi.harshLivesS2.manager.EventsManager
import com.safi.harshLivesS2.util.AudioUtil
import com.safi.harshLivesS2.util.LocatorBarUtil
import com.safi.harshLivesS2.util.RandomTpUtil
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.TextDecoration
import net.kyori.adventure.title.Title
import net.megavex.scoreboardlibrary.api.ScoreboardLibrary
import net.megavex.scoreboardlibrary.api.exception.NoPacketAdapterAvailableException
import net.megavex.scoreboardlibrary.api.noop.NoopScoreboardLibrary
import org.bukkit.Bukkit
import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.Sound
import org.bukkit.World
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.block.Action
import org.bukkit.event.entity.EntityDamageByEntityEvent
import org.bukkit.event.entity.EntityDamageEvent
import org.bukkit.event.entity.EntityExplodeEvent
import org.bukkit.event.entity.PlayerDeathEvent
import org.bukkit.event.player.PlayerAdvancementDoneEvent
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.event.player.PlayerJoinEvent
import org.bukkit.event.player.PlayerQuitEvent
import java.time.Duration
import java.util.UUID
import kotlin.math.absoluteValue

class PlayerListener(
    private val plugin: HarshLivesS2,
    private val jsonFileManager: JsonFileManager,
    private val livesManager: LivesManager,
    private val playTimeManager: PlayTimeManager,
    private val sessionManager: SessionManager,
    private val eventsManager: EventsManager,

): Listener {
    var scoreboard: ScoreboardLibrary

    init {
        try {
            scoreboard = ScoreboardLibrary.loadScoreboardLibrary(plugin)
        } catch (e: NoPacketAdapterAvailableException) {
            scoreboard = NoopScoreboardLibrary()
        }

    }

    @EventHandler
    fun onPlayerJoin(event: PlayerJoinEvent){
        val player = event.player
        val session = jsonFileManager.getSession()
        val day = jsonFileManager.getOrAddDay(session.currentDay)
        val times = Title.Times.times(
            Duration.ofMillis(0),    // Fade In
            Duration.ofSeconds(7),   // Stay
            Duration.ofMillis(1000)  // Fade Out
        )
        val world = player.world
        val playerLocation = player.location
        if (world.environment == World.Environment.NORMAL) {
            val radius = world.worldBorder.size / 2
            val clampedX = playerLocation.x.coerceIn(-radius, radius)
            val clampedZ = playerLocation.z.coerceIn(-radius, radius)
            if (clampedX != playerLocation.x || clampedZ != playerLocation.z) {
                val highestY = world.getHighestBlockAt(clampedX.toInt(), clampedZ.toInt())
                val safeLocation = Location(player.world, clampedX, highestY.y + 1.1, clampedZ)
                player.teleport(safeLocation)
            }
        }
        if (sessionManager.sessionStarted){
            var lastJoinedDay: Int = jsonFileManager.getOrAddPlayer(player.name).lastJoinedDay
            if (lastJoinedDay != day.dayNumber ) {
//                if (plugin.bingoUtil.currentBoard != BingoBoard(emptyList())) {
//                    Bukkit.getServer().advancementIterator().forEach { advancement ->
//                        val progress = player.getAdvancementProgress(advancement)
//                        progress.awardedCriteria.forEach { criteria ->
//                            progress.revokeCriteria(criteria)
//                        }
//                    }
//                }
            }
            playTimeManager.playerJoined(player.name)
            val title = Title.title(Component.text("Day ${session.currentDay}"), Component.text(day.title).color(NamedTextColor.YELLOW), times)
            player.showTitle(title)
            if (plugin.closedNether){
                RandomTpUtil.tpRandomlyFromNether(day.borderSize)

            }
            if (plugin.closedEnd){
                RandomTpUtil.tpRandomlyFromEnd(day.borderSize)
            }
//            if(day.event == "Bingo"){
//                Bukkit.getServer().advancementIterator().forEach { advancement ->
//                    val progress = player.getAdvancementProgress(advancement)
//                    progress.awardedCriteria.forEach { criteria ->
//                        progress.revokeCriteria(criteria)
//                    }
//                }
//            }

        }else{
            val title = Title.title(Component.text("Day ${session.currentDay}"), Component.text("Session did not start yet!").color(NamedTextColor.YELLOW), times)
            player.showTitle(title)

        }

        val sidebar = scoreboard.createSidebar()
        sidebar.title(Component.text("HarshLives S2").color(NamedTextColor.GOLD))
        sidebar.line(0,Component.empty())
        sidebar.line(3,Component.empty())
        sidebar.line(4,Component.text("Playtime/Required:").color(NamedTextColor.AQUA))
        sidebar.line(6,Component.empty())
        sidebar.line(7,Component.text("Session Ends In:").color(NamedTextColor.GOLD))
        sidebar.line(9,Component.empty())
        sidebar.line(10,Component.text("mystmc.net").color(NamedTextColor.GOLD))

        sidebar.addPlayer(player)

        sessionManager.playerSidebars[player.name] = sidebar
        if (!player.hasPlayedBefore()) {
            RandomTpUtil.tpRandomlyInOverworld(day.borderSize,player)
            AudioUtil.playGlobal(Sound.BLOCK_AMETHYST_BLOCK_PLACE)
            AudioUtil.playFor(player,Sound.AMBIENT_CAVE)

        }

        player.sendMessage(Component.text(getWelcomeMessage(day.event)))
        LocatorBarUtil.showLocatorBarForPlayer(player)

        if (day.event == "BoogyeHunts"){
            LocatorBarUtil.showPlayersOnLocatorBar()
            if (player.name == plugin.eventsManager.currentBoogyman){
//                TODO fix
                LocatorBarUtil.showLocatorBarForPlayer(player)
            }else{
                LocatorBarUtil.hideLocatorBarForPlayer(player)
            }
        }else{
            jsonFileManager.editPlayer(player.name,"boogyeman",false)
        }

        event.joinMessage(Component.text(player.name).color(NamedTextColor.GREEN)
            .append(Component.text(" Joined ").color(NamedTextColor.GREEN)))
//        val dialog = Dialog.create { builder ->
//            builder.empty()
//                .base(DialogBase.builder(Component.text("Title")).build())
//                .type(DialogType.notice())
//        }
//        player.showDialog(dialog)

    }
    fun getWelcomeMessage(event: String): String {
        return when (event) {
            "NoFighting" -> """
            ⚔ Day 1 - No Fighting Day
            ━━━━━━━━━━━━━━━━━━━━━━━
            Welcome to Day 1! PVP is disabled today — use this time wisely.
            
            📋 Today's Conditions:
            • Easy Difficulty
            • 10,000 Block Border
            • PVP Disabled
            • Nether & End: Closed
            • Locator Bar: Enabled
            
            💡 Tips:
            • Gather gear and resources
            • Set your spawn with a bed
            • Build alliances — you'll need them!
            
            You have 5 lives. Don't waste them.
        """.trimIndent()

            "NetherOpen" -> """
            🔥 Day 2 - The Nether is Open!
            ━━━━━━━━━━━━━━━━━━━━━━━━━━━━━
            PVP is now ENABLED. Everyone is a threat.
            
            📋 Today's Conditions:
            • Easy Difficulty
            • 9,000 Block Border (Shrinking)
            • PVP Enabled
            • Nether: OPEN until Day 6
            • Locator Bar: Disabled until Day 6
            
            💡 Tips:
            • Head to the Nether and prep for the End
            • Watch your back — alliances are fragile
            • Gear up before tomorrow
        """.trimIndent()

            "EndOpen" -> """
            🐉 Day 3 - The End is Open!
            ━━━━━━━━━━━━━━━━━━━━━━━━━
            Race to the Dragon Egg — it's worth a life!
            
            📋 Today's Conditions:
            • Normal Difficulty
            • 7,500 Block Border
            • All Dimensions Open
            • First Dragon Egg holder gets a BONUS life
            
            💡 Tips:
            • Kill the dragon and grab the egg ASAP
            • Stock up on healing items — UHC is tomorrow
            • Not ready for End fights? Focus on Bingo prep
            
            ⚠️ UHC & Bingo starts tomorrow. Be ready.
        """.trimIndent()

            "UHC" -> """
            💊 Day 4 - UHC & Bingo Day!
            ━━━━━━━━━━━━━━━━━━━━━━━━━━
            Natural regeneration is DISABLED. Every heart counts.
            
            📋 Today's Conditions:
            • Normal Difficulty
            • 6,000 Block Border
            • Natural Regen: DISABLED
            • Bingo Board: Active — use /bingo
            • The End: Still Open
            
            💊 Healing Items:
            Potions · Golden Apples · Totems · Suspicious Stew · Axolotls
            
            💡 Tips:
            • Avoid unnecessary fights — healing is precious
            • Pick overlapping Bingo lines for faster rewards
            • Completing lines earns lives and loot!
        """.trimIndent()

            "EndClosing" -> """
            🛡️ Day 5 - Get Ready!
            ━━━━━━━━━━━━━━━━━━━━
            The calm before the storm. Use today to prepare.
            
            📋 Today's Conditions:
            • Hard Difficulty
            • 3,000 Block Border
            • PVP: Disabled (rest while you can)
            • Natural Regen: Re-enabled
            
            💡 Tips:
            • Gear up with everything you have
            • Surround yourself with people you TRUST
            • Don't let any teammate outgear you
            
            ⚠️ Tomorrow is Boogyeman day. Trust no one.
        """.trimIndent()

            "BoogyeHunts" -> """
            👺👹 Day 6 - Among Us!
            ━━━━━━━━━━━━━━━━━━━
            A Boogyeman is chosen every 30 minutes.
            They MUST get a kill — or lose a life.
            
            📋 Today's Conditions:
            • Hard Difficulty
            • 500 Block Border
            • Boogyeman: Active (has Locator Bar)
            • Locator Bar: Only the Boogyeman can see you
            
            💡 Tips:
            • Stay alert — your allies might be the Boogyeman
            • If you know who it is, your alliances are safe
            • Keep moving. Small border means nowhere to hide.
            
            🎯 There is only ONE Boogyeman at a time.
        """.trimIndent()

            "SuddenDeath" -> """
            ☠️ Day 7 - DEATH MATCH!
            ━━━━━━━━━━━━━━━━━━━━━━
            10 blocks wide. 1 hour. Last one standing wins.
            
            📋 Today's Conditions:
            • Hard Difficulty
            • 10 Block Border — nowhere to run
            • Locator Bar: ENABLED for all
            • Must join in the first 15 minutes
            • Session Duration: 1 Hour
            
            💡 Tips:
            • No more alliances — it's every person for themselves
            • Hide your bed near the center
            • Build traps. Be creative. Be ruthless.
            
            🏆 LAST PERSON STANDING WINS.
            Remember to have fun! — @Safithetomat0
        """.trimIndent()

            else -> "Welcome to the event!"
        }
    }
    @EventHandler
    fun onPlayerQuit(event: PlayerQuitEvent){
        val player = event.player

        if (sessionManager.sessionStarted){
            playTimeManager.playerQuit(player.name)
        }
        event.quitMessage(Component.text(player.name).color(NamedTextColor.RED)
            .append(Component.text(" Left ").color(NamedTextColor.RED)))

    }

//    fun teleportToRandomOverworld(player: Player) {
//        val overworld = Bukkit.getWorlds()[0]
//        val range = jsonFileManager.getOrAddDay(sessionManager.currentDay).borderSize/4
//
//        // Generate random coordinates
//        val x = IntRange(-range, range).random()
//        val z = IntRange(-range, range).random()
//
//        val y = overworld.getHighestBlockAt(x, z).y + 1.1
//
//        val targetLocation = Location(overworld, x - 1.1, y, z - 1.1)
//        player.teleport(targetLocation)
//
//    }
    @EventHandler
    fun onPlayerKill(event: PlayerDeathEvent){

        val player = event.player

        event.deathMessage(Component.text(player.name).color(NamedTextColor.DARK_RED)
            .append(Component.text(" has lost a life.").color(NamedTextColor.DARK_RED)))
        livesManager.decreaseLives(player.name,1)
        if (livesManager.getLives(player.name) == 0){
            val deathLocation: Location = player.location
            player.world.strikeLightningEffect(deathLocation)
        }
        if (livesManager.getLives(player.name) <= 0){
            var drops = event.drops
            val inventory = player.inventory
            AudioUtil.playFor(player,Sound.ENTITY_WITHER_SPAWN)

            var i = 0
            while (i < inventory.size) {
                val item = inventory.getItem(i)
                if (item != null) {
                    drops.add(item)
                }
                i++
            }
            player.inventory.clear()
        }else AudioUtil.playGlobal(Sound.ENTITY_ENDER_DRAGON_GROWL)

        val killer :Player? = event.player.killer

        val isBoogye: Boolean = eventsManager.currentBoogyman == killer!!.name

        if (isBoogye){
            eventsManager.onBoogymanKill(killer.name)
            AudioUtil.playAt(killer.location,Sound.ENTITY_WITCH_AMBIENT)

            val times = Title.Times.times(
                Duration.ofMillis(0),    // Fade In
                Duration.ofSeconds(7),   // Stay
                Duration.ofMillis(1000)  // Fade Out
            )
            val title = Title.title(Component.text("Cured ☄").color(NamedTextColor.GREEN),Component.text("You have succeeded your mission🎯, You are free🪽"),times)

            killer.showTitle(title)
        }
    }
    @EventHandler
    fun onPlayerAdvancement(event: PlayerAdvancementDoneEvent){
        val player = event.player
        if (jsonFileManager.getOrAddDay(sessionManager.currentDay).event == "Bingo"){
            val allCells = plugin.bingoUtil.checkPlayerCompletions(player).cells
            val completedCells = allCells.filter { it.completed }
            val completedCount = completedCells.size
            player.sendActionBar(Component.text("$completedCount ").color(NamedTextColor.AQUA)
                .append(Component.text("/ 25").color(NamedTextColor.GRAY)))
        }
    }
    @EventHandler
    fun onEnderEye(event: PlayerInteractEvent) {
        if (plugin.closedEnd) {
            val action = event.action
            val mainHandItem = event.player.inventory.itemInMainHand
            val offHandItem = event.player.inventory.itemInOffHand
            val enderEye = Material.ENDER_EYE
            if (mainHandItem.type == enderEye || offHandItem.type == enderEye) {
                if (action == Action.RIGHT_CLICK_AIR || action == Action.RIGHT_CLICK_BLOCK) {
                    event.isCancelled = true
                }

            }
        }
    }
    private val holdingSince = mutableMapOf<UUID, Long>()
    private val HOLD_DURATION_MS = 30_000L // 30 seconds

    @EventHandler
    fun onPlayerHit(event: EntityDamageByEntityEvent) {
        val victim = event.entity as? Player ?: return
        val attacker = event.damager as? Player ?: return

        // If victim is holding egg, drop it
        if (victim.inventory.contains(Material.DRAGON_EGG)) {
            val eggStack = victim.inventory.contents.firstOrNull { it?.type == Material.DRAGON_EGG }
            if (eggStack != null) {
                victim.world.dropItemNaturally(victim.location, eggStack.clone())
                victim.inventory.removeItem(eggStack)

                // Stop their timer
                holdingSince.remove(victim.uniqueId)
                victim.sendMessage(Component.text("You were hit and dropped the Dragon Egg!", NamedTextColor.RED))
            }
        }
    }

    fun tickCheck() {
        val now = System.currentTimeMillis()

        for (player in Bukkit.getOnlinePlayers()) {
            var hasEgg = false
            if(player.inventory.itemInMainHand.type == (Material.DRAGON_EGG) || player.inventory.itemInOffHand.type == (Material.DRAGON_EGG)){
                hasEgg = true
            }

            if (hasEgg) {
                val startTime = holdingSince.getOrPut(player.uniqueId) { now }
                player.sendActionBar(Component.text("The Dragon Egg is Consumed in ").color(NamedTextColor.GRAY)
                    .append(Component.text("${(HOLD_DURATION_MS - (now - startTime))/1000L}").color(NamedTextColor.WHITE)
                        .append(Component.text(" seconds" ).color(NamedTextColor.GRAY))))
                // If they held it for 30s
                if (now - startTime >= HOLD_DURATION_MS) {
                    livesManager.increaseLives(player.name, 1)
                    Bukkit.broadcast(Component.text("${player.name} Have Consumed the Life of The Dragon Egg!", NamedTextColor.LIGHT_PURPLE))
                    val title = Title.title(Component.text("You Have Consumed...", NamedTextColor.LIGHT_PURPLE),
                        Component.text("The Life of the Dragon Egg!").color(NamedTextColor.DARK_PURPLE))
                    player.showTitle(title)
                    AudioUtil.playAt(player.location, Sound.ENTITY_ENDER_DRAGON_GROWL)
                    val eggStack = player.inventory.contents.firstOrNull { it?.type == Material.DRAGON_EGG }
                    player.inventory.removeItem(eggStack!!)

                    // Reset timer so they don't get infinite lives every second
                    holdingSince.remove(player.uniqueId)
                }
            } else {
                holdingSince.remove(player.uniqueId)
            }
        }
    }
    // 1. Prevent it from burning in lava or despawning
    @EventHandler
    fun onItemDamage(event: EntityDamageEvent) {
        val entity = event.entity as? org.bukkit.entity.Item ?: return
        if (entity.itemStack.type == Material.DRAGON_EGG) {
            // Cancel any damage to the item entity (lava, fire, explosions)
            event.isCancelled = true
        }
    }

    // 2. Prevent it from being destroyed by explosions (alternative to damage)
    @EventHandler
    fun onExplosion(event: EntityExplodeEvent) {
        event.blockList().removeIf { it.type == Material.DRAGON_EGG }
    }

}