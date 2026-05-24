package com.safi.harshLivesS2.manager

import com.safi.harshLivesS2.data.*
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.safi.harshLivesS2.HarshLivesS2
import org.bukkit.Bukkit
import org.bukkit.Difficulty
import java.io.BufferedReader
import java.io.File
import java.io.FileReader
import java.io.FileWriter
import java.util.ArrayList

class JsonFileManager(private val plugin: HarshLivesS2) {

    val gson = Gson()
    val playerFile: File = File(plugin.dataFolder, "PlayersData.json")
    val daysFile: File = File(plugin.dataFolder, "DaysData.json")
    val sessionFile: File = File(plugin.dataFolder, "sessionData.json")
    val settingsFile: File = File(plugin.dataFolder, "serverSettings.json")
    val bingoFile: File = File(plugin.dataFolder, "BingoData.json")

    fun initializeFileManager() {
        plugin.dataFolder.mkdirs()
        if (!playerFile.exists()) {
            playerFile.createNewFile()
            val writer = FileWriter(playerFile)
            writer.write("[]")
            writer.close()
        }
        if (!daysFile.exists()) {
            daysFile.createNewFile()
            val writer = FileWriter(daysFile)
            writer.write("[\n" +
                    "  {\n" +
                    "    \"dayNumber\": 1,\n" +
                    "    \"borderSize\": 10000,\n" +
                    "    \"sessionDuration\": 10800,\n" +
                    "    \"dayDifficulty\": \"EASY\",\n" +
                    "    \"title\": \"First we mine, Then we craft, Let's Minecraft!\",\n" +
                    "    \"event\": \"NoFighting\"\n" +
                    "  },\n" +
                    "  {\n" +
                    "    \"dayNumber\": 2,\n" +
                    "    \"borderSize\": 9000,\n" +
                    "    \"sessionDuration\": 10800,\n" +
                    "    \"dayDifficulty\": \"EASY\",\n" +
                    "    \"title\": \"IS THAT HELL?!\",\n" +
                    "    \"event\": \"NetherOpen\"\n" +
                    "  },\n" +
                    "  {\n" +
                    "    \"dayNumber\": 3,\n" +
                    "    \"borderSize\": 7500,\n" +
                    "    \"sessionDuration\": 10800,\n" +
                    "    \"dayDifficulty\": \"NORMAL\",\n" +
                    "    \"title\": \"THE END?? ALREADY?\",\n" +
                    "    \"event\": \"EndOpen\"\n" +
                    "  },\n" +
                    "  {\n" +
                    "    \"dayNumber\": 4,\n" +
                    "    \"borderSize\": 6000,\n" +
                    "    \"sessionDuration\": 10800,\n" +
                    "    \"dayDifficulty\": \"NORMAL\",\n" +
                    "    \"title\": \"Why aren't I healing? Oh Hi Bingo!\",\n" +
                    "    \"event\": \"UHC\"\n" +
                    "  },\n" +
                    "  {\n" +
                    "    \"dayNumber\": 5,\n" +
                    "    \"borderSize\": 3000,\n" +
                    "    \"sessionDuration\": 10800,\n" +
                    "    \"dayDifficulty\": \"NORMAL\",\n" +
                    "    \"title\": \"Just a Peaceful Day ig\",\n" +
                    "    \"event\": \"EndClosing\"\n" +
                    "  },\n" +
                    "  {\n" +
                    "    \"dayNumber\": 6,\n" +
                    "    \"borderSize\": 500,\n" +
                    "    \"sessionDuration\": 10800,\n" +
                    "    \"dayDifficulty\": \"HARD\",\n" +
                    "    \"title\": \"My friend seems weird today, AAGGHHHH\",\n" +
                    "    \"event\": \"BoogyeHunts\"\n" +
                    "  },\n" +
                    "  {\n" +
                    "    \"dayNumber\": 7,\n" +
                    "    \"borderSize\": 10,\n" +
                    "    \"sessionDuration\": 4500,\n" +
                    "    \"dayDifficulty\": \"HARD\",\n" +
                    "    \"title\": \"This world is getting too tight\",\n" +
                    "    \"event\": \"SuddenDeath\"\n" +
                    "  },\n" +
                    "  {\n" +
                    "    \"dayNumber\": 0,\n" +
                    "    \"borderSize\": 10000,\n" +
                    "    \"sessionDuration\": 10800,\n" +
                    "    \"dayDifficulty\": \"HARD\",\n" +
                    "    \"title\": \"First we mine Then we craft Let's Minecraft!\",\n" +
                    "    \"event\": \"NoFighting\"\n" +
                    "  }\n" +
                    "]")
            writer.close()
        }
        if (!sessionFile.exists()) {
            sessionFile.createNewFile()
            val writer = FileWriter(sessionFile)
            writer.write("{}")
            writer.close()
        }
        if (!settingsFile.exists()) {
            settingsFile.createNewFile()
            val writer = FileWriter(settingsFile)
            writer.write("{\"kickDeadPlayers\": false}")
            writer.close()
        }
        if (!bingoFile.exists()) {
            bingoFile.createNewFile()
            val writer = FileWriter(bingoFile)
            writer.write("{}")
            writer.close()
        }
    }

