package com.safi.harshLivesS2.manager

import com.destroystokyo.paper.profile.PlayerProfile
import com.safi.harshLivesS2.HarshLivesS2
import com.safi.harshLivesS2.data.playerData
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import net.kyori.adventure.text.format.TextColor
import org.bukkit.BanList
import org.bukkit.Bukkit
import org.bukkit.Color
import org.bukkit.GameMode
import org.bukkit.OfflinePlayer

class LivesManager(private val plugin : HarshLivesS2) {
    private val jsonGetter = plugin.jsonFileManager

    fun increaseLives(player: String, amount: Int){
        setLives(player,getLives(player)+amount)
    }
    fun decreaseLives(player: String, amount: Int){
        setLives(player,getLives(player)-amount)
    }
    fun getLives(player: String): Int{
        var amount: Int = jsonGetter.getOrAddPlayer(player).lives
        return amount
    }
    fun setLives(player: String, amount: Int){
        val playerLives: Int = getLives(player)
        val clampedAmount = amount.coerceAtLeast(0)

        jsonGetter.editPlayer(player,"lives",clampedAmount)
        plugin.logger.info(player + " went from " + playerLives + " to " + clampedAmount)
        val playerEntity = Bukkit.getPlayer(player)
        val kickDeadPlayer = jsonGetter.readSettings().kickDeadPlayers
        if ( playerEntity!= null) {

            if (kickDeadPlayer){
                if (clampedAmount <= 0) {
                    playerEntity.kick(Component.text("You are out of lives").color(NamedTextColor.RED).append(Component.text(", Did you remember to have fun?")))
                }
                }
            if (clampedAmount <= 0) {
                val wasSpectator = playerEntity.gameMode == GameMode.SPECTATOR
                playerEntity.gameMode = GameMode.SPECTATOR
                if (!wasSpectator) {
                    playerEntity.sendMessage(Component.text("You are out of lives and are now a spectator.").color(NamedTextColor.GRAY))
                }
            } else if (playerEntity.gameMode == GameMode.SPECTATOR) {
                playerEntity.gameMode = GameMode.SURVIVAL
            }

        }

        var color: TextColor = TextColor.color(Color.GREEN.asRGB())
        color = when (clampedAmount){
            5 -> TextColor.color(Color.GREEN.asRGB())
            4 -> TextColor.color(Color.LIME.asRGB())
            3 -> TextColor.color(Color.LIME.asRGB())
            2 -> TextColor.color(Color.YELLOW.asRGB())
            1 -> TextColor.color(Color.RED.asRGB())
            0 -> TextColor.color(Color.GRAY.asRGB())

            else -> TextColor.color(Color.PURPLE.asRGB())
            }

        val playerExists = Bukkit.getOnlinePlayers().find {it.name == player}
        if (playerExists != null){
            val playerEntity = Bukkit.getPlayer(player)!!

            playerEntity.displayName(Component.text(player).color(color))
            playerEntity.playerListName(Component.text(player).color(color))
            setPlayerNameTagColor(player, NamedTextColor.nearestTo(color))


        }
        updateLivesCount(player,clampedAmount)

    }
    fun updateLivesCount(player: String,count: Int){
        plugin.playersLives.put(player,count)
    }

    fun resetLives(player: String){
        setLives(player, playerData().lives)
    }

    fun setPlayerNameTagColor(playerName: String, color: NamedTextColor) {
        val scoreboard = Bukkit.getScoreboardManager().mainScoreboard
        val player = Bukkit.getPlayer(playerName)
        // Get or create team for the player
        val teamName = playerName + "_team"
        var team = scoreboard.getTeam(teamName)

        if (team == null) {
            team = scoreboard.registerNewTeam(teamName)
        }

        // Set team color and prefix
        team.color(color)
        team.prefix()

        // Add player to team
        team.addPlayer(player!!)

        // Set the player's scoreboard to update the display
        player.scoreboard = scoreboard
    }

}