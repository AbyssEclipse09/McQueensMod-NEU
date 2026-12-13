/*
 * Copyright (C) 2022-2023 NotEnoughUpdates contributors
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

package io.github.moulberry.notenoughupdates.listener;

import io.github.moulberry.notenoughupdates.NotEnoughUpdates;
import io.github.moulberry.notenoughupdates.miscgui.GuiItemRecipe;
import io.github.moulberry.notenoughupdates.miscgui.itemcustomization.ItemCustomizeManager;
import io.github.moulberry.notenoughupdates.recipes.RecipeHistory;
import io.github.moulberry.notenoughupdates.util.SBInfo;
import net.minecraft.client.Minecraft;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

/**
 * Lightweight mobile-optimized event loop for McQueen's mod [Fakepixel] (NEU Lite Edition).
 * Removes bulk skull preloading, Dungeon/FairySoul/Cape/Storage ticks, and Hypixel API polling.
 */
public class NEUEventListener {

	private final NotEnoughUpdates neu;
	private long lastLongUpdate = 0;

	public NEUEventListener(NotEnoughUpdates neu) {
		this.neu = neu;
	}

	@SubscribeEvent
	public void onWorldLoad(WorldEvent.Load event) {
		NotEnoughUpdates.INSTANCE.saveConfig();
	}

	@SubscribeEvent
	public void onTick(TickEvent.ClientTickEvent event) {
		if (event.phase != TickEvent.Phase.START) return;
		Minecraft mc = Minecraft.getMinecraft();
		if (mc.theWorld == null || mc.thePlayer == null) return;

		long currentTime = System.currentTimeMillis();
		if (currentTime - lastLongUpdate > 1000L) {
			lastLongUpdate = currentTime;

			if (!(mc.currentScreen instanceof GuiItemRecipe)) {
				RecipeHistory.clear();
			}

			ItemCustomizeManager.tick();
			if (NotEnoughUpdates.INSTANCE.overlay != null) {
				NotEnoughUpdates.INSTANCE.overlay.redrawItems();
			}

			if (currentTime - SBInfo.getInstance().joinedWorld > 500L &&
				currentTime - SBInfo.getInstance().unloadedWorld > 500L) {
				neu.updateSkyblockScoreboard();
			}

			if (neu.hasSkyblockScoreboard()) {
				SBInfo.getInstance().tick();
			}
		}
	}
}