    fun resetConfigFiles(){

        playerFile.delete()
        daysFile.delete()
        sessionFile.delete()
        settingsFile.delete()
        bingoFile.delete()

        initializeFileManager()
        for (player in Bukkit.getOnlinePlayers()){
            plugin.playTimeManager.playerJoined(player.name)
        }
    }

    fun readPlayers(): ArrayList<playerData> {
        val reader = BufferedReader(FileReader(playerFile))
        val type = object : TypeToken<ArrayList<playerData>>() {}.type
        val result: ArrayList<playerData>? = gson.fromJson(reader, type)
        reader.close()
        return result ?: ArrayList()
    }

    fun writePlayers(players: ArrayList<playerData>) {
        val writer = FileWriter(playerFile)
        gson.toJson(players, writer)
        writer.close()
    }

    fun savePlayer(player: playerData) {
        val players = readPlayers()
        var found = false
        var i = 0
        while (i < players.size) {
            if (players[i].name == player.name) {
                players[i] = player
                found = true
                break
            }
            i++
        }
        if (!found) players.add(player)
        writePlayers(players)
    }

    fun editPlayer(name: String,attribute: String,amount: Int){
        val players = readPlayers()
        var found = false
        var i = 0
        while (i < players.size) {
            if (players[i].name == name) {
                when (attribute){
                    "lives" -> {
                        players[i].lives = amount
                    }
                    "lastJoinedDay" -> {
                        players[i].lastJoinedDay = amount
                    }
                    "rewardStage" -> {
                        players[i].rewardStage = amount
                    }
                }
                found = true
                break
            }
            i++
        }
        writePlayers(players)
    }
    fun editPlayer(name: String,attribute: String,amount: Long){
        val players = readPlayers()
        var found = false
        var i = 0
        while (i < players.size) {
            if (players[i].name == name) {
                when (attribute){
                    "timeInSession" -> {
                        players[i].timeInSession = amount
                    }
                }
                found = true
                break
            }
            i++
        }
        writePlayers(players)
    }

    fun editPlayer(name: String,attribute: String,check: Boolean){
        val players = readPlayers()
        var found = false
        var i = 0
        while (i < players.size) {
            if (players[i].name == name) {
                when (attribute){
                    "boogyeman" -> {
                        players[i].boogyeman = check
                    }
                }
                found = true
                break
            }
            i++
        }
        writePlayers(players)
    }

    fun removePlayer(name: String) {
        val players = readPlayers()
        val iterator = players.iterator()
        while (iterator.hasNext()) {
            if (iterator.next().name == name) iterator.remove()
        }
        writePlayers(players)
    }

    fun getPlayer(name: String): playerData? {
        val players = readPlayers()
        val iterator = players.iterator()
        while (iterator.hasNext()) {
            val player = iterator.next()
            if (player.name == name) return player
        }
        return null
    }

    fun getOrAddPlayer(name: String): playerData {
        val players = readPlayers()
        val iterator = players.iterator()
        while (iterator.hasNext()) {
            val player = iterator.next()
            if (player.name == name) return player
        }
        savePlayer(playerData(name))
        return getPlayer(name)!!
    }

    fun readDays(): ArrayList<dayData> {
        val reader = BufferedReader(FileReader(daysFile))
        val type = object : TypeToken<ArrayList<dayData>>() {}.type
        val result: ArrayList<dayData>? = gson.fromJson(reader, type)
        reader.close()
        return result ?: ArrayList()
    }

    fun writeDays(days: ArrayList<dayData>) {
        val writer = FileWriter(daysFile)
        gson.toJson(days, writer)
        writer.close()
    }

