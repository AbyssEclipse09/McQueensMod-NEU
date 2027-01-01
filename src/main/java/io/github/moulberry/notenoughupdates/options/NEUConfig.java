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

package io.github.moulberry.notenoughupdates.options;

import com.google.common.collect.Lists;
import com.google.gson.JsonObject;
import com.google.gson.annotations.Expose;
import io.github.moulberry.moulconfig.Config;
import io.github.moulberry.moulconfig.Social;
import io.github.moulberry.moulconfig.annotations.Category;
import io.github.moulberry.moulconfig.gui.MoulConfigEditor;
import io.github.moulberry.notenoughupdates.NotEnoughUpdates;
import io.github.moulberry.notenoughupdates.core.config.GuiPositionEditor;
import io.github.moulberry.notenoughupdates.core.config.Position;
import io.github.moulberry.notenoughupdates.dungeons.GuiDungeonMapEditor;
import io.github.moulberry.notenoughupdates.miscfeatures.FairySouls;
import io.github.moulberry.notenoughupdates.miscfeatures.HotmDesires;
import io.github.moulberry.notenoughupdates.miscfeatures.IQTest;
import io.github.moulberry.notenoughupdates.miscgui.GuiEnchantColour;
import io.github.moulberry.notenoughupdates.miscgui.GuiInvButtonEditor;
import io.github.moulberry.notenoughupdates.miscgui.NEUOverlayPlacements;
import io.github.moulberry.notenoughupdates.miscgui.customtodos.CustomTodo;
import io.github.moulberry.notenoughupdates.options.customtypes.NEUDebugFlag;
import io.github.moulberry.notenoughupdates.options.separatesections.AHGraph;
import io.github.moulberry.notenoughupdates.options.separatesections.AHTweaks;
import io.github.moulberry.notenoughupdates.options.separatesections.About;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenAlertsConfig;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenAssistantConfig;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenCommandsConfig;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenCustomizerConfig;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenGardenConfig;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenGemstoneRoutesConfig;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenHollowsConfig;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenHudConfig;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenNavigationConfig;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenQolConfig;
import io.github.moulberry.notenoughupdates.options.separatesections.McQueenRoutesConfig;
import io.github.moulberry.notenoughupdates.options.separatesections.AccessoryBag;
import io.github.moulberry.notenoughupdates.options.separatesections.ApiData;
import io.github.moulberry.notenoughupdates.options.separatesections.BazaarTweaks;
import io.github.moulberry.notenoughupdates.options.separatesections.Calendar;
import io.github.moulberry.notenoughupdates.options.separatesections.CustomArmour;
import io.github.moulberry.notenoughupdates.options.separatesections.DungeonMapConfig;
import io.github.moulberry.notenoughupdates.options.separatesections.Dungeons;
import io.github.moulberry.notenoughupdates.options.separatesections.Enchanting;
import io.github.moulberry.notenoughupdates.options.separatesections.Fishing;
import io.github.moulberry.notenoughupdates.options.separatesections.Garden;
import io.github.moulberry.notenoughupdates.options.separatesections.ImprovedSBMenu;
import io.github.moulberry.notenoughupdates.options.separatesections.InventoryButtons;
import io.github.moulberry.notenoughupdates.options.separatesections.ItemOverlays;
import io.github.moulberry.notenoughupdates.options.separatesections.Itemlist;
import io.github.moulberry.notenoughupdates.options.separatesections.LocationEdit;
import io.github.moulberry.notenoughupdates.options.separatesections.Mining;
import io.github.moulberry.notenoughupdates.options.separatesections.MinionHelper;
import io.github.moulberry.notenoughupdates.options.separatesections.Misc;
import io.github.moulberry.notenoughupdates.options.separatesections.MiscOverlays;
import io.github.moulberry.notenoughupdates.options.separatesections.Museum;
import io.github.moulberry.notenoughupdates.options.separatesections.Notifications;
import io.github.moulberry.notenoughupdates.options.separatesections.PetOverlay;
import io.github.moulberry.notenoughupdates.options.separatesections.ProfileViewer;
import io.github.moulberry.notenoughupdates.options.separatesections.RecipeTweaks;
import io.github.moulberry.notenoughupdates.options.separatesections.SkillOverlays;
import io.github.moulberry.notenoughupdates.options.separatesections.SlayerOverlay;
import io.github.moulberry.notenoughupdates.options.separatesections.SlotLocking;
import io.github.moulberry.notenoughupdates.options.separatesections.StorageGUI;
import io.github.moulberry.notenoughupdates.options.separatesections.Toolbar;
import io.github.moulberry.notenoughupdates.options.separatesections.TooltipTweaks;
import io.github.moulberry.notenoughupdates.options.separatesections.TradeMenu;
import io.github.moulberry.notenoughupdates.options.separatesections.WardrobeKeybinds;
import io.github.moulberry.notenoughupdates.options.separatesections.WorldConfig;
import io.github.moulberry.notenoughupdates.overlays.MiningOverlay;
import io.github.moulberry.notenoughupdates.overlays.OverlayManager;
import io.github.moulberry.notenoughupdates.overlays.TextOverlay;
import io.github.moulberry.notenoughupdates.util.NotificationHandler;
import io.github.moulberry.notenoughupdates.util.SBInfo;
import io.github.moulberry.notenoughupdates.util.Utils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.ClientCommandHandler;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class NEUConfig extends Config {
	public void editOverlay() {
		final LinkedHashMap<TextOverlay, Position> overlayPositions = new LinkedHashMap<TextOverlay, Position>();
		for (TextOverlay overlay : OverlayManager.textOverlays) {
			overlayPositions.put(overlay, overlay.getPosition());
		}
		GuiScreen savedGui = Minecraft.getMinecraft().currentScreen;
		Minecraft.getMinecraft().displayGuiScreen(new GuiPositionEditor(overlayPositions, () -> {
		}, () -> NotEnoughUpdates.INSTANCE.openGui = savedGui));
	}

	public static GuiScreen editOverlayForCommand() {
		final LinkedHashMap<TextOverlay, Position> overlayPositions = new LinkedHashMap<TextOverlay, Position>();
		for (TextOverlay overlay : OverlayManager.textOverlays) {
			overlayPositions.put(overlay, overlay.getPosition());
		}
		return new GuiPositionEditor(overlayPositions, () -> {
		}, () -> {
		});
	}

	@Override
	public void saveNow() {
		NotEnoughUpdates.INSTANCE.saveConfig();
	}

	private Social social(String name, String iconName, String link) {
		return new Social() {
			@Override
			public void onClick() {
				Utils.openUrl(link);
			}

			@Override
			public List<String> getTooltip() {
				return Arrays.asList(name, "§7Open " + link);
			}

			@Override
			public ResourceLocation getIcon() {
				return new ResourceLocation("notenoughupdates:social/" + iconName + ".png");
			}
		};
	}

	@Override
	public List<Social> getSocials() {
		return Arrays.asList(
			social("NotEnoughUpdates (LGPL-3.0)", "github", "https://github.com/NotEnoughUpdates/NotEnoughUpdates")
		);
	}

	@Override
	public String getTitle() {
		return "§6McQueen's mod §b[Fakepixel] §ev1.2.1";
	}

	@Override
	public void executeRunnable(int runnableId) {
		String activeConfigCategory = null;
		if (Minecraft.getMinecraft().currentScreen instanceof io.github.moulberry.moulconfig.gui.GuiScreenElementWrapper) {
			io.github.moulberry.moulconfig.gui.GuiScreenElementWrapper wrapper =
				(io.github.moulberry.moulconfig.gui.GuiScreenElementWrapper) Minecraft.getMinecraft().currentScreen;
			if (wrapper.element instanceof MoulConfigEditor) {
				activeConfigCategory = ((MoulConfigEditor) wrapper.element).getSelectedCategory();
			}
		}

		switch (runnableId) {
			case -1:
				return;
			case 0:
				GuiScreen savedGui = Minecraft.getMinecraft().currentScreen;
				NotEnoughUpdates.INSTANCE.openGui = new GuiDungeonMapEditor(() -> {
					NotEnoughUpdates.INSTANCE.openGui = savedGui;
				});
				return;
			case 1:
			case 4:
				editOverlay();
				return;
			case 6:
				NotEnoughUpdates.INSTANCE.openGui = new NEUOverlayPlacements();
				return;
			case 7:
				NotEnoughUpdates.INSTANCE.openGui = new GuiInvButtonEditor();
				return;
			case 8:
				NotEnoughUpdates.INSTANCE.openGui = new GuiEnchantColour();
				return;
			case 12:
				executeRunnableCommand("/dn");
				return;
			case 13:
				executeRunnableCommand("/pv");
				return;
			case 15:
				String command = NotEnoughUpdates.INSTANCE.config.misc.fariySoul ? "/neusouls on" : "/neusouls off";
				executeRunnableCommand(command);
				return;
			case 16:
				executeRunnableCommand("/neusouls clear");
				return;
			case 17:
				executeRunnableCommand("/neusouls unclear");
				return;
			case 20:
				FairySouls.getInstance().setTrackFairySouls(NotEnoughUpdates.INSTANCE.config.misc.trackFairySouls);
				return;
			case 21:
				NotEnoughUpdates.INSTANCE.overlay.updateSearch();
				return;
			case 22:
				NotEnoughUpdates.INSTANCE.manager
					.userFacingRepositoryReload()
					.thenAccept(strings ->
						NotificationHandler.displayNotification(strings, true, true));
				Minecraft.getMinecraft().displayGuiScreen(null);
				return;
			case 23:
				NotEnoughUpdates.INSTANCE.config.apiData.repoUser = "NotEnoughUpdates";
				NotEnoughUpdates.INSTANCE.config.apiData.repoName = "NotEnoughUpdates-REPO";
				NotEnoughUpdates.INSTANCE.config.apiData.repoBranch = ApiData.CLASSIC_189_COMMIT;
				return;
			case 26:
				OverlayManager.powderGrindingOverlay.reset();
				return;
			case 27:
				IQTest.testIQ();
				return;
			case 28:
				executeRunnableCommand("/neuresetslotlocking");
				return;
			default:
				System.err.printf("Unknown runnableId = %d in category %s%n", runnableId, activeConfigCategory);
		}
	}

	/**
	 * Adds a check for the player being in a world before executing the given command
	 */
	private void executeRunnableCommand(String command) {
		if (Minecraft.getMinecraft().thePlayer == null) {
			System.err.println("Command (" + command + ") not executed since you are not in a world.");
			return;
		}
		ClientCommandHandler.instance.executeCommand(Minecraft.getMinecraft().thePlayer, command);
	}

	@Expose
	@Category(
		name = "About",
		desc = ""
	)
	public About about = new About();

	@Expose
	@Category(
		name = "Mining & Crystal Hollows",
		desc = "Crystal Hollows Beacons, Wishing Compass, Metal Detector, Scanners, 4-Quadrant Map, Checklist & Powder Trackers"
	)
	public McQueenHollowsConfig mcqueenHollows = new McQueenHollowsConfig();

	@Expose
	@Category(
		name = "Navigation & Waypoints",
		desc = "Waypoints, Target Tracer Line & Open-Cave 3D Visual Pathfinder"
	)
	public McQueenNavigationConfig mcqueenNavigation = new McQueenNavigationConfig();

	@Expose
	@Category(
		name = "Gemstone Mining Routes",
		desc = "Permanent Clipboard-Imported Gemstone Mining Routes (/mq gr & /gr)"
	)
	public McQueenGemstoneRoutesConfig mcqueenGemstoneRoutes = new McQueenGemstoneRoutesConfig();

	@Expose
	@Category(
		name = "Manual Path Recorder",
		desc = "Walk-Recorded Custom Paths for Crystal Hollows, SkyBlock & The Garden (/mq r)"
	)
	public McQueenRoutesConfig mcqueenRoutes = new McQueenRoutesConfig();

	@Expose
	@Category(
		name = "Farming & Garden",
		desc = "Garden Yaw & Pitch Display, All-Crop Profit Tracker & Pest/Visitor/Limbo Alarms"
	)
	public McQueenGardenConfig mcqueenGarden = new McQueenGardenConfig();

	@Expose
	@Category(
		name = "Heads-Up Displays & Layout",
		desc = "Touch Layout Editor (/mq hud), 1-Tap Activity Presets, Status Bars, Craft Goals & Pickup Log"
	)
	public McQueenHudConfig mcqueenHud = new McQueenHudConfig();

	@Expose
	@Category(
		name = "AI Companion & Romantic Chat",
		desc = "Personal Companion (/c, /mq ai), 18+ Non-Repeating Romantic Messages, Profile Scanner & Live Gemini AI"
	)
	public McQueenAssistantConfig mcqueenAssistant = new McQueenAssistantConfig();

	@Expose
	@Category(
		name = "Visuals & Performance",
		desc = "Global Enchantment Glint, Android Tooltips, Low-Fire, Block Outline, Time/Weather, Sound Muter & Battery Saver"
	)
	public McQueenQolConfig mcqueenQol = new McQueenQolConfig();

	@Expose
	@Category(
		name = "Alerts, Chat & Drop Journal",
		desc = "Custom Chat Keyword Pings, Chat Spam Compactor, Compact Damage Numbers & Personal Rare Drop Journal"
	)
	public McQueenAlertsConfig mcqueenAlerts = new McQueenAlertsConfig();

	@Expose
	@Category(
		name = "Item Customizer & Tools",
		desc = "Item Customizer (/mq cust), Custom Enchantment Colors (/neuec), Potion Effect Hider & Recipe Repository Sync"
	)
	public McQueenCustomizerConfig mcqueenCustomizer = new McQueenCustomizerConfig();

	@Expose
	@Category(
		name = "Commands Reference",
		desc = "All McQueen's mod [Fakepixel] v1.2.1 commands with usage and 1-tap Copy or Run buttons"
	)
	public McQueenCommandsConfig mcqueenCommands = new McQueenCommandsConfig();

	@Expose
	public Misc misc = new Misc();

	@Expose
	public LocationEdit locationedit = new LocationEdit();

	@Expose
	public Notifications notifications = new Notifications();

	@Expose
	@Category(
		name = "Item List",
		desc = "Item List"
	)
	public Itemlist itemlist = new Itemlist();

	@Expose
	@Category(
		name = "Toolbar",
		desc = "Toolbar"
	)
	public Toolbar toolbar = new Toolbar();

	@Expose
	@Category(
		name = "Inventory Buttons",
		desc = "Inventory Buttons"
	)
	public InventoryButtons inventoryButtons = new InventoryButtons();

	@Expose
	@Category(
		name = "Slot Locking",
		desc = "Slot Locking"
	)
	public SlotLocking slotLocking = new SlotLocking();

	@Expose
	public TooltipTweaks tooltipTweaks = new TooltipTweaks();

	@Expose
	public ItemOverlays itemOverlays = new ItemOverlays();

	@Expose
	public SkillOverlays skillOverlays = new SkillOverlays();

	@Expose
	public MiscOverlays miscOverlays = new MiscOverlays();

	@Expose
	public SlayerOverlay slayerOverlay = new SlayerOverlay();

	@Expose
	public StorageGUI storageGUI = new StorageGUI();

	@Expose
	public Dungeons dungeons = new Dungeons();

	@Expose
	public Enchanting enchantingSolvers = new Enchanting();

	@Expose
	public Mining mining = new Mining();

	@Expose
	public Fishing fishing = new Fishing();

	@Expose
	public Garden garden = new Garden();

	@Expose
	public ImprovedSBMenu improvedSBMenu = new ImprovedSBMenu();

	@Expose
	public CustomArmour customArmour = new CustomArmour();

	@Expose
	public Calendar calendar = new Calendar();

	@Expose
	public TradeMenu tradeMenu = new TradeMenu();

	@Expose
	public PetOverlay petOverlay = new PetOverlay();

	@Expose
	public WorldConfig world = new WorldConfig();

	@Expose
	public AHTweaks ahTweaks = new AHTweaks();

	@Expose
	public BazaarTweaks bazaarTweaks = new BazaarTweaks();

	@Expose
	public RecipeTweaks recipeTweaks = new RecipeTweaks();

	@Expose
	public AHGraph ahGraph = new AHGraph();

	@Expose
	public WardrobeKeybinds wardrobeKeybinds = new WardrobeKeybinds();

	@Expose
	public AccessoryBag accessoryBag = new AccessoryBag();

	@Expose
	public Museum museum = new Museum();

	@Expose
	public ProfileViewer profileViewer = new ProfileViewer();

	@Expose
	public MinionHelper minionHelper = new MinionHelper();

	@Expose
	public ApiData apiData = new ApiData();

	@Expose
	public LegacyApiKey apiKey = null;

	public static class LegacyApiKey {
		// Blame Ironmoon for this (still better than my idea tho)
		@Expose
		public String apiKey = null;
	}

	@Expose
	public Hidden hidden = new Hidden();

	@Expose
	public DungeonMapConfig dungeonMap = new DungeonMapConfig();

	public static class Hidden {
		@Expose
		public List<CustomTodo> customTodos = new ArrayList<>();
		@Expose
		public HashMap<String, NEUConfig.HiddenProfileSpecific> profileSpecific = new HashMap<>();
		@Expose
		public HashMap<String, NEUConfig.HiddenLocationSpecific> locationSpecific = new HashMap<>();
		@Expose
		public List<NEUConfig.InventoryButton> inventoryButtons = createDefaultInventoryButtons();

		@Expose
		public EnumSet<NEUDebugFlag> debugFlags = EnumSet.noneOf(NEUDebugFlag.class);
		@Expose
		public boolean cacheRenderedItempane = true;
		@Expose
		public String overlaySearchBar = "";
		@Expose
		public String overlayQuickCommand = "";
		@Expose
		public boolean dev = false;
		@Expose
		public boolean loadedModBefore = false;
		@Expose
		public String selectedCape = null;
		@Expose
		public int compareMode = 0;
		@Expose
		public String customUserAgent = null;
		@Expose
		public int sortMode = 0;
		@Expose
		public ArrayList<Boolean> compareAscending = Lists.newArrayList(true, true, true);
		@Expose
		public ArrayList<String> favourites = new ArrayList<>();
		@Expose
		public ArrayList<String> previousAuctionSearches = new ArrayList<>();
		@Expose
		public ArrayList<String> previousBazaarSearches = new ArrayList<>();
		@Expose
		public ArrayList<String> previousProfileSearches = new ArrayList<>();
		@Expose
		public ArrayList<String> previousRecipeSearches = new ArrayList<>();
		@Expose
		public ArrayList<String> eventFavourites = new ArrayList<>();
		@Expose
		public ArrayList<String> quickCommands = createDefaultQuickCommands();
		@Expose
		public ArrayList<String> enchantColours = createDefaultEnchantColours();
		@Expose
		public Set<String> dynamicLightItems = new HashSet<>();

		@Expose
		public boolean firstTimeSearchFocus = true;

		//These config options were added due to a graphical bug that caused the player to be unable to see the screen
		@Expose
		public boolean disableBrokenCapes = false;

		//Ery wanted to texture himself because its ery
		@Expose
		public boolean npcRetextureOnSelf = false;

		@Expose
		public boolean hasOpenedWaypointMenu = false;

		@Expose
		public String externalEditor = null;

		@Expose
		public boolean disableClientSideSearch = false;

	}

	public static ArrayList<String> createDefaultEnchantColours() {
		return Lists.newArrayList(
			"[a-zA-Z\\- ]+:\u003e:9:6:0",
			"[a-zA-Z\\- ]+:\u003e:6:c:0",
			"[a-zA-Z\\- ]+:\u003e:5:5:0",
			"Experience:\u003e:3:5:0",
			"Life Steal:\u003e:3:5:0",
			"Scavenger:\u003e:3:5:0",
			"Looting:\u003e:3:5:0"
		);
	}

	private static ArrayList<String> createDefaultQuickCommands() {
		return new ArrayList<String>() {{
			add(
				"/warp home:Warp Home:eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvYzljODg4MWU0MjkxNWE5ZDI5YmI2MWExNmZiMjZkMDU5OTEzMjA0ZDI2NWRmNWI0MzliM2Q3OTJhY2Q1NiJ9fX0=");
			add(
				"/warp hub:Warp Hub:eyJ0aW1lc3RhbXAiOjE1NTkyMTU0MTY5MDksInByb2ZpbGVJZCI6IjQxZDNhYmMyZDc0OTQwMGM5MDkwZDU0MzRkMDM4MzFiIiwicHJvZmlsZU5hbWUiOiJNZWdha2xvb24iLCJzaWduYXR1cmVSZXF1aXJlZCI6dHJ1ZSwidGV4dHVyZXMiOnsiU0tJTiI6eyJ1cmwiOiJodHRwOi8vdGV4dHVyZXMubWluZWNyYWZ0Lm5ldC90ZXh0dXJlL2Q3Y2M2Njg3NDIzZDA1NzBkNTU2YWM1M2UwNjc2Y2I1NjNiYmRkOTcxN2NkODI2OWJkZWJlZDZmNmQ0ZTdiZjgifX19");
			add(
				"/warp dungeon_hub:Dungeon Hub:eyJ0aW1lc3RhbXAiOjE1Nzg0MDk0MTMxNjksInByb2ZpbGVJZCI6IjQxZDNhYmMyZDc0OTQwMGM5MDkwZDU0MzRkMDM4MzFiIiwicHJvZmlsZU5hbWUiOiJNZWdha2xvb24iLCJzaWduYXR1cmVSZXF1aXJlZCI6dHJ1ZSwidGV4dHVyZXMiOnsiU0tJTiI6eyJ1cmwiOiJodHRwOi8vdGV4dHVyZXMubWluZWNyYWZ0Lm5ldC90ZXh0dXJlLzliNTY4OTViOTY1OTg5NmFkNjQ3ZjU4NTk5MjM4YWY1MzJkNDZkYjljMWIwMzg5YjhiYmViNzA5OTlkYWIzM2QiLCJtZXRhZGF0YSI6eyJtb2RlbCI6InNsaW0ifX19fQ==");
			add("/craft:Crafting Table:CRAFTING_TABLE");
			add("/storage:Storage:CHEST");
			add("/wardrobe:Wardrobe:LEATHER_CHESTPLATE");
			add("/pets:Pets:BONE");
			add("/bz:Bazaar:GOLD_BARDING");
		}};
	}

	public @Nullable HiddenProfileSpecific getProfileSpecific() {
		if (SBInfo.getInstance().currentProfile == null) {
			return null;
		}
		return hidden.profileSpecific.computeIfAbsent(
			SBInfo.getInstance().currentProfile,
			k -> new HiddenProfileSpecific()
		);
	}

	public static class HiddenProfileSpecific {

		@Expose
		public long godPotionDuration = 0L;
		@Expose
		public long puzzlerCompleted = 0L;
		@Expose
		public long firstCakeAte = 0L;
		@Expose
		public long fetchurCompleted = 0L;
		@Expose
		public long commissionsCompleted = 0L;
		@Expose
		public long lastFreeRiftInfusionApplied = 0L;
		@Expose
		public long experimentsCompleted = 0L;
		@Expose
		public long cookieBuffRemaining = 0L;
		@Expose
		public List<MiningOverlay.ForgeItem> forgeItems = new ArrayList<>();

		@Expose
		public Map<String, HotmDesires.Desire> hotmDesires = new HashMap<>();

		@Expose
		public int commissionMilestone = 0;

		@Expose
		public HashMap<String, Boolean> automatonParts = new HashMap<String, Boolean>() {{
			put("Electron Transmitter", false);
			put("FTX 3070", false);
			put("Robotron Reflector", false);
			put("Superlite Motor", false);
			put("Control Switch", false);
			put("Synthetic Heart", false);
		}};

		@Expose
		public HashMap<String, Boolean> divanMinesParts = new HashMap<String, Boolean>() {{
			put("Scavenged Lapis Sword", false);
			put("Scavenged Golden Hammer", false);
			put("Scavenged Diamond Axe", false);
			put("Scavenged Emerald Hammer", false);
		}};

		@Expose
		public HashMap<String, Integer> crystals = new HashMap<String, Integer>() {{
			put("Jade", 0);
			put("Amber", 0);
			put("Amethyst", 0);
			put("Sapphire", 0);
			put("Topaz", 0);
		}};
		@Expose
		public long dailyGemstonePowderCompleted = 0L;
		@Expose
		public long dailyMithrilPowerCompleted = 0L;
		@Expose
		public Set<String> nonUnlockedWarpScrolls = new HashSet<>();
		@Expose
		public long dailyHeavyPearlCompleted = 0L;
		@Expose
		public long questBoardCompleted = 0L;
		@Expose
		public long dailyShopLimitCompleted = 0L;
		@Expose
		public HashMap<Integer, JsonObject> savedEquipment = new HashMap<>();
		@Expose
		public int magicalPower = 0;

		@Expose
		public int chestCount = 0;

		@Expose
		public int openedChestCount = 0;

		@Expose
		public int mithrilPowderFound = 0;

		@Expose
		public int gemstonePowderFound = 0;

		@Expose
		public List<String> abiphoneFavouriteContacts = new ArrayList<>();

		@Expose
		public boolean abiphoneShowOnlyFavourites = false;

		@Expose
		public Map<String, Integer> hotmTree = new HashMap<>();

		@Expose
		public boolean hasConsumedRiftPrism = false;

		@Expose
		public int abiphoneMagicPower = 0;

	}

	public HiddenLocationSpecific getLocationSpecific() {
		String location = SBInfo.getInstance().getLocation();
		if (location == null || location.isEmpty()) {
			return null;
		}

		return getLocationSpecific(location);
	}

	public HiddenLocationSpecific getLocationSpecific(String location) {
		return hidden.locationSpecific.computeIfAbsent(location, k -> new HiddenLocationSpecific());
	}

	public static class HiddenLocationSpecific {
		@Expose
		public Map<String, Integer> commissionMaxes = new HashMap<>();
	}

	public static List<InventoryButton> createDefaultInventoryButtons() {
		return new ArrayList<InventoryButton>() {{
			//Below crafting
			add(new InventoryButton(87, 63, null, true, false, false, 0, ""));
			add(new InventoryButton(87 + 21, 63, null, true, false, false, 0, ""));
			add(new InventoryButton(87 + 21 * 2, 63, null, true, false, false, 0, ""));
			add(new InventoryButton(87 + 21 * 3, 63, null, true, false, false, 0, ""));

			//Above crafting
			add(new InventoryButton(87, 5, null, true, false, false, 0, ""));
			add(new InventoryButton(87 + 21, 5, null, true, false, false, 0, ""));
			add(new InventoryButton(87 + 21 * 2, 5, null, true, false, false, 0, ""));
			add(new InventoryButton(87 + 21 * 3, 5, null, true, false, false, 0, ""));

			//Crafting square
			add(new InventoryButton(87, 25, null, true, false, false, 0, ""));
			add(new InventoryButton(87 + 18, 25, null, true, false, false, 0, ""));
			add(new InventoryButton(87, 25 + 18, null, true, false, false, 0, ""));
			add(new InventoryButton(87 + 18, 25 + 18, null, true, false, false, 0, ""));

			//Crafting result
			add(new InventoryButton(143, 35, null, true, false, false, 0, ""));

			//Player menu area
			add(new InventoryButton(60, 8, null, true, false, false, 0, ""));
			add(new InventoryButton(60, 60, null, true, false, false, 0, ""));
			add(new InventoryButton(26, 8, null, true, false, false, 0, ""));
			add(new InventoryButton(26, 60, null, true, false, false, 0, ""));

			//Right side
			for (int i = 0; i < 8; i++) {
				int y = 2 + 20 * i;
				if (y < 80) {
					add(new InventoryButton(2, 2 + 20 * i, null, false, true, false, 0, ""));
				} else {
					add(new InventoryButton(2, 2 + 20 * i - 166, null, false, true, true, 0, ""));
				}
			}

			//Top side
			for (int i = 0; i < 8; i++) {
				add(new InventoryButton(4 + 21 * i, -19, null, false, false, false, 0, ""));
			}

			//Left side
			for (int i = 0; i < 8; i++) {
				int y = 2 + 20 * i;
				if (y < 80) {
					add(new InventoryButton(-19, 2 + 20 * i, null, false, false, false, 0, ""));
				} else {
					add(new InventoryButton(-19, 2 + 20 * i - 166, null, false, false, true, 0, ""));
				}
			}

			//Bottom side
			for (int i = 0; i < 8; i++) {
				add(new InventoryButton(4 + 21 * i, 2, null, false, false, true, 0, ""));
			}
		}};
	}

	public static class InventoryButton {
		@Expose
		public int x;
		@Expose
		public int y;
		@Expose
		public boolean playerInvOnly;

		@Expose
		public boolean anchorRight;
		@Expose
		public boolean anchorBottom;

		@Expose
		public int backgroundIndex;
		@Expose
		public String command;
		@Expose
		public String icon;

		public boolean isActive() {
			return command.trim().length() > 0;
		}

		public InventoryButton(
			int x,
			int y,
			String icon,
			boolean playerInvOnly,
			boolean anchorRight,
			boolean anchorBottom,
			int backgroundIndex,
			String command
		) {
			this.x = x;
			this.y = y;
			this.icon = icon;
			this.playerInvOnly = playerInvOnly;
			this.anchorRight = anchorRight;
			this.anchorBottom = anchorBottom;
			this.backgroundIndex = backgroundIndex;
			this.command = command;
		}
	}

}
