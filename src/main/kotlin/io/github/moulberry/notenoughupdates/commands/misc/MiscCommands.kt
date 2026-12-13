/*
 * Copyright (C) 2023 NotEnoughUpdates contributors
 *
 * This file is part of NotEnoughUpdates.
 *
 * NotEnoughUpdates is free software: you can redistribute it
 * and/or modify it under the terms of the GNU Lesser General Public
 * License as published by the Free Software Foundation, either
 * version 3 of the License, or (at your option) any later version.
 *
 * NotEnoughUpdates is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public License
 * along with NotEnoughUpdates. If not, see <https://www.gnu.org/licenses/>.
 */

package io.github.moulberry.notenoughupdates.commands.misc

import io.github.moulberry.notenoughupdates.NotEnoughUpdates
import io.github.moulberry.notenoughupdates.autosubscribe.NEUAutoSubscribe
import io.github.moulberry.notenoughupdates.events.RegisterBrigadierCommandEvent
import io.github.moulberry.notenoughupdates.miscgui.NeuSearchCalculator
import io.github.moulberry.notenoughupdates.miscgui.itemcustomization.GuiItemCustomize
import io.github.moulberry.notenoughupdates.miscgui.itemcustomization.ItemCustomizeManager
import io.github.moulberry.notenoughupdates.util.Calculator
import io.github.moulberry.notenoughupdates.util.Calculator.CalculatorException
import io.github.moulberry.notenoughupdates.util.brigadier.RestArgumentType
import io.github.moulberry.notenoughupdates.util.brigadier.get
import io.github.moulberry.notenoughupdates.util.brigadier.reply
import io.github.moulberry.notenoughupdates.util.brigadier.thenArgumentExecute
import io.github.moulberry.notenoughupdates.util.brigadier.thenExecute
import io.github.moulberry.notenoughupdates.util.brigadier.withHelp
import net.minecraft.client.Minecraft
import net.minecraft.util.EnumChatFormatting.DARK_RED
import net.minecraft.util.EnumChatFormatting.GRAY
import net.minecraft.util.EnumChatFormatting.GREEN
import net.minecraft.util.EnumChatFormatting.RED
import net.minecraft.util.EnumChatFormatting.WHITE
import net.minecraft.util.EnumChatFormatting.YELLOW
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent

@NEUAutoSubscribe
class MiscCommands {
    @SubscribeEvent
    fun onCommands(event: RegisterBrigadierCommandEvent) {
        event.command("neucalc", "neucalculator") {
            thenArgumentExecute("calculation", RestArgumentType) { calculation ->
                val expr = this[calculation]
                try {
                    val calculate = Calculator.calculate(expr, NeuSearchCalculator.PROVIDE_LOWEST_BIN)
                    val formatter = Calculator.getDecimalFormat()
                    val formatted = formatter.format(calculate)
                    reply("$WHITE$expr $YELLOW= $GREEN$formatted")
                } catch (e: CalculatorException) {
                    reply(
                        "${RED}Error during calculation: ${e.message}\n${WHITE}${expr.substring(0, e.offset)}" +
                            "${DARK_RED}${expr.substring(e.offset, e.length + e.offset)}${GRAY}" +
                            expr.substring(e.length + e.offset)
                    )
                }
            }.withHelp("Calculate an expression")
            thenExecute {
                reply(
                    "§5Calculator: §eExample §b/neucalc 3m*7k§e (supports k, m, b, t, s)."
                )
            }
        }.withHelp("Display help for calculator")

        event.command("neucustomize", "neurename") {
            thenExecute {
                val held = Minecraft.getMinecraft().thePlayer.heldItem
                if (held == null) {
                    reply("${RED}Hold any item first to customize it.")
                    return@thenExecute
                }
                val itemKey = ItemCustomizeManager.getCustomizeKeyForItem(held)
                if (itemKey == null) {
                    reply("${RED}Unable to generate a key for this item.")
                    return@thenExecute
                }
                NotEnoughUpdates.INSTANCE.openGui = GuiItemCustomize(held, itemKey)
            }
        }.withHelp("Customize any Fakepixel item (glint, dye, icon, name)")
    }
}