    fun saveDay(day: dayData) {
        val days = readDays()
        var found = false
        var i = 0
        while (i < days.size) {
            if (days[i].dayNumber == day.dayNumber) {
                days[i] = day
                found = true
                break
            }
            i++
        }
        if (!found) days.add(day)
        writeDays(days)
    }

    fun editDay(number: Int,attribute: String,value: Int){
        val days = readDays()
        var found = false
        var i = 0
        while (i < days.size) {
            if (days[i].dayNumber == number) {
                when (attribute) {
                    "borderSize" -> {
                        days[i].borderSize = value
                    }
                    "sessionDuration" -> {
                        days[i].sessionDuration = value
                    }
                }
                found = true
                break
            }
            i++
        }
        writeDays(days)

    }
    fun editDay(number: Int,attribute: String,string: String){
        val days = readDays()
        var found = false
        var i = 0
        while (i < days.size) {
            if (days[i].dayNumber == number) {
                when (attribute) {
                    "title" -> {
                        days[i].title = string
                    }
                    "event" -> {
                        plugin.logger.info("event: $string")
                        days[i].event = string
                    }

                }
                found = true
                break
            }
            i++
        }
        writeDays(days)
    }

    fun editDay(number: Int,attribute: String,difficulty: Difficulty){
        val days = readDays()
        var found = false
        var i = 0
        while (i < days.size) {
            if (days[i].dayNumber == number) {
                when (attribute) {
                    "dayDifficulty" -> {
                        days[i].dayDifficulty = difficulty
                    }

                }
                found = true
                break
            }
            i++
        }
        writeDays(days)

    }

    fun removeDay(number: Int) {
        val days = readDays()
        val iterator = days.iterator()
        while (iterator.hasNext()) {
            if (iterator.next().dayNumber == number) iterator.remove()
        }
        writeDays(days)
    }

    fun getDay(number: Int): dayData? {
        // Using Kotlin's built-in 'find' is much cleaner than while/iterator loops
        return readDays().find { it.dayNumber == number }
    }

    fun getOrAddDay(number: Int): dayData {
        val days = readDays()

        // Check if it already exists
        val existingDay = days.find { it.dayNumber == number }
        if (existingDay != null) {
            return existingDay
        }
        else {
            saveDay(dayData(number))
            return getOrAddDay(number)
        }

    }

    fun readSession(): sessionData {
        val reader = BufferedReader(FileReader(sessionFile))
        val type = object : TypeToken<sessionData?>() {}.type
        var result: sessionData? = gson.fromJson(reader, type)
        if (result == null){
            val session = sessionData()
            editSession(1,0L,false)
            result = session
        }
        reader.close()
        return result
    }

    fun editSession(day: Int, timeInSession: Long = 0L,inSession: Boolean = false){
        val writer = FileWriter(sessionFile)
        val session = sessionData(day,timeInSession,inSession)
        gson.toJson(session, writer)
        writer.close()
    }

    fun getSession(): sessionData {
        return readSession()
    }

    fun readBingo(): BingoBoard {
        val reader = BufferedReader(FileReader(bingoFile))
        val type = object : TypeToken<BingoBoard>() {}.type
        var result: BingoBoard? = gson.fromJson(reader, type)
        if (result == null || result.cells.isEmpty()){
            val board = plugin.bingoUtil.generateBoard()
            writeBingo(board)
            result = board
        }
        reader.close()
        return result
    }

    fun writeBingo(board: BingoBoard){
        val writer = FileWriter(bingoFile)
        gson.toJson(board, writer)
        writer.close()
    }

    fun getOrAddBingo(): BingoBoard {
        return readBingo()
    }

    fun readSettings(): serverSettings {
        if (!settingsFile.exists()) {
            return writeSettings(serverSettings())
        }
        val reader = BufferedReader(FileReader(settingsFile))
        val type = object : TypeToken<serverSettings>() {}.type
        val result: serverSettings? = gson.fromJson(reader, type)
        reader.close()
        return result ?: writeSettings(serverSettings())
    }

    fun writeSettings(settings: serverSettings): serverSettings {
        val writer = FileWriter(settingsFile)
        gson.toJson(settings, writer)
        writer.close()
        return settings
    }

    fun editSettings(kickDeadPlayers: Boolean = false) {
        val settings = readSettings()
        settings.kickDeadPlayers = kickDeadPlayers
        writeSettings(settings)
    }

}