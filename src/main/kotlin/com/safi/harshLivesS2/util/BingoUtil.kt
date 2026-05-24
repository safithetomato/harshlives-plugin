package com.safi.harshLivesS2.util

import com.safi.harshLivesS2.HarshLivesS2
import com.safi.harshLivesS2.data.BingoBoard
import com.safi.harshLivesS2.data.BingoCell
import com.safi.harshLivesS2.data.BingoInventoryHolder
import com.safi.harshLivesS2.data.Reward
import com.safi.harshLivesS2.manager.JsonFileManager
import net.kyori.adventure.text.Component
import net.kyori.adventure.text.format.NamedTextColor
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.NamespacedKey
import org.bukkit.Sound
import org.bukkit.enchantments.Enchantment
import org.bukkit.entity.Player
import org.bukkit.inventory.ItemFlag
import org.bukkit.inventory.ItemStack

class BingoUtil(private val plugin: HarshLivesS2, private val jsonFileManager: JsonFileManager) {
    var currentBoard: BingoBoard = BingoBoard(emptyList())
    private val rewards: List<Reward> = listOf<Reward>(
        Reward(1,Material.SHULKER_SHELL,4),
        Reward(2,Material.TOTEM_OF_UNDYING,1),
        Reward(3,Material.GOLDEN_APPLE,16),
        Reward(4,Material.ELYTRA,1),
        Reward(5,Material.NETHERITE_LEGGINGS,1),
        Reward(6,Material.NETHERITE_CHESTPLATE,1),
        Reward(7,Material.ENCHANTED_GOLDEN_APPLE,2),
        Reward(8,null,1),
        Reward(9,null,1),
        Reward(10,null,1),
    )

    private val curatedAdvancements: List<String> = listOf(
        // Story
        "minecraft:story/smelt_iron",
        "minecraft:story/obtain_armor",
        "minecraft:adventure/kill_a_mob",
        "minecraft:nether/obtain_blaze_rod",
        "minecraft:nether/brew_potion",
        "minecraft:story/cure_zombie_villager",
        // Nether
        "minecraft:nether/find_fortress",
        "minecraft:nether/get_wither_skull",
        "minecraft:nether/obtain_ancient_debris",
        "minecraft:nether/fast_travel",
        "minecraft:nether/find_bastion",
        "minecraft:nether/obtain_crying_obsidian",
        "minecraft:nether/distract_piglin",
        "minecraft:nether/ride_strider",
        "minecraft:nether/loot_bastion",
        "minecraft:adventure/use_lodestone",
        // End
        "minecraft:end/find_end_city",
        "minecraft:end/elytra",
        "minecraft:end/levitate",
        // Adventure
        "minecraft:adventure/trade",
        "minecraft:adventure/honey_block_slide",
        "minecraft:adventure/ol_betsy",
        "minecraft:adventure/sleep_in_bed",
        "minecraft:adventure/hero_of_the_village",
        "minecraft:adventure/throw_trident",
        "minecraft:adventure/kill_mob_near_sculk_catalyst",
        // Husbandry
        "minecraft:husbandry/breed_an_animal",
        "minecraft:husbandry/tame_an_animal",
        "minecraft:husbandry/fishy_business",
        "minecraft:husbandry/silk_touch_nest",
        "minecraft:husbandry/plant_seed",
        "minecraft:husbandry/tactical_fishing"
    )

    // =====================

    fun generateBoard(): BingoBoard {
        val selected = curatedAdvancements.shuffled().take(25)
        val cells = selected.mapIndexed { index, key ->
            BingoCell(
                row = index / 5,
                col = index % 5,
                advancementKey = key,
                completed = false
            )
        }
        currentBoard = BingoBoard(cells = cells)
        return BingoBoard(cells = cells)
    }

    // =====================

    fun checkPlayerCompletions(player: Player): BingoBoard {
        val board: BingoBoard = currentBoard
        val beforeAdvancementLines = checkLinesCompleted(board)
        val updatedCells = board.cells.map { cell ->
            if (!cell.completed) {
                val key = NamespacedKey.fromString(cell.advancementKey)
                val advancement = key?.let { Bukkit.getAdvancement(it) }
                val isDone = advancement?.let {
                    player.getAdvancementProgress(it).isDone
                } ?: false
                cell.copy(completed = isDone)
            } else cell
        }
        val updatedBoard = board.copy(cells = updatedCells)
        val afterAdvancementLines = checkLinesCompleted(updatedBoard)
        val increasedAmount = afterAdvancementLines - beforeAdvancementLines
        if (increasedAmount > 0) {
            AudioUtil.playAt(player.location, Sound.BLOCK_BELL_USE)
            var i = 1
            repeat(increasedAmount) {
                giveRewardsForStage(player, beforeAdvancementLines + i)
                i++
            }
        }
        return updatedBoard
    }
    // Now takes a BingoBoard instead of a Player
    fun checkLinesCompleted(board: BingoBoard): Int {
        val grid = board.cells.chunked(5)
        var count = 0

        for (row in grid) {
            if (row.all { it.completed }) count++
        }

        for (col in 0..4) {
            val column = grid.map { it[col] }
            if (column.all { it.completed }) count++
        }

        return count
    }
    private fun giveRewardsForStage(player: Player, stage: Int) {
        if (jsonFileManager.getOrAddPlayer(player.name).rewardStage >= stage){
            return
        }
        val rewards = rewards.filter { it.order == stage }
        for (reward in rewards) {
            if (reward.material != null) {
                val leftover = player.inventory.addItem(ItemStack.of(reward.material!!, reward.amount))
                leftover.values.forEach { item ->
                    player.world.dropItemNaturally(player.location, item)
                }
1
            }else{
                plugin.livesManager.increaseLives(player.name,1)
            }
        }
//        player.sendMessage(Component.text("§aBingo! You unlocked reward stage $stage!"))
        AudioUtil.playAt(player.location, Sound.ENTITY_PLAYER_LEVELUP)
        jsonFileManager.editPlayer(player.name,"rewardStage",stage)
    }
    // =====================

