//package com.safi.harshLivesS2.util
//
//import com.safi.harshLivesS2.data.BingoBoard
//import io.papermc.paper.dialog.Dialog
//import io.papermc.paper.registry.data.dialog.DialogBase
//import io.papermc.paper.registry.data.dialog.body.DialogBody
//import io.papermc.paper.registry.data.dialog.type.DialogType
//import net.kyori.adventure.text.Component
//import net.kyori.adventure.text.format.NamedTextColor
//import net.kyori.adventure.text.format.TextColor
//import org.bukkit.entity.Player
//
//object BingoDialogUtil {
//
//    @OptIn(ExperimentalStdlibApi::class)
//    fun showBingoDialog(player: Player) {
//        // update completions first
//        val updatedBoard = BingoUtil.checkPlayerCompletions(player)
//        val completedLines = BingoUtil.getCompletedLines(updatedBoard)
//
//        // build body lines
//        val bodyLines = ArrayList<DialogBody>()
//
//        // header info
//        val completedCount = updatedBoard.cells.count { it.completed }
//        bodyLines.add(
//            DialogBody.plainMessage(
//                Component.text("Completed: ", NamedTextColor.YELLOW)
//                    .append(Component.text("$completedCount/25", NamedTextColor.WHITE))
//            )
//        )
//
//        if (completedLines.isNotEmpty()) {
//            bodyLines.add(
//                DialogBody.plainMessage(
//                    Component.text("Lines: ", NamedTextColor.GREEN)
//                        .append(Component.text(completedLines.joinToString(", "), NamedTextColor.WHITE))
//                )
//            )
//        }
//
//        // spacer
//        bodyLines.add(DialogBody.plainMessage(Component.text(" ")))
//
//        // 5x5 grid rows
//        for (row in 0..4) {
//            val rowComponent = Component.empty().toBuilder()
//            for (col in 0..4) {
//                val cell = updatedBoard.cells[row * 5 + col]
//                val shortName = cell.advancementKey
//                    .substringAfterLast("/")
//                    .replace("_", " ")
//                    .split(" ")
//                    .joinToString(" ") { it.replaceFirstChar { c -> c.uppercase() } }
//
//                val color = if (cell.completed) TextColor.color(0x55FF55) else TextColor.color(0xFF5555)
//                val prefix = if (cell.completed) "✔ " else "✘ "
//
//                rowComponent.append(
//                    Component.text("$prefix$shortName  ", color)
//                )
//            }
//            bodyLines.add(DialogBody.plainMessage(rowComponent.build()))
//        }
//
//        val dialog = Dialog.create { builder ->
//            builder.empty()
//                .base(
//                    DialogBase.builder(
//                        Component.text("§6§lBingo Board", NamedTextColor.GOLD)
//                    )
//                        .body(bodyLines)
//                        .canCloseWithEscape(true)
//                        .build()
//                )
//                .type(DialogType.notice())
//        }
//
//        player.showDialog(dialog)
//    }
//}