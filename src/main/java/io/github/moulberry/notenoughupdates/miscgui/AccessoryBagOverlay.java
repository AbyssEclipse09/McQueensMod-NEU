/*
 * Copyright (C) 2022-2024 NotEnoughUpdates contributors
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

package io.github.moulberry.notenoughupdates.miscgui;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import io.github.moulberry.notenoughupdates.NEUManager;
import io.github.moulberry.notenoughupdates.NEUOverlay;
import io.github.moulberry.notenoughupdates.NotEnoughUpdates;
import io.github.moulberry.notenoughupdates.auction.APIManager;
import io.github.moulberry.notenoughupdates.autosubscribe.NEUAutoSubscribe;
import io.github.moulberry.notenoughupdates.core.util.ArrowPagesUtils;
import io.github.moulberry.notenoughupdates.events.ButtonExclusionZoneEvent;
import io.github.moulberry.notenoughupdates.events.RepositoryReloadEvent;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenAssistant;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenManager;
import io.github.moulberry.notenoughupdates.mixins.AccessorGuiContainer;
import io.github.moulberry.notenoughupdates.options.NEUConfig;
import io.github.moulberry.notenoughupdates.profileviewer.GuiProfileViewer;
import io.github.moulberry.notenoughupdates.profileviewer.PlayerStats;
import io.github.moulberry.notenoughupdates.util.Constants;
import io.github.moulberry.notenoughupdates.util.ItemUtils;
import io.github.moulberry.notenoughupdates.util.Rectangle;
import io.github.moulberry.notenoughupdates.util.Utils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.gui.inventory.GuiChest;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.ContainerChest;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.Slot;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumChatFormatting;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.apache.commons.lang3.tuple.ImmutablePair;
import org.apache.commons.lang3.tuple.Pair;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;

import java.awt.*;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static io.github.moulberry.notenoughupdates.util.GuiTextures.accessory_bag_overlay;

@NEUAutoSubscribe
public class AccessoryBagOverlay {
	private enum Tabs {
		TAB_BASIC, TAB_TOTAL, TAB_DUP, TAB_MISSING
	}

	public static final AccessoryBagOverlay INSTANCE = new AccessoryBagOverlay();

	private static final Pattern PAGE_NUM_PATTERN = Pattern.compile("(?:page\\s*#?|\\()(\\d+)(?:\\s*/\\s*\\d+\\))?", Pattern.CASE_INSENSITIVE);

	// Arrow pages variables
	private static int statsPageActive = 0;
	private static int statsPagesTotal = 0;
	private static int dupePageActive = 0;
	private static int dupePagesTotal = 0;
	private static int missingPageActive = 0;
	private static int missingPagesTotal = 0;

	// Page-specific button variables
	private static boolean dupe_highlight = true;
	private static boolean dupe_showPersonal = false;
	private static boolean missing_showAllTiers = true;
	private static boolean missing_useMP = true;

	private static List<String> tooltipToDisplay = null;
	private static boolean offsetButtons = false;

	// Fallback misc.json loader in case Constants.MISC is null on startup
	private static JsonObject fallbackMisc = null;
	private static boolean fallbackMiscSearched = false;

	// Display-name -> internalname index for Fakepixel accessories lacking Hypixel ExtraAttributes.id
	private static Map<String, String> accessoryNameToId = null;

	// Session tracking so closing & reopening Accessory Bag resets cleanly while page-flipping stays merged
	private static long lastRenderMs = 0L;
	private static int lastDetectedPage = 1;
	private static int lastComputedMp = 0;

	public static int getLastComputedMagicalPower() {
		return lastComputedMp;
	}

	// Panel Background Style (matches lightweight Inventory Button styles; saved across restarts)
	private static final String[] BG_STYLE_NAMES = {
		"Transparent",
		"Glass",
		"Dark",
		"Grey",
		"Minecraft"
	};
	private static int bgStyleIndex = 0; // Default: Transparent (lightweight, matches transparent dark UI)
	private static boolean bgStyleLoaded = false;

	private static void loadBgStyleIfNeeded() {
		if (bgStyleLoaded) return;
		bgStyleLoaded = true;
		try {
			File neuDir = NotEnoughUpdates.INSTANCE.getNeuDir();
			if (neuDir == null) return;
			File f = new File(neuDir, "mcqueen_ab_bg.txt");
			if (!f.isFile()) return;
			try (InputStreamReader r = new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8)) {
				char[] buf = new char[16];
				int n = r.read(buf);
				if (n > 0) {
					int val = Integer.parseInt(new String(buf, 0, n).trim());
					if (val >= 0 && val < BG_STYLE_NAMES.length) {
						bgStyleIndex = val;
					}
				}
			}
		} catch (Exception ignored) {
		}
	}

	private static void saveBgStyle() {
		try {
			File neuDir = NotEnoughUpdates.INSTANCE.getNeuDir();
			if (neuDir == null) return;
			File f = new File(neuDir, "mcqueen_ab_bg.txt");
			try (FileOutputStream fos = new FileOutputStream(f)) {
				fos.write(String.valueOf(bgStyleIndex).getBytes(StandardCharsets.UTF_8));
			}
		} catch (Exception ignored) {
		}
	}

	private static boolean isMinecraftBgStyle() {
		return bgStyleIndex == 4;
	}

	private static int getPanelFillColor() {
		switch (bgStyleIndex) {
			case 1: return 0x4A0C0E14; // Glass (ultra-light transparent)
			case 2: return 0xEA181B22; // Dark
			case 3: return 0xDC2F333B; // Grey
			default: return 0x9410131A; // Transparent (default)
		}
	}

	private static int getPanelBorderColor() {
		switch (bgStyleIndex) {
			case 1: return 0x805C6478;
			case 2: return 0xFF3E4554;
			case 3: return 0xFF5D6372;
			default: return 0xAA4A5266;
		}
	}

	public static void restoreGuiGlState() {
		RenderHelper.disableStandardItemLighting();
		GlStateManager.disableLighting();
		GlStateManager.enableTexture2D();
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);
		GlStateManager.enableAlpha();
		GlStateManager.color(1f, 1f, 1f, 1f);
	}

	private static void drawStyledRect(int x, int y, int w, int h, int fill, int border, boolean openLeftBorder) {
		GlStateManager.disableLighting();
		GlStateManager.enableBlend();
		GlStateManager.tryBlendFuncSeparate(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA, 1, 0);
		GlStateManager.color(1f, 1f, 1f, 1f);
		GuiScreen.drawRect(x, y, x + w, y + h, fill);
		GuiScreen.drawRect(x, y, x + w, y + 1, border);
		GuiScreen.drawRect(x, y + h - 1, x + w, y + h, border);
		if (!openLeftBorder) {
			GuiScreen.drawRect(x, y, x + 1, y + h, border);
		}
		GuiScreen.drawRect(x + w - 1, y, x + w, y + h, border);
		restoreGuiGlState();
	}

	private static void drawPanelBackground(int x, int y, int w, int h) {
		loadBgStyleIfNeeded();
		if (isMinecraftBgStyle()) {
			GlStateManager.color(1, 1, 1, 1);
			Minecraft.getMinecraft().getTextureManager().bindTexture(accessory_bag_overlay);
			GlStateManager.disableLighting();
			Utils.drawTexturedRect(x, y, w, h, 0, 168 / 196f, 0, 1f, GL11.GL_NEAREST);
		} else {
			drawStyledRect(x, y, w, h, getPanelFillColor(), getPanelBorderColor(), false);
		}
	}

	private static void drawTabBackground(int x, int y, int w, int h, boolean selected) {
		loadBgStyleIfNeeded();
		if (isMinecraftBgStyle()) {
			GlStateManager.color(1, 1, 1, 1);
			Minecraft.getMinecraft().getTextureManager().bindTexture(accessory_bag_overlay);
			if (selected) {
				Utils.drawTexturedRect(x, y, w, h, 168 / 196f, 1f, 22 / 128f, 44 / 128f, GL11.GL_NEAREST);
			} else {
				Utils.drawTexturedRect(x, y, w, h, 168 / 196f, 193f / 196f, 0f, 22 / 128f, GL11.GL_NEAREST);
			}
		} else {
			int fill = selected ? getPanelFillColor() : (bgStyleIndex == 1 ? 0x380A0C11 : 0x700B0D12);
			int border = selected ? 0xCC7B88A8 : getPanelBorderColor();
			drawStyledRect(x + (selected ? 3 : 4), y, w - (selected ? 3 : 4), h, fill, border, selected);
		}
	}

	private static void renderBgToggleButton(int x, int y) {
		loadBgStyleIfNeeded();
		List<String> bgTooltip = new ArrayList<>();
		bgTooltip.add("§bChange Background");
		bgTooltip.add("§7Style: §f" + BG_STYLE_NAMES[bgStyleIndex]);
		bgTooltip.add("§eClick to cycle style");
		renderButton(new ItemStack(Items.painting), x + 8, y + 107, bgTooltip);
	}

	@SubscribeEvent
	public void onRepositoryReload(RepositoryReloadEvent event) {
		accessoryNameToId = null;
		fallbackMisc = null;
		fallbackMiscSearched = false;
		resetCache();
	}

	@SubscribeEvent
	public void onButtonExclusionZones(ButtonExclusionZoneEvent event) {
		if (isInAccessoryBag()) {
			event.blockArea(
				new Rectangle(
					event.getGuiBaseRect().getRight(),
					event.getGuiBaseRect().getTop(),
					168 /*pane*/ + (offsetButtons ? 24 : 0) /*tabs*/ + 5 /*space*/, 128
				),
				ButtonExclusionZoneEvent.PushDirection.TOWARDS_RIGHT
			);
		}
	}

	private static final ItemStack[] TAB_STACKS = new ItemStack[]{
		Utils.createItemStack(Items.dye, EnumChatFormatting.DARK_AQUA + "Basic Information",
			10, EnumChatFormatting.GREEN + "- Talis count by rarity"
		),
		Utils.createItemStack(Items.diamond_sword, EnumChatFormatting.DARK_AQUA + "Total Stat Bonuses",
			0
		),
		Utils.createItemStack(Items.dye, EnumChatFormatting.DARK_AQUA + "Duplicates",
			8
		),
		Utils.createItemStack(Item.getItemFromBlock(Blocks.barrier), EnumChatFormatting.DARK_AQUA + "Missing",
			0
		)
	};

	private static Tabs currentTab = Tabs.TAB_BASIC;

	private static JsonObject getMiscJson() {
		if (Constants.MISC != null) {
			return Constants.MISC;
		}
		if (!fallbackMiscSearched) {
			fallbackMiscSearched = true;
			try {
				File neuDir = NotEnoughUpdates.INSTANCE.getNeuDir();
				if (neuDir != null) {
					File direct = new File(neuDir, "repo/constants/misc.json");
					File target = direct.isFile() ? direct : null;
					if (target == null) {
						File repoDir = new File(neuDir, "repo");
						File[] children = repoDir.listFiles();
						if (children != null) {
							for (File child : children) {
								if (child.isDirectory()) {
									File nested = new File(child, "constants/misc.json");
									if (nested.isFile()) {
										target = nested;
										break;
									}
								}
							}
						}
					}
					if (target != null) {
						try (InputStreamReader reader = new InputStreamReader(new FileInputStream(target), StandardCharsets.UTF_8)) {
							fallbackMisc = new Gson().fromJson(reader, JsonObject.class);
						}
					}
				}
			} catch (Exception ignored) {
			}
		}
		return fallbackMisc;
	}

	private static String normalizeName(String raw) {
		if (raw == null) return "";
		String clean = Utils.cleanColour(raw);
		clean = clean.replaceAll("[^\\x20-\\x7E]", "").trim().toLowerCase(Locale.US);
		return clean;
	}

	private static void ensureAccessoryNameIndex() {
		if (accessoryNameToId != null && !accessoryNameToId.isEmpty()) return;
		Map<String, JsonObject> infoMap = NotEnoughUpdates.INSTANCE.manager.getItemInformation();
		if (infoMap == null || infoMap.isEmpty()) return;
		accessoryNameToId = new HashMap<>();
		for (Map.Entry<String, JsonObject> entry : infoMap.entrySet()) {
			JsonObject obj = entry.getValue();
			if (obj == null || !obj.has("lore") || !obj.has("displayname")) continue;
			if (checkItemType(obj.get("lore").getAsJsonArray(), "ACCESSORY", "HATCESSORY", "DUNGEON ACCESSORY") >= 0) {
				String clean = normalizeName(obj.get("displayname").getAsString());
				if (!clean.isEmpty()) {
					accessoryNameToId.put(clean, entry.getKey());
				}
			}
		}
	}

	private static String resolveAccessoryId(ItemStack stack) {
		if (stack == null) return null;
		String id = NotEnoughUpdates.INSTANCE.manager
			.createItemResolutionQuery()
			.withItemStack(stack)
			.resolveInternalName();
		if (id != null && !id.isEmpty()) return id;

		ensureAccessoryNameIndex();
		if (accessoryNameToId == null || accessoryNameToId.isEmpty()) return null;
		String clean = normalizeName(stack.getDisplayName());
		if (clean.isEmpty()) return null;

		String exact = accessoryNameToId.get(clean);
		if (exact != null) return exact;

		// Strip leading reforge word(s) if reforged on Fakepixel (e.g., "forceful zombie talisman")
		int space = clean.indexOf(' ');
		if (space > 0 && space + 1 < clean.length()) {
			String withoutFirstWord = clean.substring(space + 1).trim();
			String matched = accessoryNameToId.get(withoutFirstWord);
			if (matched != null) return matched;
		}
		return null;
	}

	public static boolean mouseClick() {
		if (Minecraft.getMinecraft().currentScreen instanceof GuiChest) {
			GuiChest eventGui = (GuiChest) Minecraft.getMinecraft().currentScreen;
			ContainerChest cc = (ContainerChest) eventGui.inventorySlots;
			String containerName = cc.getLowerChestInventory().getDisplayName().getUnformattedText();
			if (!containerName.trim().startsWith("Accessory Bag")) {
				return false;
			}
		} else {
			return false;
		}

		if (!Mouse.getEventButtonState()) return false;
		try {
			AccessorGuiContainer accessor = (AccessorGuiContainer) Minecraft.getMinecraft().currentScreen;
			int xSize = accessor.getXSize();
			int guiLeft = accessor.getGuiLeft();
			int guiTop = accessor.getGuiTop();

			int mx = mouseX();
			int my = mouseY();

			if (mx < guiLeft + xSize + 3 || mx > guiLeft + xSize + 168 + 28) return false;
			if (my < guiTop || my > guiTop + 128) return false;

			if (mx > guiLeft + xSize + 168 + 3 && my < guiTop + 20 * Tabs.values().length + 22) {
				int tabClicked = (my - guiTop) / 20;
				tabClicked = Math.min(Math.max(0, tabClicked), Tabs.values().length - 1);
				currentTab = Tabs.values()[tabClicked];
				playPressSound();
			}

			// Bottom-left Change Background button (works on every tab)
			if (new Rectangle(guiLeft + xSize + 3 + 8, guiTop + 107, 17, 17).contains(mx, my)) {
				loadBgStyleIfNeeded();
				bgStyleIndex = (bgStyleIndex + 1) % BG_STYLE_NAMES.length;
				saveBgStyle();
				playPressSound();
				return true;
			}

			if (currentTab == Tabs.TAB_TOTAL) {
				if (statsPagesTotal > 1) ArrowPagesUtils.onPageSwitchMouse(
					guiLeft + xSize + 3,
					guiTop,
					new int[]{60, 110},
					statsPageActive,
					statsPagesTotal,
					integer -> statsPageActive = integer
				);
			}
			if (currentTab == Tabs.TAB_DUP) {
				if (dupePagesTotal > 1) ArrowPagesUtils.onPageSwitchMouse(
					guiLeft + xSize + 3,
					guiTop,
					new int[]{60, 110},
					dupePageActive,
					dupePagesTotal,
					integer -> dupePageActive = integer
				);

				if (new Rectangle(guiLeft + xSize + 3 + 120, guiTop + 108, 16, 16).contains(mx, my)) {
					dupe_highlight = !dupe_highlight;
					playPressSound();
				}

				if (new Rectangle(guiLeft + xSize + 3 + 141, guiTop + 108, 16, 16).contains(mx, my)) {
					dupe_showPersonal = !dupe_showPersonal;
					playPressSound();
				}

			}
			if (currentTab == Tabs.TAB_MISSING) {
				if (missingPagesTotal > 1) ArrowPagesUtils.onPageSwitchMouse(
					guiLeft + xSize + 3,
					guiTop,
					new int[]{60, 110},
					missingPageActive,
					missingPagesTotal,
					integer -> missingPageActive = integer
				);

				if (new Rectangle(guiLeft + xSize + 3 + 120, guiTop + 108, 16, 16).contains(mx, my)) {
					missing_useMP = !missing_useMP;
					missing = null;
					playPressSound();
				}
				if (new Rectangle(guiLeft + xSize + 3 + 141, guiTop + 108, 16, 16).contains(mx, my)) {
					missing_showAllTiers = !missing_showAllTiers;
					missing = null;
					playPressSound();
				}
			}

			return true;
		} catch (Exception e) {
			return false;
		}
	}

	public static void resetCache() {
		accessoryStacks = new HashSet<>();
		slotAccessoryMap = new HashMap<>();
		pagesVisited = new HashSet<>();
		talismanCountRarity = null;
		totalStats = null;
		duplicates = null;
		missing = null;
		lastDetectedPage = 1;
	}

	private static Set<ItemStack> accessoryStacks = new HashSet<>();
	private static Map<String, ItemStack> slotAccessoryMap = new HashMap<>();
	private static Set<Integer> pagesVisited = new HashSet<>();

	public static void renderVisitOverlay(int x, int y) {
		Utils.drawStringCenteredScaledMaxWidth("Please visit all", x + 80, y + 60, true, 140, -1);
		Utils.drawStringCenteredScaledMaxWidth("pages of the bag", x + 80, y + 72, true, 140, -1);
	}

	private static TreeMap<Integer, Integer> talismanCountRarity = null;

	private static int computeLocalMagicalPower() {
		Map<String, Integer> bestMpByKey = new HashMap<>();
		JsonObject misc = getMiscJson();
		JsonObject upgrades = (misc != null && misc.has("talisman_upgrades"))
			? misc.get("talisman_upgrades").getAsJsonObject()
			: null;

		// Build set of owned internal IDs to skip lower tiers
		Set<String> ownedIds = new HashSet<>();
		for (ItemStack stack : accessoryStacks) {
			String id = resolveAccessoryId(stack);
			if (id != null) ownedIds.add(id);
		}

		for (ItemStack stack : accessoryStacks) {
			if (stack == null) continue;
			String id = resolveAccessoryId(stack);
			if (id != null && upgrades != null && upgrades.has(id)) {
				boolean hasHigher = false;
				JsonArray arr = upgrades.get(id).getAsJsonArray();
				for (int j = 0; j < arr.size(); j++) {
					if (ownedIds.contains(arr.get(j).getAsString())) {
						hasHigher = true;
						break;
					}
				}
				if (hasHigher) continue;
			}

			int rarity = getRarity(stack);
			int mp = getMpFromRarity(rarity);
			if ("HEGEMONY_ARTIFACT".equals(id)) {
				mp *= 2;
			}
			String key = (id != null && !id.isEmpty()) ? id : normalizeName(stack.getDisplayName());
			if (key.isEmpty()) continue;
			Integer prev = bestMpByKey.get(key);
			if (prev == null || mp > prev) {
				bestMpByKey.put(key, mp);
			}
		}

		int total = 0;
		for (Integer v : bestMpByKey.values()) {
			total += v;
		}
		if (total > 0) {
			lastComputedMp = total;
		}
		return total;
	}

	private static int getMpFromRarity(int rarity) {
		switch (rarity) {
			case 0:
			case 6:
				return 3;
			case 1:
			case 7:
				return 5;
			case 2:
				return 8;
			case 3:
				return 12;
			case 4:
				return 16;
			case 5:
				return 22;
			default:
				return 0;
		}
	}

	public static void renderBasicOverlay(int x, int y) {
		if (talismanCountRarity == null) {
			talismanCountRarity = new TreeMap<>();
			for (ItemStack stack : accessoryStacks) {
				int rarity = getRarity(stack);
				if (rarity >= 0) {
					talismanCountRarity.put(rarity, talismanCountRarity.getOrDefault(rarity, 0) + 1);
				}
			}
		}

		drawTitle(x, y, "Total Counts By Rarity");

		int yIndex = 0;
		for (Map.Entry<Integer, Integer> entry : talismanCountRarity.descendingMap().entrySet()) {
			if (entry.getKey() < 0 || entry.getKey() >= Utils.rarityArrC.length) continue;
			String rarityName = Utils.rarityArrC[entry.getKey()];
			Utils.renderAlignedString(
				rarityName,
				EnumChatFormatting.WHITE.toString() + entry.getValue(),
				x + 34,
				y + 20 + 11 * yIndex,
				100
			);
			yIndex++;
		}

		NEUConfig.HiddenProfileSpecific profileSpecific = NotEnoughUpdates.INSTANCE.config.getProfileSpecific();
		int localMp = computeLocalMagicalPower();
		int mp = 0;
		McQueenAssistant mqAi = McQueenManager.getInstance().getAssistant();
		if (mqAi != null) {
			mp = mqAi.getAuthoritativeMagicalPower();
		}
		if (mp <= 0) {
			mp = localMp;
		}
		if (mp <= 0 && profileSpecific != null) {
			mp = profileSpecific.magicalPower;
		}
		Utils.renderAlignedString(
			EnumChatFormatting.AQUA + "Magical Power",
			mp > 0 ? EnumChatFormatting.WHITE.toString() + mp : EnumChatFormatting.GRAY + "0",
			x + 30, y + 111, 132
		);
	}

	private static PlayerStats.Stats totalStats = null;

	public static void renderTotalStatsOverlay(int x, int y) {
		if (totalStats == null) {
			totalStats = new PlayerStats.Stats();
			for (ItemStack stack : accessoryStacks) {
				if (stack != null) totalStats.add(getStatForItem(stack, PlayerStats.STAT_PATTERN_MAP, true));
			}
		}

		drawTitle(x, y, "Total Stats");
		int yIndex = 0;
		List<Pair<String, Integer>> statPairs = new ArrayList<>();
		for (int i = 0; i < PlayerStats.defaultStatNames.length; i++) {
			String statName = PlayerStats.defaultStatNames[i];
			String statNamePretty = PlayerStats.defaultStatNamesPretty[i];

			int val = Math.round(totalStats.get(statName));

			if (Math.abs(val) >= 1E-5) statPairs.add(new ImmutablePair<>(statNamePretty, val));
		}

		if (statPairs.isEmpty()) {
			Utils.drawStringCenteredScaledMaxWidth(EnumChatFormatting.GRAY + "No Direct Stats", x + 84, y + 54, false, 150, gray());
			return;
		}

		statsPageActive = Math.min(statsPageActive, Math.max(0, (statPairs.size() - 1) / 8));
		for (Pair<String, Integer> pair : statPairs.subList(statsPageActive * 8, statPairs.size())) {
			Utils.renderAlignedString(
				pair.getKey(),
				EnumChatFormatting.WHITE.toString() + pair.getValue(),
				x + 6,
				y + 20 + 11 * yIndex, 158
			);
			if (yIndex++ >= 7 && statPairs.size() > 9) break;
		}

		statsPagesTotal = (int) Math.ceil(statPairs.size() / 8.0);
		if (statPairs.size() > 9) {
			GlStateManager.color(1f, 1f, 1f, 1f);
			ArrowPagesUtils.onDraw(x, y, new int[]{60, 110}, statsPageActive, statsPagesTotal);
		}
	}

	private static Set<ItemStack> duplicates = null;

	public static void renderDuplicatesOverlay(int x, int y) {
		if (duplicates == null) {
			fillDuplicates();
		}
		if (duplicates == null || duplicates.isEmpty()) {
			drawTitle(x, y, "No Duplicates");
		} else {
			drawTitle(x, y, "Duplicates: " + duplicates.size());

			int yIndex = 0;
			List<ItemStack> sortedDupes =
				duplicates.stream().sorted((Comparator.comparing(ItemStack::getDisplayName))).collect(Collectors.toList());

			dupePageActive = Math.min(dupePageActive, Math.max(0, (sortedDupes.size() - 1) / 8));
			for (ItemStack duplicate : sortedDupes.subList(dupePageActive * 8, sortedDupes.size())) {
				String s = duplicate.getDisplayName();
				Utils.renderShadowedString(s.substring(0, Math.min(s.length(), 35)), x + 84, y + 20 + 11 * yIndex, 158);
				if (++yIndex >= 8 && sortedDupes.size() > 9) break;
			}

			dupePagesTotal = (int) Math.ceil(sortedDupes.size() / 8.0);
			if (sortedDupes.size() > 9) {
				GlStateManager.color(1f, 1f, 1f, 1f);
				ArrowPagesUtils.onDraw(x, y, new int[]{60, 110}, dupePageActive, dupePagesTotal);
			}
		}

		List<String> highlightTooltip = new ArrayList<>();
		if (dupe_highlight) {
			highlightTooltip.add("§aHighlight dupes");
			highlightTooltip.add("§7Will highlight accessories");
			highlightTooltip.add("§7you have duplicates of.");
		} else {
			highlightTooltip.add("§cDon't highlight dupes");
			highlightTooltip.add("§7Will not highlight accessories");
			highlightTooltip.add("§7you have duplicates of.");
		}
		renderButton(
			new ItemStack(dupe_highlight ? Items.ender_eye : Items.ender_pearl),
			x + 120,
			y + 107,
			highlightTooltip
		);

		List<String> compDeletorTooltip = new ArrayList<>();
		if (dupe_showPersonal) {
			compDeletorTooltip.add("§aHighlight Compactors & Deletors");
			compDeletorTooltip.add("§7Will highlight all duplicates.");
		} else {
			compDeletorTooltip.add("§cDon't highlight Compactors & Deletors");
			compDeletorTooltip.add("§7Duplicates allow you to specify");
			compDeletorTooltip.add("§7more things to compact and delete,");
			compDeletorTooltip.add("§7but they do not give more MP!");
		}
		ItemStack compIcon = NotEnoughUpdates.INSTANCE.manager.createItem(dupe_showPersonal ? "PERSONAL_DELETOR_4000" : "DISPENSER");
		if (compIcon == null) {
			compIcon = new ItemStack(dupe_showPersonal ? Items.comparator : Item.getItemFromBlock(Blocks.dispenser));
		}
		renderButton(
			compIcon,
			x + 141,
			y + 107,
			compDeletorTooltip
		);
	}

	private static List<ItemStack> missing = null;

	public static void renderMissingOverlay(int x, int y) {
		if (missing == null) {
			Map<String, JsonObject> allItems = NotEnoughUpdates.INSTANCE.manager.getItemInformation();
			if (allItems == null || allItems.isEmpty()) {
				drawTitle(x, y, "Missing: REPO EMPTY");
				Utils.drawStringCenteredScaledMaxWidth(EnumChatFormatting.RED + "Check repo folder", x + 84, y + 54, false, 150, gray());
				return;
			}

			JsonObject misc = getMiscJson();
			JsonObject talisman_upgrades = (misc != null && misc.has("talisman_upgrades"))
				? misc.get("talisman_upgrades").getAsJsonObject()
				: new JsonObject();

			List<ItemStack> computedMissing = new ArrayList<>();
			List<String> missingInternal = new ArrayList<>();

			Set<String> ignoredTalisman = new HashSet<>();
			if (misc != null && misc.has("ignored_talisman") && misc.get("ignored_talisman").isJsonArray()) {
				for (JsonElement jsonElement : misc.getAsJsonArray("ignored_talisman")) {
					if (jsonElement != null && jsonElement.isJsonPrimitive()) {
						ignoredTalisman.add(jsonElement.getAsString());
					}
				}
			}

			for (Map.Entry<String, JsonObject> entry : allItems.entrySet()) {
				JsonObject val = entry.getValue();
				if (val == null || !val.has("internalname")) continue;
				String idKey = val.get("internalname").getAsString();
				if (ignoredTalisman.contains(idKey)) continue;
				if (val.has("lore") && val.get("lore").isJsonArray()) {
					if (checkItemType(
						val.get("lore").getAsJsonArray(),
						"ACCESSORY",
						"HATCESSORY",
						"DUNGEON ACCESSORY"
					) >= 0) {
						missingInternal.add(entry.getKey());
					}
				}
			}

			Set<String> ownedCleanNames = new HashSet<>();
			for (ItemStack stack : accessoryStacks) {
				if (stack == null) continue;
				String cleanOwned = normalizeName(stack.getDisplayName());
				if (!cleanOwned.isEmpty()) ownedCleanNames.add(cleanOwned);

				String internalname = resolveAccessoryId(stack);
				if (internalname == null || internalname.isEmpty()) continue;
				missingInternal.remove(internalname);

				for (Map.Entry<String, JsonElement> talisman_upgrade_element : talisman_upgrades.entrySet()) {
					if (talisman_upgrade_element.getValue() == null || !talisman_upgrade_element.getValue().isJsonArray()) continue;
					JsonArray upgrades = talisman_upgrade_element.getValue().getAsJsonArray();
					for (int j = 0; j < upgrades.size(); j++) {
						String upgrade = upgrades.get(j).getAsString();
						if (internalname.equals(upgrade)) {
							missingInternal.remove(talisman_upgrade_element.getKey());
							break;
						}
					}
				}

				if (internalname.contains("ABICASE")) {
					missingInternal.removeAll(missingInternal
						.stream()
						.filter(s -> s.contains("ABICASE"))
						.collect(Collectors.toList()));
				}
			}

			// Crash-proof sort: precompute sort keys so TimSort comparator can never violate transitivity or throw
			final Map<String, Double> sortScore = new HashMap<>();
			for (String id : missingInternal) {
				double cost = getItemPrice(id);
				int mp = Math.max(1, getMagicalPowerForItem(id));
				if (Double.isNaN(cost) || Double.isInfinite(cost) || cost <= 0) {
					// No Hypixel AH/BZ data (Fakepixel): sort by MP (highest MP first if missing_useMP, lowest rarity/easiest first otherwise)
					sortScore.put(id, missing_useMP ? (1e15 - mp * 1e12) : (1e15 + mp * 1e12));
				} else {
					sortScore.put(id, missing_useMP ? (cost / mp) : cost);
				}
			}
			missingInternal.sort((o1, o2) -> {
				double s1 = sortScore.getOrDefault(o1, Double.MAX_VALUE);
				double s2 = sortScore.getOrDefault(o2, Double.MAX_VALUE);
				int cmp = Double.compare(s1, s2);
				return cmp != 0 ? cmp : o1.compareTo(o2);
			});

			Set<String> missingInternalSet = new HashSet<>(missingInternal);
			Set<String> missingDisplayNames = new HashSet<>();
			for (String internal : missingInternal) {
				try {
					boolean hasDup = false;
					if (talisman_upgrades.has(internal) && talisman_upgrades.get(internal).isJsonArray()) {
						JsonArray upgrades = talisman_upgrades.get(internal).getAsJsonArray();
						for (int j = 0; j < upgrades.size(); j++) {
							String upgrade = upgrades.get(j).getAsString();
							if (missingInternalSet.contains(upgrade)) {
								hasDup = true;
								break;
							}
						}
					}

					JsonObject itemJson = allItems.get(internal);
					if (itemJson == null) continue;
					ItemStack stack = NotEnoughUpdates.INSTANCE.manager.jsonToStack(itemJson, false);
					if (stack == null) continue;

					String disp = stack.getDisplayName();
					if (disp == null || disp.isEmpty()) continue;
					if (ownedCleanNames.contains(normalizeName(disp))) continue;
					if (missingDisplayNames.contains(disp)) continue;
					missingDisplayNames.add(disp);

					if (hasDup) {
						if (!missing_showAllTiers) continue;
						stack.setStackDisplayName(disp + "*");
					}
					computedMissing.add(stack);
				} catch (Exception ignored) {
				}
			}
			missing = computedMissing;
		}
		if (missing.isEmpty()) {
			drawTitle(x, y, "No Missing");
		} else {
			drawTitle(x, y, "Missing: " + missing.size());

			int yIndex = 0;
			missingPageActive = Math.min(missingPageActive, Math.max(0, (missing.size() - 1) / 8));
			for (ItemStack missingStack : missing.subList(missingPageActive * 8, missing.size())) {
				String s = missingStack.getDisplayName();
				String internal = resolveAccessoryId(missingStack);
				if ("RIFT_PRISM".equals(internal) && hasConsumedRiftPrism()) continue;
				double price = (internal != null) ? getItemPrice(internal) : -1;
				int itemMp = (internal != null) ? getMagicalPowerForItem(internal) : 0;
				String rightTxt = (price > 0)
					? ("§6" + Utils.shortNumberFormat(price, 0))
					: (itemMp > 0 ? ("§b+" + itemMp + " MP") : "§7-");
				Utils.renderAlignedString(
					s,
					rightTxt,
					x + 5,
					y + 20 + 11 * yIndex,
					158
				);
				Rectangle rect = new Rectangle(x, y + 20 + 11 * yIndex, 168, 11);
				renderAccessoryHover(rect, missingStack);
				if (++yIndex >= 8 && missing.size() > 9) break;
			}

			missingPagesTotal = (int) Math.ceil(missing.size() / 8.0);
			if (missing.size() > 9) {
				GlStateManager.color(1f, 1f, 1f, 1f);
				ArrowPagesUtils.onDraw(x, y, new int[]{60, 110}, missingPageActive, missingPagesTotal);
			}

			List<String> mpTooltip = new ArrayList<>();
			if (missing_useMP) {
				mpTooltip.add("§bSort by Magical Power");
				mpTooltip.add("§7Will sort the accessories");
				mpTooltip.add("§7by the best MP gain.");
			} else {
				mpTooltip.add("§6Sort by Coins");
				mpTooltip.add("§7Will sort the accessories");
				mpTooltip.add("§7by the cheapest options.");
			}
			renderButton(ItemUtils.getCoinItemStack(missing_useMP ? 10_000_000 : 100_000), x + 120, y + 107, mpTooltip);

			List<String> tieredTooltip = new ArrayList<>();
			if (missing_showAllTiers) {
				tieredTooltip.add("§aShow all tiers");
				tieredTooltip.add("§7Will show all the tiers");
				tieredTooltip.add("§7to get the cheapest options.");
			} else {
				tieredTooltip.add("§6Show highest tier");
				tieredTooltip.add("§7Will show only the highest tier");
				tieredTooltip.add("§7to avoid wasting money on lower ones.");
			}
			renderButton(new ItemStack(missing_showAllTiers ? Items.coal : Items.diamond), x + 141, y + 107, tieredTooltip);
		}
	}

	private static void drawTitle(int x, int y, String abc) {
		loadBgStyleIfNeeded();
		if (isMinecraftBgStyle()) {
			Utils.drawStringCenteredScaledMaxWidth(abc, x + 84, y + 12, false, 158, gray());
		} else {
			Utils.drawStringCenteredScaledMaxWidth(abc, x + 84, y + 12, true, 158, 0xFFF0F4FF);
		}
	}

	private static int gray() {
		return new Color(80, 80, 80).getRGB();
	}

	private static Comparator<String> getItemComparator(boolean accountMP) {
		return (o1, o2) -> {
			double cost1 = getItemPrice(o1);
			double cost2 = getItemPrice(o2);
			if (accountMP) {
				int mp1 = Math.max(1, getMagicalPowerForItem(o1));
				int mp2 = Math.max(1, getMagicalPowerForItem(o2));
				cost1 /= cost1 != -1 ? mp1 : -1E-99;
				cost2 /= cost2 != -1 ? mp2 : -1E-99;
			}

			if (cost1 == -1 && cost2 == -1) return o1.compareTo(o2);
			if (cost1 == -1) return 1;
			if (cost2 == -1) return -1;

			if (cost1 < cost2) return -1;
			if (cost1 > cost2) return 1;

			return o1.compareTo(o2);
		};
	}

	private static int extractPageFromNavStack(ItemStack stack) {
		if (stack == null) return -1;
		String name = Utils.cleanColour(stack.getDisplayName());
		Matcher m = PAGE_NUM_PATTERN.matcher(name);
		if (m.find()) {
			try {
				return Integer.parseInt(m.group(1));
			} catch (NumberFormatException ignored) {}
		}
		NBTTagCompound tag = stack.getTagCompound();
		if (tag != null && tag.hasKey("display", 10)) {
			NBTTagCompound display = tag.getCompoundTag("display");
			if (display.hasKey("Lore", 9)) {
				NBTTagList lore = display.getTagList("Lore", 8);
				for (int i = 0; i < lore.tagCount(); i++) {
					String line = Utils.cleanColour(lore.getStringTagAt(i));
					Matcher lm = PAGE_NUM_PATTERN.matcher(line);
					if (lm.find()) {
						try {
							return Integer.parseInt(lm.group(1));
						} catch (NumberFormatException ignored) {}
					}
				}
			}
		}
		return -1;
	}

	@SubscribeEvent
	public void onGuiOpen(GuiOpenEvent event) {
		if (event.gui == null || !(event.gui instanceof GuiChest)) {
			resetCache();
			lastRenderMs = 0L;
			return;
		}
		try {
			ContainerChest cc = (ContainerChest) ((GuiChest) event.gui).inventorySlots;
			String name = cc.getLowerChestInventory().getDisplayName().getUnformattedText();
			if (name == null || !name.trim().startsWith("Accessory Bag") || name.contains("Thaumaturgy") || name.contains("Upgrades")) {
				resetCache();
				lastRenderMs = 0L;
			}
		} catch (Exception ignored) {
		}
	}

	private static int detectFakepixelPage(IInventory inv) {
		if (inv == null) return 1;
		int size = inv.getSizeInventory();
		if (size < 18) return 1;
		boolean hasPrev = false;
		boolean hasNext = false;
		int prevPageNum = -1;
		int nextPageNum = -1;

		// Scan the bottom navigation row of ANY chest size (27/36/45/54 slots)
		int navStart = Math.max(0, size - 9);
		int navMid = navStart + 4;
		for (int i = navStart; i < size; i++) {
			ItemStack st = inv.getStackInSlot(i);
			if (st == null) continue;
			String clean = normalizeName(st.getDisplayName());
			// NEVER treat "Go Back" / "Close" / "SkyBlock Menu" as page navigation!
			if (clean.contains("go back") || clean.equals("back") || clean.contains("close") || clean.contains("skyblock menu")) {
				continue;
			}
			if (clean.contains("previous page") || clean.contains("prev page") || clean.contains("last page")) {
				hasPrev = true;
				prevPageNum = extractPageFromNavStack(st);
			} else if (clean.contains("next page")) {
				hasNext = true;
				nextPageNum = extractPageFromNavStack(st);
			} else if (st.getItem() == Items.arrow || st.getItem() == Items.skull || clean.contains("page")) {
				int p = extractPageFromNavStack(st);
				if (p > 0) {
					if (i < navMid) {
						hasPrev = true;
						prevPageNum = p;
					} else if (i > navMid) {
						hasNext = true;
						nextPageNum = p;
					}
				} else if (i == navStart && (clean.contains("prev") || clean.contains("previous") || clean.contains("<-"))) {
					hasPrev = true;
				} else if (i == size - 1 && (clean.contains("next") || clean.contains("->"))) {
					hasNext = true;
				}
			}
		}

		if (prevPageNum > 0) return prevPageNum + 1;
		if (nextPageNum > 1) return nextPageNum - 1;
		if (!hasPrev) return 1;
		if (hasPrev && !hasNext) return Math.max(2, lastDetectedPage);
		return Math.max(2, lastDetectedPage);
	}

	private static boolean scanBagSlotsIntoMap(IInventory inv, int pageNumber) {
		boolean changed = false;
		int size = inv.getSizeInventory();
		int maxSlot = (size >= 18) ? Math.min(45, size - 9) : size;
		for (int i = 0; i < maxSlot; i++) {
			String slotKey = "p" + pageNumber + ":" + i;
			ItemStack stack = inv.getStackInSlot(i);
			if (stack != null && isAccessory(stack)) {
				ItemStack prev = slotAccessoryMap.get(slotKey);
				if (prev == null || !ItemStack.areItemStacksEqual(prev, stack)) {
					slotAccessoryMap.put(slotKey, stack);
					changed = true;
				}
			} else if (slotAccessoryMap.remove(slotKey) != null) {
				changed = true;
			}
		}
		for (int i = maxSlot; i < 45; i++) {
			if (slotAccessoryMap.remove("p" + pageNumber + ":" + i) != null) {
				changed = true;
			}
		}
		if (changed) {
			accessoryStacks = new HashSet<>(slotAccessoryMap.values());
			duplicates = null;
			missing = null;
			talismanCountRarity = null;
			totalStats = null;
		}
		return changed;
	}

	private static boolean inAccessoryBag = false;

	public static boolean isInAccessoryBag() {
		return inAccessoryBag && NotEnoughUpdates.INSTANCE.config.accessoryBag.enableOverlay;
	}

	public static void renderOverlay() {
		inAccessoryBag = false;
		offsetButtons = false;
		if (Minecraft.getMinecraft().currentScreen instanceof GuiChest) {
			GuiChest eventGui = (GuiChest) Minecraft.getMinecraft().currentScreen;
			ContainerChest cc = (ContainerChest) eventGui.inventorySlots;
			String containerName = cc.getLowerChestInventory().getDisplayName().getUnformattedText();
			if (containerName.trim().startsWith("Accessory Bag") && !containerName.contains("Thaumaturgy") &&
				!containerName.contains("Upgrades")) {
				inAccessoryBag = true;
				try {
					long now = System.currentTimeMillis();
					if (lastRenderMs > 0L && (now - lastRenderMs) > 10000L) {
						resetCache();
					}
					lastRenderMs = now;

					AccessorGuiContainer accessor = (AccessorGuiContainer) Minecraft.getMinecraft().currentScreen;
					int xSize = accessor.getXSize();
					int guiLeft = accessor.getGuiLeft();
					int guiTop = accessor.getGuiTop();

					if (slotAccessoryMap.isEmpty()) {
						ItemStack[] mainInv = Minecraft.getMinecraft().thePlayer.inventory.mainInventory;
						for (int idx = 0; idx < mainInv.length; idx++) {
							ItemStack stack = mainInv[idx];
							if (stack != null && isAccessory(stack)) {
								slotAccessoryMap.put("inv:" + idx, stack);
							}
						}
						accessoryStacks = new HashSet<>(slotAccessoryMap.values());
					}

					if (containerName.trim().contains("(")) {
						String first = containerName.trim().split("\\(")[1].split("/")[0];
						Integer currentPageNumber = Integer.parseInt(first);
						lastDetectedPage = currentPageNumber;
						boolean hasStack = false;
						if (Minecraft.getMinecraft().thePlayer.openContainer instanceof ContainerChest) {
							IInventory inv =
								((ContainerChest) Minecraft.getMinecraft().thePlayer.openContainer).getLowerChestInventory();
							scanBagSlotsIntoMap(inv, currentPageNumber);
							for (int i = 0; i < Math.min(45, inv.getSizeInventory()); i++) {
								if (inv.getStackInSlot(i) != null) {
									hasStack = true;
									break;
								}
							}
						}

						String second = containerName.trim().split("/")[1].split("\\)")[0];
						int secondInt = Integer.parseInt(second);

						if (hasStack) pagesVisited.add(currentPageNumber);
						else if (!pagesVisited.isEmpty() && !pagesVisited.contains(secondInt)) {
							pagesVisited.clear();
							pagesVisited = new HashSet<Integer>() {{
								for (int i = 1; i <= secondInt; i++) add(i);
							}};
						}

						if (secondInt > pagesVisited.size()) {
							drawPanelBackground(guiLeft + xSize + 4, guiTop, 168, 128);
							renderVisitOverlay(guiLeft + xSize + 3, guiTop);
							renderBgToggleButton(guiLeft + xSize + 3, guiTop);
							return;
						}
					} else {
						// Fakepixel Accessory Bag has no "(1/2)" in title: detect page from bottom nav arrows & scan live!
						if (Minecraft.getMinecraft().thePlayer.openContainer instanceof ContainerChest) {
							IInventory inv =
								((ContainerChest) Minecraft.getMinecraft().thePlayer.openContainer).getLowerChestInventory();
							int pageNum = detectFakepixelPage(inv);
							lastDetectedPage = pageNum;
							scanBagSlotsIntoMap(inv, pageNum);
							pagesVisited.add(pageNum);
						} else {
							pagesVisited.add(1);
						}
					}

					GlStateManager.disableLighting();
					offsetButtons = true;

					for (int i = 0; i <= Tabs.values().length - 1; i++) {
						if (i != currentTab.ordinal()) {
							drawTabBackground(guiLeft + xSize + 168, guiTop + 20 * i, 25, 22, false);
							RenderHelper.enableGUIStandardItemLighting();
							Utils.drawItemStack(TAB_STACKS[i], guiLeft + xSize + 168 + 5, guiTop + 20 * i + 3);
							restoreGuiGlState();
						}
					}

					RenderHelper.disableStandardItemLighting();
					GlStateManager.disableLighting();
					drawPanelBackground(guiLeft + xSize + 4, guiTop, 168, 128);

					if (pagesVisited.isEmpty()) {
						renderVisitOverlay(guiLeft + xSize + 3, guiTop);
						renderBgToggleButton(guiLeft + xSize + 3, guiTop);
						return;
					}

					drawTabBackground(guiLeft + xSize + 168, guiTop + 20 * currentTab.ordinal(), 28, 22, true);
					RenderHelper.enableGUIStandardItemLighting();
					Utils.drawItemStack(
						TAB_STACKS[currentTab.ordinal()],
						guiLeft + xSize + 168 + 8,
						guiTop + 20 * currentTab.ordinal() + 3
					);
					RenderHelper.disableStandardItemLighting();
					GlStateManager.disableLighting();
					GlStateManager.color(1, 1, 1, 1);

					fillDuplicates();

					switch (currentTab) {
						case TAB_BASIC:
							renderBasicOverlay(guiLeft + xSize + 3, guiTop);
							break;
						case TAB_TOTAL:
							renderTotalStatsOverlay(guiLeft + xSize + 3, guiTop);
							break;
						case TAB_DUP:
							renderDuplicatesOverlay(guiLeft + xSize + 3, guiTop);
							break;
						case TAB_MISSING:
							renderMissingOverlay(guiLeft + xSize + 3, guiTop);
					}
					renderBgToggleButton(guiLeft + xSize + 3, guiTop);
					if (dupe_highlight) {
						highlightDuplicates();
					}
				} catch (Exception e) {
					e.printStackTrace();
				} finally {
					restoreGuiGlState();
				}
				if (tooltipToDisplay != null) {
					Utils.drawHoveringText(tooltipToDisplay, mouseX(), mouseY(), eventGui.width, eventGui.height, -1);
					tooltipToDisplay = null;
					restoreGuiGlState();
				}
			}
		}
	}

	private static PlayerStats.Stats getStatForItem(
		ItemStack stack,
		HashMap<String, Pattern> patternMap,
		boolean addExtras
	) {
		String internalname = resolveAccessoryId(stack);
		NBTTagCompound tag = stack.getTagCompound();
		PlayerStats.Stats stats = new PlayerStats.Stats();

		if (tag != null) {
			NBTTagCompound display = tag.getCompoundTag("display");
			if (display.hasKey("Lore", 9)) {
				NBTTagList list = display.getTagList("Lore", 8);
				for (int i = 0; i < list.tagCount(); i++) {
					String line = list.getStringTagAt(i);
					for (Map.Entry<String, Pattern> entry : patternMap.entrySet()) {
						Matcher matcher = entry.getValue().matcher(Utils.cleanColour(line));
						if (matcher.find()) {
							try {
								float bonus = Float.parseFloat(matcher.group(1));
								stats.addStat(entry.getKey(), bonus);
							} catch (NumberFormatException ignored) {}
						}
					}
					if (line.startsWith(EnumChatFormatting.GRAY + "Current Bonus: ")) {
						for (Map.Entry<String, Pattern> entry : patternMap.entrySet()) {
							int idx = Arrays.asList(PlayerStats.defaultStatNames).indexOf(entry.getKey());
							if (idx < 0 || idx >= PlayerStats.defaultStatNamesPretty.length) continue;
							String prettyStatName = Utils.cleanColour(PlayerStats.defaultStatNamesPretty[idx]);
							if (line.contains(prettyStatName)) {
								try {
									float bonus = Float.parseFloat(
										line.split(prettyStatName)[0]
											.replaceAll("§7Current Bonus: §.", ""));
									stats.addStat(entry.getKey(), bonus);
								} catch (Exception ignored) {}
							}
						}
					}
				}
			}
		}

		if (!addExtras || internalname == null) return stats;

		if (internalname.equals("DAY_CRYSTAL") || internalname.equals("NIGHT_CRYSTAL")) {
			stats.addStat(PlayerStats.STRENGTH, 2.5f);
			stats.addStat(PlayerStats.DEFENCE, 2.5f);
		}
		return stats;
	}

	public static int checkItemType(ItemStack stack, boolean contains, String... typeMatches) {
		NBTTagCompound tag = stack.getTagCompound();
		if (tag != null) {
			NBTTagCompound display = tag.getCompoundTag("display");
			if (display.hasKey("Lore", 9)) {
				NBTTagList list = display.getTagList("Lore", 8);
				for (int i = list.tagCount() - 1; i >= 0; i--) {
					String clean = Utils.cleanColour(list.getStringTagAt(i)).trim().toUpperCase(Locale.US);
					for (String rarity : Utils.rarityArr) {
						for (int j = 0; j < typeMatches.length; j++) {
							if (contains) {
								if (clean.contains(rarity + " " + typeMatches[j])) {
									return j;
								} else if (clean.contains(rarity + " DUNGEON " + typeMatches[j])) {
									return j;
								}
							} else {
								if (clean.endsWith(rarity + " " + typeMatches[j])) {
									return j;
								} else if (clean.endsWith(rarity + " DUNGEON " + typeMatches[j])) {
									return j;
								}
							}
						}
					}
				}
			}
		}
		return -1;
	}

	private static int checkItemType(JsonArray lore, String... typeMatches) {
		if (lore == null) return -1;
		for (int i = lore.size() - 1; i >= 0; i--) {
			JsonElement el = lore.get(i);
			if (el == null || !el.isJsonPrimitive()) continue;
			String clean = Utils.cleanColour(el.getAsString()).trim().toUpperCase(Locale.US);

			for (String rarity : Utils.rarityArr) {
				for (int j = 0; j < typeMatches.length; j++) {
					if (clean.contains(rarity + " " + typeMatches[j]) ||
						clean.contains(rarity + " DUNGEON " + typeMatches[j])) {
						return j;
					}
				}
			}
		}
		return -1;
	}

	public static boolean isAccessory(ItemStack stack) {
		return checkItemType(stack, true, "ACCESSORY", "HATCESSORY") >= 0;
	}

	public static int getRarity(ItemStack stack) {
		if (stack == null) return -1;
		NBTTagCompound tag = stack.getTagCompound();
		if (tag != null) {
			NBTTagCompound display = tag.getCompoundTag("display");
			if (display.hasKey("Lore", 9)) {
				NBTTagList list = display.getTagList("Lore", 8);
				for (int i = list.tagCount() - 1; i >= 0; i--) {
					String rawLine = list.getStringTagAt(i);
					String clean = Utils.cleanColour(rawLine).trim().toUpperCase(Locale.US);
					// Check from highest index down so VERY SPECIAL matches before SPECIAL and UNCOMMON before COMMON
					for (int j = Utils.rarityArr.length - 1; j >= 0; j--) {
						String r = Utils.rarityArr[j];
						if (clean.contains(r + " ") || clean.endsWith(r)) {
							return j;
						}
					}
				}
			}
		}
		return -1;
	}

	public static double getItemPrice(String internal) {
		if (internal == null || internal.isEmpty()) return -1;
		APIManager.CraftInfo info = NotEnoughUpdates.INSTANCE.manager.auctionManager.getCraftCost(internal);
		double bin = NotEnoughUpdates.INSTANCE.manager.auctionManager.getLowestBin(internal);
		if (info == null) return bin;
		if (bin == -1) return info.craftCost;
		return Math.min(info.craftCost, bin);
	}

	public static ScaledResolution getScaledResolution() {
		return new ScaledResolution(Minecraft.getMinecraft());
	}

	public static int mouseX() {
		return Mouse.getX() / getScaledResolution().getScaleFactor();
	}

	public static int mouseY() {
		return getScaledResolution().getScaledHeight() - Mouse.getY() / getScaledResolution().getScaleFactor();
	}

	public static int getMagicalPowerForItem(String internal) {
		if (internal == null || internal.isEmpty()) return 0;
		int abi = 0;
		Map<String, JsonObject> allItems = NotEnoughUpdates.INSTANCE.manager.getItemInformation();
		JsonObject jsonStack = (allItems != null) ? allItems.get(internal) : null;
		if (jsonStack == null || !jsonStack.has("lore") || !jsonStack.get("lore").isJsonArray()) return 0;
		int rarity = Utils.getRarityFromLore(jsonStack.get("lore").getAsJsonArray());

		if ("HEGEMONY_ARTIFACT".equals(internal)) {
			switch (rarity) {
				case 4:
					return 16;
				case 5:
					return 22;
			}
		}

		if (internal != null && internal.contains("ABICASE")) {
			abi = getAbiphoneMagicPower();
		}

		int base = getMpFromRarity(rarity);
		return base > 0 ? (abi + base) : 0;
	}

	public static void renderButton(ItemStack stack, int x, int y, List<String> tooltip) {
		if (stack == null) return;
		loadBgStyleIfNeeded();
		if (isMinecraftBgStyle()) {
			GlStateManager.color(1, 1, 1, 1);
			Minecraft.getMinecraft().getTextureManager().bindTexture(accessory_bag_overlay);
			GlStateManager.disableLighting();
			Utils.drawTexturedRect(x, y, 17, 17, 168f / 196f, 184f / 196f, 112f / 128f, 1f, GL11.GL_NEAREST); // slot
		} else {
			drawStyledRect(x, y, 17, 17, 0x66000000, getPanelBorderColor(), false);
		}
		RenderHelper.enableGUIStandardItemLighting();
		Minecraft.getMinecraft().getRenderItem().renderItemIntoGUI(stack, x, y); // item
		restoreGuiGlState();
		if (new Rectangle(x, y, 16, 16).contains(mouseX(), mouseY())) {
			Utils.drawHoveringText(
				tooltip,
				mouseX(), mouseY(),
				getScaledResolution().getScaledWidth(),
				getScaledResolution().getScaledHeight(),
				-1
			);
			restoreGuiGlState();
		}
	}

	public static void highlightDuplicates() {
		if (duplicates == null || duplicates.isEmpty()) return;
		AccessorGuiContainer accessor = (AccessorGuiContainer) Minecraft.getMinecraft().currentScreen;
		int guiLeft = accessor.getGuiLeft();
		int guiTop = accessor.getGuiTop();

		Set<String> dupeNames = new HashSet<>();
		for (ItemStack d : duplicates) {
			if (d != null) dupeNames.add(d.getDisplayName());
		}

		for (Slot slot : Minecraft.getMinecraft().thePlayer.openContainer.inventorySlots) {
			ItemStack stack = slot.getStack();
			if (stack != null && isAccessory(stack)) {
				String resolvedId = resolveAccessoryId(stack);
				if (!dupe_showPersonal && resolvedId != null && resolvedId.matches("PERSONAL_(DELETOR|COMPACTOR)_[0-9]+")) continue;
				if (dupeNames.contains(stack.getDisplayName())) {
					GlStateManager.translate(0, 0, 50);
					GuiScreen.drawRect(
						guiLeft + slot.xDisplayPosition,
						guiTop + slot.yDisplayPosition,
						guiLeft + slot.xDisplayPosition + 16,
						guiTop + slot.yDisplayPosition + 16,
						0xBBFF0000
					);
					GlStateManager.translate(0, 0, -50);
				}
			}
		}
		restoreGuiGlState();
	}

	public static void fillDuplicates() {
		if (duplicates != null) return;
		duplicates = new HashSet<>();

		JsonObject misc = getMiscJson();
		JsonObject talisman_upgrades = (misc != null && misc.has("talisman_upgrades"))
			? misc.get("talisman_upgrades").getAsJsonObject()
			: null;

		ArrayList<String> duplicatesIDs = new ArrayList<>();
		Set<String> prevKeys = new HashSet<>();
		Map<String, ItemStack> firstByKey = new HashMap<>();

		for (ItemStack stack : accessoryStacks) {
			if (stack == null) continue;
			String internalname = resolveAccessoryId(stack);
			String key = (internalname != null && !internalname.isEmpty())
				? internalname
				: ("name:" + normalizeName(stack.getDisplayName()));

			if (prevKeys.contains(key)) {
				duplicates.add(stack);
				ItemStack first = firstByKey.get(key);
				if (first != null) duplicates.add(first);
				if (internalname != null) duplicatesIDs.add(internalname);
				continue;
			}
			prevKeys.add(key);
			firstByKey.put(key, stack);

			if (internalname != null && talisman_upgrades != null && talisman_upgrades.has(internalname)) {
				JsonArray upgrades = talisman_upgrades.get(internalname).getAsJsonArray();
				for (ItemStack stack2 : accessoryStacks) {
					if (stack != stack2 && stack2 != null) {
						String internalname2 = resolveAccessoryId(stack2);
						if (internalname2 == null || internalname2.isEmpty()) continue;
						boolean toAdd = false;
						ArrayList<String> upgradeIDs = new ArrayList<>();
						for (int j = 0; j < upgrades.size(); j++) {
							String upgrade = upgrades.get(j).getAsString();
							upgradeIDs.add(upgrade);
							if (internalname2.equals(upgrade)) {
								duplicates.add(stack);
								toAdd = true;
							}
						}
						if (toAdd) duplicatesIDs.addAll(upgradeIDs);
					}
				}
			}
		}

		if (!duplicatesIDs.isEmpty()) {
			for (ItemStack accessoryStack : accessoryStacks) {
				String internalID = resolveAccessoryId(accessoryStack);
				if (internalID != null && duplicatesIDs.contains(internalID)) {
					duplicates.add(accessoryStack);
				}
			}
		}
	}

	public static void renderAccessoryHover(Rectangle rect, ItemStack stack) {
		if (rect.contains(mouseX(), mouseY())) {
			String internal = resolveAccessoryId(stack);
			tooltipToDisplay = Arrays.asList(
				stack.getDisplayName().replace("*", ""),
				"",
				"§eClick to learn more!",
				"§eCtrl+Click to search on ah!"
			);
			handleAccessoryClick(stack, internal);
		}
	}

	public static void handleAccessoryClick(ItemStack stack, String internal) {
		if (Mouse.isButtonDown(0) && internal != null) {
			if (!Keyboard.isKeyDown(Keyboard.KEY_LCONTROL)) {
				if (!NotEnoughUpdates.INSTANCE.manager.displayGuiItemRecipe(internal)) {
					NEUOverlay.getTextField().setText("id:" + internal);
					NotEnoughUpdates.INSTANCE.overlay.updateSearch();
					NotEnoughUpdates.INSTANCE.overlay.setSearchBarFocus(true);
				}
			} else {
				String displayname = Utils.cleanColour(stack.getDisplayName());
				NotEnoughUpdates.INSTANCE.trySendCommand("/ahs " + displayname.replace("*", ""));
			}
		}
	}

	public static boolean hasConsumedRiftPrism() {
		NEUConfig.HiddenProfileSpecific profileSpecific = NotEnoughUpdates.INSTANCE.config.getProfileSpecific();
		if (profileSpecific == null) return false;
		try {
			JsonObject profileInfo = GuiProfileViewer.getSelectedProfile().getProfileJson();
			if (profileInfo.has("rift") && profileInfo.getAsJsonObject("rift").has("access")) {
				profileSpecific.hasConsumedRiftPrism = profileInfo.getAsJsonObject(
					"rift").getAsJsonObject("access").has("consumed_prism");
			}
		} catch (NullPointerException ignored) {
		}
		return profileSpecific.hasConsumedRiftPrism;
	}

	public static int getAbiphoneMagicPower() {
		NEUConfig.HiddenProfileSpecific profileSpecific = NotEnoughUpdates.INSTANCE.config.getProfileSpecific();
		if (profileSpecific == null) return 0;
		try {
			JsonObject profileInfo = GuiProfileViewer.getSelectedProfile().getProfileJson();
			if (profileInfo.has("nether_island_player_data")) {
				JsonObject data = profileInfo.get("nether_island_player_data").getAsJsonObject();
				if (data.has("abiphone") && data.get("abiphone").getAsJsonObject().has("active_contacts")) { // BatChest
					int contact = data.get("abiphone").getAsJsonObject().get("active_contacts").getAsJsonArray().size();
					profileSpecific.abiphoneMagicPower = contact / 2;
				}
			}
		} catch (NullPointerException ignored) {
		}
		return profileSpecific.abiphoneMagicPower;
	}

	private static void playPressSound() {
		if (NotEnoughUpdates.INSTANCE.config.misc.guiButtonClicks) Utils.playPressSound();
	}
}
// McQueen bundle 2026-12-15