    fun getCompletedLines(board: BingoBoard): Int {
        var completed = 0
        val grid = Array(5) { row ->
            Array(5) { col ->
                board.cells[row * 5 + col].completed
            }
        }

        // rows
        for (row in 0..4) {
            if (grid[row].all { it }) completed++
        }
        // columns
        for (col in 0..4) {
            if ((0..4).all { row -> grid[row][col] }) completed++
        }
        return completed
    }

    fun isFullBoard(board: BingoBoard): Boolean {
        return board.cells.all { it.completed }
    }

    // =====================

    fun printBoardToPlayer(player: Player, board: BingoBoard) {
        player.sendMessage("§6§l===== Bingo Board =====")
        for (row in 0..4) {
            val rowStr = StringBuilder()
            for (col in 0..4) {
                val cell = board.cells[row * 5 + col]
                rowStr.append(if (cell.completed) "§a[✔]" else "§c[✘]")
                rowStr.append(" ")
            }
            player.sendMessage(rowStr.toString())
        }
        val lines = getCompletedLines(board)
        if (lines> 0) {
            player.sendMessage("§eCompleted lines: §f$lines")
        }
        player.sendMessage("§6§l=======================")
    }
    data class BingoAdvancement(
        val key: String,
        val icon: Material,
        val displayName: String
    )

    val advancementRegistry: Map<String, BingoAdvancement> = mapOf(
        "minecraft:story/smelt_iron" to BingoAdvancement("minecraft:story/smelt_iron", Material.IRON_INGOT,"Acquire Hardware"),
        "minecraft:story/obtain_armor" to BingoAdvancement("minecraft:story/obtain_armor", Material.IRON_CHESTPLATE, "Suit Up"),
        "minecraft:adventure/kill_a_mob" to BingoAdvancement("minecraft:adventure/kill_a_mob", Material.ZOMBIE_HEAD, "Monster Hunter"),
        "minecraft:nether/obtain_blaze_rod" to BingoAdvancement("minecraft:nether/obtain_blaze_rod", Material.BLAZE_ROD, "Into Fire"),
        "minecraft:nether/brew_potion" to BingoAdvancement("minecraft:nether/brew_potion", Material.BREWING_STAND, "Local Brewery"),
        "minecraft:story/cure_zombie_villager" to BingoAdvancement("minecraft:story/cure_zombie_villager", Material.ZOMBIE_VILLAGER_SPAWN_EGG, "Zombie Doctor"),

        "minecraft:nether/find_fortress" to BingoAdvancement("minecraft:nether/find_fortress", Material.NETHER_BRICKS, "A Terrible Fortress"),
        "minecraft:nether/get_wither_skull" to BingoAdvancement("minecraft:nether/get_wither_skull", Material.WITHER_SKELETON_SKULL, "Spooky Scary Skeleton"),
        "minecraft:nether/obtain_ancient_debris" to BingoAdvancement("minecraft:nether/obtain_ancient_debris", Material.ANCIENT_DEBRIS, "Hidden in the Depths"),
        "minecraft:nether/fast_travel" to BingoAdvancement("minecraft:nether/fast_travel", Material.OBSIDIAN, "Subspace Bubble"),
        "minecraft:nether/find_bastion" to BingoAdvancement("minecraft:nether/find_bastion", Material.PIGLIN_HEAD, "Those Were the Days"),
        "minecraft:nether/obtain_crying_obsidian" to BingoAdvancement("minecraft:nether/obtain_crying_obsidian", Material.CRYING_OBSIDIAN, "Who is Cutting Onions?"),
        "minecraft:nether/distract_piglin" to BingoAdvancement("minecraft:nether/distract_piglin", Material.GOLD_INGOT, "Oh Shiny"),
        "minecraft:nether/ride_strider" to BingoAdvancement("minecraft:nether/ride_strider", Material.WARPED_FUNGUS_ON_A_STICK, "This Boat Has Legs"),
        "minecraft:nether/loot_bastion" to BingoAdvancement("minecraft:nether/loot_bastion", Material.GILDED_BLACKSTONE, "War Pigs"),
        "minecraft:adventure/use_lodestone" to BingoAdvancement("minecraft:adventure/use_lodestone", Material.LODESTONE, "Country Lode, Take Me Home"),

        "minecraft:end/find_end_city" to BingoAdvancement("minecraft:end/find_end_city", Material.PURPUR_BLOCK, "The City at the End of the Game"),
        "minecraft:end/elytra" to BingoAdvancement("minecraft:end/elytra", Material.ELYTRA, "Sky's the Limit"),
        "minecraft:end/levitate" to BingoAdvancement("minecraft:end/levitate", Material.SHULKER_SHELL, "Great View From Up Here"),

        "minecraft:adventure/trade" to BingoAdvancement("minecraft:adventure/trade", Material.EMERALD, "What a Deal!"),
        "minecraft:adventure/honey_block_slide" to BingoAdvancement("minecraft:adventure/honey_block_slide", Material.HONEY_BLOCK, "Sticky Situation"),
        "minecraft:adventure/ol_betsy" to BingoAdvancement("minecraft:adventure/ol_betsy", Material.CROSSBOW, "Ol' Betsy"),
        "minecraft:adventure/sleep_in_bed" to BingoAdvancement("minecraft:adventure/sleep_in_bed", Material.RED_BED, "Sweet Dreams"),
        "minecraft:adventure/hero_of_the_village" to BingoAdvancement("minecraft:adventure/hero_of_the_village", Material.POPPY, "Hero of the Village"),
        "minecraft:adventure/throw_trident" to BingoAdvancement("minecraft:adventure/throw_trident", Material.TRIDENT, "A Throwaway Joke"),
        "minecraft:adventure/kill_mob_near_sculk_catalyst" to BingoAdvancement("minecraft:adventure/kill_mob_near_sculk_catalyst", Material.SCULK_CATALYST, "It Spreads"),

        "minecraft:husbandry/breed_an_animal" to BingoAdvancement("minecraft:husbandry/breed_an_animal", Material.WHEAT, "The Parrots and the Bats"),
        "minecraft:husbandry/tame_an_animal" to BingoAdvancement("minecraft:husbandry/tame_an_animal", Material.BONE, "Best Friends Forever"),
        "minecraft:husbandry/fishy_business" to BingoAdvancement("minecraft:husbandry/fishy_business", Material.FISHING_ROD, "Fishy Business"),
        "minecraft:husbandry/silk_touch_nest" to BingoAdvancement("minecraft:husbandry/silk_touch_nest", Material.BEE_NEST, "Bee Our Guest"),
        "minecraft:husbandry/plant_seed" to BingoAdvancement("minecraft:husbandry/plant_seed", Material.WHEAT_SEEDS, "A Seedy Place"),
        "minecraft:husbandry/bred_all_animals" to BingoAdvancement("minecraft:husbandry/bred_all_animals", Material.LEAD, "Two by Two"),
        "minecraft:husbandry/tactical_fishing" to BingoAdvancement("minecraft:husbandry/tactical_fishing", Material.TROPICAL_FISH_BUCKET, "Tactical Fishing")
    )


    fun showBingoGUI(player: Player) {
        val updatedBoard = checkPlayerCompletions(player)
//        val updatedBoard = BingoBoard()

        // Create a 5x9 inventory (or 5x5 if using a custom screen, but Chest is easiest)
        val gui = Bukkit.createInventory(BingoInventoryHolder(), 54, Component.text("Bingo Board"))

        // Logic to place items
        val filler = ItemStack(Material.GRAY_STAINED_GLASS_PANE)
        val meta = filler.itemMeta
        meta.displayName(Component.text(" "))
        filler.itemMeta = meta

        for (i in 0 until gui.size) {
            gui.setItem(i, filler)
        }

        for (row in 0..4) {
            for (col in 0..4) {
                val cell = updatedBoard.cells[row * 5 + col]
                val material = advancementRegistry[cell.advancementKey]?.icon ?: Material.PAPER

                val item = ItemStack(material)
                val meta = item.itemMeta

                if (cell.completed) {
                    meta.addEnchant(Enchantment.UNBREAKING, 1, true)
                    meta.addItemFlags(ItemFlag.HIDE_ENCHANTS)
                }
                val itemName = advancementRegistry[cell.advancementKey]?.displayName ?: cell.advancementKey.substringAfterLast("/")
                meta.displayName(Component.text(itemName, if(cell.completed) NamedTextColor.GREEN else NamedTextColor.RED))
                item.itemMeta = meta

                // Map 5x5 grid coordinates to inventory slot (e.g., center it)
                val slot = (row + 1) * 9 + (col + 2)
                gui.setItem(slot, item)
            }
        }

        player.openInventory(gui)
    }
}
