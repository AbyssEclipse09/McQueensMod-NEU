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

package io.github.moulberry.notenoughupdates;

import com.google.common.collect.Sets;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import io.github.moulberry.moulconfig.observer.PropertyTypeAdapterFactory;
import io.github.moulberry.notenoughupdates.autosubscribe.AutoLoad;
import io.github.moulberry.notenoughupdates.autosubscribe.NEUAutoSubscribe;
import io.github.moulberry.notenoughupdates.core.BackgroundBlur;
import io.github.moulberry.notenoughupdates.core.config.ConfigUtil;
import io.github.moulberry.notenoughupdates.cosmetics.ShaderManager;
import io.github.moulberry.notenoughupdates.listener.ChatListener;
import io.github.moulberry.notenoughupdates.listener.ItemTooltipEssenceShopListener;
import io.github.moulberry.notenoughupdates.listener.ItemTooltipListener;
import io.github.moulberry.notenoughupdates.listener.ItemTooltipRngListener;
import io.github.moulberry.notenoughupdates.listener.NEUEventListener;
import io.github.moulberry.notenoughupdates.listener.RenderListener;
import io.github.moulberry.notenoughupdates.listener.WorldListener;
import io.github.moulberry.notenoughupdates.miscfeatures.CustomSkulls;
import io.github.moulberry.notenoughupdates.miscfeatures.FairySouls;
import io.github.moulberry.notenoughupdates.miscfeatures.NPCRetexturing;
import io.github.moulberry.notenoughupdates.miscfeatures.Navigation;
import io.github.moulberry.notenoughupdates.miscfeatures.PetInfoOverlay;
import io.github.moulberry.notenoughupdates.miscfeatures.SlotLocking;
import io.github.moulberry.notenoughupdates.miscfeatures.StorageManager;
import io.github.moulberry.notenoughupdates.miscfeatures.customblockzones.CustomBlockSounds;
import io.github.moulberry.notenoughupdates.miscfeatures.inventory.MuseumCheapestItemOverlay;
import io.github.moulberry.notenoughupdates.miscfeatures.inventory.MuseumItemHighlighter;
import io.github.moulberry.notenoughupdates.miscgui.itemcustomization.ItemCustomizeManager;
import io.github.moulberry.notenoughupdates.mixins.AccessorMinecraft;
import io.github.moulberry.notenoughupdates.options.NEUConfig;
import io.github.moulberry.notenoughupdates.options.separatesections.ApiData;
import io.github.moulberry.notenoughupdates.overlays.OverlayManager;
import io.github.moulberry.notenoughupdates.profileviewer.ProfileViewer;
import io.github.moulberry.notenoughupdates.recipes.RecipeGenerator;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenManager;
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
import io.github.moulberry.notenoughupdates.util.SBInfo;
import io.github.moulberry.notenoughupdates.util.Utils;
import io.github.moulberry.notenoughupdates.util.brigadier.BrigadierRoot;
import io.github.moulberry.notenoughupdates.util.hypixelapi.HypixelItemAPI;
import io.github.moulberry.notenoughupdates.util.kotlin.KotlinTypeAdapterFactory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.IReloadableResourceManager;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.event.ClickEvent;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.BiomeGenHell;
import net.minecraft.world.biome.BiomeGenJungle;
import net.minecraft.world.biome.BiomeGenMesa;
import net.minecraft.world.biome.BiomeGenSnow;
import net.minecraftforge.client.ClientCommandHandler;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.FMLClientHandler;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.Mod.EventHandler;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.awt.*;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.io.InputStreamReader;
import java.io.FileInputStream;
import java.io.BufferedReader;
import io.github.moulberry.notenoughupdates.miscgui.GuiInvButtonEditor;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraftforge.client.event.GuiOpenEvent;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import java.util.ArrayList;
import java.util.List;
import java.util.HashMap;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@NEUAutoSubscribe
@Mod(
	modid = NotEnoughUpdates.MODID, version = NotEnoughUpdates.VERSION, clientSideOnly = true, useMetadata = true,
	guiFactory = "io.github.moulberry.notenoughupdates.core.config.MoulConfigGuiForgeInterop")
public class NotEnoughUpdates {
	public static final String MODID = "notenoughupdates";
	public static final String VERSION = VersionConst.VERSION;
	private static final Pattern versionPattern = Pattern.compile("([0-9]+)\\.([0-9]+)\\.([0-9]+)");
	public static final int VERSION_ID = parseVersion(VERSION);

	private static int parseVersion(String versionName) {
		Matcher matcher = versionPattern.matcher(versionName);
		if (!matcher.matches()) {
			return 0;
		}
		int major = Integer.parseInt(matcher.group(1));
		if (major < 0 || major > 99) {
			return 0;
		}
		int minor = Integer.parseInt(matcher.group(2));
		if (minor < 0 || minor > 99) {
			return 0;
		}
		int patch = Integer.parseInt(matcher.group(3));
		if (patch < 0 || patch > 99) {
			return 0;
		}
		return major * 10000 + minor * 100 + patch;
	}

	public static final Logger LOGGER = LogManager.getLogger("NotEnoughUpdates");
	/**
	 * Registers the biomes for the crystal hollows here so optifine knows they exists
	 */
	public static final BiomeGenBase crystalHollowsJungle =
		(new BiomeGenJungle(101, true))
			.setColor(5470985)
			.setBiomeName("NeuCrystalHollowsJungle")
			.setFillerBlockMetadata(5470985)
			.setTemperatureRainfall(0.95F, 0.9F);
	public static final BiomeGenBase crystalHollowsMagmaFields =
		(new BiomeGenHell(102))
			.setColor(16711680)
			.setBiomeName("NeuCrystalHollowsMagmaFields")
			.setDisableRain()
			.setTemperatureRainfall(2.0F, 0.0F);
	public static final BiomeGenBase crystalHollowsGoblinHoldout =
		(new BiomeGenMesa(103, false, false))
			.setColor(13274213)
			.setBiomeName("NeuCrystalHollowsGoblinHoldout");
	public static final BiomeGenBase crystalHollowsPrecursorRemnants =
		(new BiomeGenMesa(104, false, true))
			.setColor(11573093)
			.setBiomeName("NeuCrystalHollowsPrecursorRemnants");
	public static final BiomeGenBase crystalHollowsMithrilDeposit =
		(new BiomeGenSnow(105, false))
			.setColor(16777215)
			.setBiomeName("NeuCrystalHollowsMithrilDeposits");
	public static final BiomeGenBase crystalHollowsCrystalNucleus =
		(new BiomeGenJungle(106, true))
			.setColor(5470985)
			.setBiomeName("NeuCrystalHollowsCrystalNucleus")
			.setFillerBlockMetadata(5470985)
			.setTemperatureRainfall(0.95F, 0.9F);
	public static final BiomeGenBase smolderingTomb =
		(new BiomeGenHell(107))
			.setColor(16777215)
			.setBiomeName("NeuSmolderingTomb");
	public static final BiomeGenBase glaciteMineshaft =
		(new BiomeGenSnow(108, false))
			.setColor(16777215)
			.setBiomeName("NeuGlaciteMineshaft");
	public static final BiomeGenBase glaciteTunnels =
		(new BiomeGenSnow(109, false))
			.setColor(16777215)
			.setBiomeName("NeuGlaciteTunnels");
	private static final long CHAT_MSG_COOLDOWN = 200;
	//Stolen from Biscut and used for detecting whether in skyblock
	private static final Set<String> SKYBLOCK_IN_ALL_LANGUAGES =
		Sets.newHashSet("SKYBLOCK", "\u7A7A\u5C9B\u751F\u5B58", "\u7A7A\u5CF6\u751F\u5B58",
			"SKIBLOCK", "FAKEPIXEL"
		); // april fools language
	public static NotEnoughUpdates INSTANCE = null;
	public static HashMap<String, String> petRarityToColourMap = new HashMap<String, String>() {{
		put("UNKNOWN", EnumChatFormatting.RED.toString());
		put("COMMON", EnumChatFormatting.WHITE.toString());
		put("UNCOMMON", EnumChatFormatting.GREEN.toString());
		put("RARE", EnumChatFormatting.BLUE.toString());
		put("EPIC", EnumChatFormatting.DARK_PURPLE.toString());
		put("LEGENDARY", EnumChatFormatting.GOLD.toString());
		put("MYTHIC", EnumChatFormatting.LIGHT_PURPLE.toString());
	}};
	public static ProfileViewer profileViewer;
	private final Gson gson = new GsonBuilder().setPrettyPrinting().excludeFieldsWithoutExposeAnnotation()
																						 .registerTypeAdapterFactory(new PropertyTypeAdapterFactory())
																						 .registerTypeAdapterFactory(KotlinTypeAdapterFactory.INSTANCE).create();
	public NEUManager manager;
	public NEUOverlay overlay;
	public NEUConfig config;
	public Navigation navigation = new Navigation(this);
	public GuiScreen openGui = null;
	public long lastOpenedGui = 0;
	public boolean packDevEnabled = false;
	public Color[][] colourMap = null;
	private File configFile;
	private long lastChatMessage = 0;
	private long secondLastChatMessage = 0;
	private String currChatMessage = null;
	private File neuDir;
	private boolean hasSkyblockScoreboard;
	private List<NEUConfig.InventoryButton> mcqueenHiddenInvButtons = null;

	public NotEnoughUpdates() {
		// Budget Construction Event
		((AccessorMinecraft) FMLClientHandler.instance().getClient())
			.onGetDefaultResourcePacks()
			.add(new NEURepoResourcePack(null, "neurepo"));
	}

	public File getConfigFile() {
		return this.configFile;
	}

	public void newConfigFile() {
		this.configFile = new File(NotEnoughUpdates.INSTANCE.getNeuDir(), "configNew.json");
	}

	public File getNeuDir() {
		return this.neuDir;
	}

	/**
	 * Instantiates NEUIo, NEUManager and NEUOverlay instances. Registers keybinds and adds a shutdown hook to clear tmp folder.
	 */
	@EventHandler
	public void preinit(FMLPreInitializationEvent event) {
		INSTANCE = this;

		neuDir = new File(event.getModConfigurationDirectory(), "notenoughupdates");
		neuDir.mkdirs();

		configFile = new File(neuDir, "configNew.json");

		if (configFile.exists()) {
			config = ConfigUtil.loadConfig(NEUConfig.class, configFile, gson);
		}

		ItemCustomizeManager.loadCustomization(new File(neuDir, "itemCustomization.json"));
		SlotLocking.getInstance().loadConfig(new File(neuDir, "slotLocking.json"));

		if (config == null) {
			config = new NEUConfig();
			saveConfig();
		} else {
			//add the trophy fishing tab to the config
			if (config.profileViewer.pageLayout.size() == 8) {
				config.profileViewer.pageLayout.add(8);
			}
			if (config.profileViewer.pageLayout.size() == 9) {
				config.profileViewer.pageLayout.add(9);
			}
			if (config.profileViewer.pageLayout.size() == 10) {
				config.profileViewer.pageLayout.add(10);
			}
			if (config.profileViewer.pageLayout.size() == 11) {
				config.profileViewer.pageLayout.add(11);
			}
			if (config.profileViewer.pageLayout.size() == 12) {
				config.profileViewer.pageLayout.add(12);
			}
			if (config.profileViewer.pageLayout.size() == 13) {
				config.profileViewer.pageLayout.add(13);
			}

			if (config.apiData.repoUser == null || config.apiData.repoUser.trim().isEmpty()) {
				config.apiData.repoUser = "NotEnoughUpdates";
			}
			if (config.apiData.repoName == null || config.apiData.repoName.trim().isEmpty()) {
				config.apiData.repoName = "NotEnoughUpdates-REPO";
			}
			// Pin official NotEnoughUpdates-REPO to pre-paper 1.8.9 classic-skull commit
			if ("NotEnoughUpdates".equalsIgnoreCase(config.apiData.repoUser) &&
				"NotEnoughUpdates-REPO".equalsIgnoreCase(config.apiData.repoName)) {
				if (config.apiData.repoBranch == null || config.apiData.repoBranch.trim().isEmpty() ||
					"master".equalsIgnoreCase(config.apiData.repoBranch.trim()) ||
					"prerelease".equalsIgnoreCase(config.apiData.repoBranch.trim())) {
					config.apiData.repoBranch = ApiData.CLASSIC_189_COMMIT;
				}
			}

			if (config.apiData.moulberryCodesApi.isEmpty()) {
				config.apiData.moulberryCodesApi = "moulberry.codes";
			}
			if (config.ahGraph.serverUrl.trim().isEmpty()) {
				config.ahGraph.serverUrl = "pricehistory.notenoughupdates.org";
			}

			saveConfig();
		}

		if (config != null)
			if (config.mining.powderGrindingTrackerResetMode == 2)
				OverlayManager.powderGrindingOverlay.load();

		applyMcQueenLiteConfig();

		// Clear all heavy NEU text overlays so RenderListener skips them at zero FPS cost
		OverlayManager.textOverlays.clear();

		// Register ONLY lightweight kept NEU listeners
		MinecraftForge.EVENT_BUS.register(new NEUEventListener(this));
		MinecraftForge.EVENT_BUS.register(new RenderListener(this));

		// Whitelist ONLY essential kept @NEUAutoSubscribe classes (cuts ~90 heavy unused NEU listeners!)
		final Set<String> allowedAutoLoad = Sets.newHashSet(
			"NotEnoughUpdates",
			"ItemCustomizeManager",
			"SlotLocking",
			"AccessoryBagOverlay",
			"EnchantStyleCustomizer",
			"TooltipTextScrolling",
			"SBInfo",
			"Constants",
			"TabListUtils",
			"BrigadierRoot",
			"SettingsCommand",
			"ScreenOpenCommands",
			"MiscCommands",
			"HelpCommand",
			"SearchCommand",
			"Coroutines"
		);
		AutoLoad.INSTANCE.provide(supplier -> {
			Object instance = supplier.get();
			if (instance != null && allowedAutoLoad.contains(instance.getClass().getSimpleName())) {
				MinecraftForge.EVENT_BUS.register(instance);
			}
		});

		if (Minecraft.getMinecraft().getResourceManager() instanceof IReloadableResourceManager) {
			IReloadableResourceManager rm = (IReloadableResourceManager) Minecraft.getMinecraft().getResourceManager();
			rm.registerReloadListener(new ItemCustomizeManager.ReloadListener());
		}

		BrigadierRoot.INSTANCE.updateHooks();

		manager = new NEUManager(this, neuDir);
		manager.loadItemInformation();
		overlay = new NEUOverlay(manager);
		profileViewer = new ProfileViewer(manager);

		// Initialize McQueen's mod [Fakepixel] Core Utilities (Hollows, Routes, HUDs, /mq)
		McQueenManager.getInstance().init(this);

		for (KeyBinding kb : manager.keybinds) {
			ClientRegistry.registerKeyBinding(kb);
		}

		Runtime.getRuntime().addShutdownHook(new Thread(() -> {
			File tmp = new File(neuDir, "tmp");
			if (tmp.exists()) {
				for (File tmpFile : tmp.listFiles()) {
					tmpFile.delete();
				}
				tmp.delete();
			}
		}));
	}

	public void saveConfig() {
		try {
			OverlayManager.powderGrindingOverlay.save();
		} catch (Exception ignored) {
		}

		boolean restoredInvButtons = false;
		if (mcqueenHiddenInvButtons != null && config != null && config.hidden != null && config.hidden.inventoryButtons != null) {
			if (config.hidden.inventoryButtons.isEmpty()) {
				config.hidden.inventoryButtons.addAll(mcqueenHiddenInvButtons);
				restoredInvButtons = true;
			}
		}
		try {
			ConfigUtil.saveConfig(config, configFile, gson);
		} finally {
			if (restoredInvButtons && config != null && config.hidden != null && config.hidden.inventoryButtons != null) {
				config.hidden.inventoryButtons.clear();
			}
		}

		ItemCustomizeManager.saveCustomization(new File(neuDir, "itemCustomization.json"));
		SlotLocking.getInstance().saveConfig(new File(neuDir, "slotLocking.json"));
	}

	/**
	 * If the last chat messages was sent >200ms ago, sends the message.
	 * If the last chat message was sent <200 ago, will cache the message for #onTick to handle.
	 */
	public void sendChatMessage(String message) {
		if (System.currentTimeMillis() - lastChatMessage > CHAT_MSG_COOLDOWN) {
			secondLastChatMessage = lastChatMessage;
			lastChatMessage = System.currentTimeMillis();
			Minecraft.getMinecraft().thePlayer.sendChatMessage(message);
			currChatMessage = null;
		} else {
			currChatMessage = message;
		}
	}

	public void trySendCommand(String message) {
		if (ClientCommandHandler.instance.executeCommand(Minecraft.getMinecraft().thePlayer, message) == 0) {
			sendChatMessage(message);
		}
	}

	public void displayLinks(JsonObject update, int totalWidth) {
		String discord_link = update.get("discord_link").getAsString();
		String youtube_link = update.get("youtube_link").getAsString();
		String twitch_link = update.get("twitch_link").getAsString();
		String github_link = update.get("github_link").getAsString();
		String other_text = update.get("other_text").getAsString();
		String other_link = update.get("other_link").getAsString();

		ChatComponentText other = null;
		if (other_text.length() > 0) {
			other = new ChatComponentText(
				EnumChatFormatting.GRAY + "[" + EnumChatFormatting.BLUE + other_text + EnumChatFormatting.GRAY + "]");
			other.setChatStyle(Utils.createClickStyle(ClickEvent.Action.OPEN_URL, other_link));
		}
		ChatComponentText links = new ChatComponentText("");
		ChatComponentText separator = new ChatComponentText(
			EnumChatFormatting.GRAY + EnumChatFormatting.BOLD.toString() + EnumChatFormatting.STRIKETHROUGH + "-");
		ChatComponentText discord = new ChatComponentText(
			EnumChatFormatting.GRAY + "[" + EnumChatFormatting.BLUE + "Discord" + EnumChatFormatting.GRAY + "]");
		discord.setChatStyle(Utils.createClickStyle(ClickEvent.Action.OPEN_URL, discord_link));
		ChatComponentText youtube = new ChatComponentText(
			EnumChatFormatting.GRAY + "[" + EnumChatFormatting.RED + "YouTube" + EnumChatFormatting.GRAY + "]");
		youtube.setChatStyle(Utils.createClickStyle(ClickEvent.Action.OPEN_URL, youtube_link));
		ChatComponentText twitch = new ChatComponentText(
			EnumChatFormatting.GRAY + "[" + EnumChatFormatting.DARK_PURPLE + "Twitch" + EnumChatFormatting.GRAY + "]");
		twitch.setChatStyle(Utils.createClickStyle(ClickEvent.Action.OPEN_URL, twitch_link));
		ChatComponentText github = new ChatComponentText(
			EnumChatFormatting.GRAY + "[" + EnumChatFormatting.DARK_PURPLE + "GitHub" + EnumChatFormatting.GRAY + "]");
		github.setChatStyle(Utils.createClickStyle(ClickEvent.Action.OPEN_URL, github_link));

		links.appendSibling(separator);
		links.appendSibling(discord);
		links.appendSibling(separator);
		links.appendSibling(youtube);
		links.appendSibling(separator);
		links.appendSibling(twitch);
		links.appendSibling(separator);
		links.appendSibling(github);
		links.appendSibling(separator);
		if (other != null) {
			links.appendSibling(other);
			links.appendSibling(separator);
		}
		FontRenderer fr = Minecraft.getMinecraft().fontRendererObj;
		int missingWidth = Math.max(0, totalWidth - fr.getStringWidth(links.getFormattedText()));
		int missingCharsOnEitherSide = missingWidth / fr.getStringWidth(EnumChatFormatting.BOLD + "-") / 2;
		StringBuilder sb = new StringBuilder(missingCharsOnEitherSide + 6);
		sb.append(EnumChatFormatting.GRAY);
		sb.append(EnumChatFormatting.BOLD);
		sb.append(EnumChatFormatting.STRIKETHROUGH);
		for (int i = 0; i < missingCharsOnEitherSide; i++) {
			sb.append("-");
		}
		String padding = sb.toString();
		ChatComponentText cp = new ChatComponentText("");
		cp.appendText(padding);
		cp.appendSibling(links);
		cp.appendText(padding);
		Minecraft.getMinecraft().thePlayer.addChatMessage(cp);
	}

	private void syncInventoryButtonsVisibility(GuiScreen screen) {
		if (config == null || config.hidden == null || config.hidden.inventoryButtons == null) return;
		boolean allow = (screen instanceof GuiInventory) || (screen instanceof GuiInvButtonEditor);
		if (allow) {
			if (mcqueenHiddenInvButtons != null) {
				if (config.hidden.inventoryButtons.isEmpty()) {
					config.hidden.inventoryButtons.addAll(mcqueenHiddenInvButtons);
				}
				mcqueenHiddenInvButtons = null;
			}
		} else {
			if (mcqueenHiddenInvButtons == null && !config.hidden.inventoryButtons.isEmpty()) {
				mcqueenHiddenInvButtons = new ArrayList<>(config.hidden.inventoryButtons);
				config.hidden.inventoryButtons.clear();
			}
		}
	}

	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public void onGuiOpenHideInvButtons(GuiOpenEvent event) {
		syncInventoryButtonsVisibility(event.gui);
	}

	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public void onGuiBgDrawHideInvButtons(GuiScreenEvent.BackgroundDrawnEvent event) {
		syncInventoryButtonsVisibility(event.gui);
	}

	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public void onGuiDrawPreHideInvButtons(GuiScreenEvent.DrawScreenEvent.Pre event) {
		syncInventoryButtonsVisibility(event.gui);
	}

	@SubscribeEvent(priority = EventPriority.HIGHEST)
	public void onGuiMousePreHideInvButtons(GuiScreenEvent.MouseInputEvent.Pre event) {
		syncInventoryButtonsVisibility(event.gui);
	}

	@SubscribeEvent
	public void onTick(TickEvent.ClientTickEvent event) {
		if (event.phase != TickEvent.Phase.START) return;
		syncInventoryButtonsVisibility(Minecraft.getMinecraft().currentScreen);
		if (Minecraft.getMinecraft().thePlayer == null) {
			openGui = null;
			currChatMessage = null;
			return;
		}
		long currentTime = System.currentTimeMillis();

		if (openGui != null) {
			if (Minecraft.getMinecraft().thePlayer.openContainer != null) {
				Minecraft.getMinecraft().thePlayer.closeScreen();
			}
			Minecraft.getMinecraft().displayGuiScreen(openGui);
			openGui = null;
			lastOpenedGui = System.currentTimeMillis();
		}
		if (currChatMessage != null && currentTime - lastChatMessage > CHAT_MSG_COOLDOWN) {
			lastChatMessage = currentTime;
			Minecraft.getMinecraft().thePlayer.sendChatMessage(currChatMessage);
			currChatMessage = null;
		}
	}

	public boolean isOnSkyblock() {
		if (!config.misc.onlyShowOnSkyblock) return true;
		return hasSkyblockScoreboard();
	}

	public boolean hasSkyblockScoreboard() {
		return hasSkyblockScoreboard;
	}

	private void applyMcQueenLiteConfig() {
		if (config == null) return;
		if (config.mcqueenAssistant == null) config.mcqueenAssistant = new McQueenAssistantConfig();
		if (config.mcqueenHollows == null) config.mcqueenHollows = new McQueenHollowsConfig();
		if (config.mcqueenHollows.navigation == null) config.mcqueenHollows.navigation = new McQueenNavigationConfig();
		if (config.mcqueenHollows.gemstoneRoutes == null) config.mcqueenHollows.gemstoneRoutes = new McQueenGemstoneRoutesConfig();
		if (config.mcqueenHollows.manualRoutes == null) config.mcqueenHollows.manualRoutes = new McQueenRoutesConfig();
		if (config.mcqueenGarden == null) config.mcqueenGarden = new McQueenGardenConfig();
		if (config.mcqueenHud == null) config.mcqueenHud = new McQueenHudConfig();
		if (config.mcqueenQol == null) config.mcqueenQol = new McQueenQolConfig();
		if (config.mcqueenQol.alerts == null) config.mcqueenQol.alerts = new McQueenAlertsConfig();
		if (config.mcqueenQol.customizer == null) config.mcqueenQol.customizer = new McQueenCustomizerConfig();
		if (config.mcqueenCommands == null) config.mcqueenCommands = new McQueenCommandsConfig();
		migrateMcQueenConfigToV122();
		migrateMcQueenConfigToV123();
		// Disable all heavy unused NEU GUIs, overlays, blur shaders, and updaters for mobile FPS
		config.about.autoUpdates = false;
		config.apiData.autoupdate_new = false;
		config.storageGUI.enableStorageGUI3 = false;
		config.storageGUI.showInvBackpack = false;
		config.enchantingSolvers.enableTableGUI = false;
		config.enchantingSolvers.enableHexGUI = false;
		config.enchantingSolvers.enableEnchantingSolvers = false;
		config.tradeMenu.enableCustomTrade = false;
		config.accessoryBag.enableOverlay = true;
		config.customArmour.enableArmourHud = false;
		config.petOverlay.petInvDisplay = false;
		config.calendar.showEventTimerInInventory = false;
		config.calendar.eventNotifications = false;
		config.dungeons.enableDungeonWin = false;
		config.dungeons.enableDungBlockOverlay = false;
		config.dungeons.croesusProfitOverlay = false;
		config.improvedSBMenu.enableSbMenus = false;
		config.minionHelper.gui = false;
		config.minionHelper.tooltip = false;
		config.mining.dwarvenOverlay = false;
		config.mining.crystalHollowOverlay = false;
		config.mining.wishingCompassSolver = false;
		config.mining.metalDetectorEnabled = false;
		config.mining.drillFuelBar = false;
		config.mining.puzzlerSolver = false;
		config.skillOverlays.farmingOverlay = false;
		config.skillOverlays.miningSkillOverlay = false;
		config.skillOverlays.FishingSkillOverlay = false;
		config.itemOverlays.enableTreecapOverlay = false;
		config.itemOverlays.enableWandOverlay = false;
		config.itemOverlays.enableZapperOverlay = false;
		config.itemOverlays.enableSmoothAOTE = false;
		config.itemOverlays.enableSmoothHyperion = false;
		config.itemOverlays.enableEtherwarpBlockOverlay = false;
		config.itemOverlays.enableBonemerangOverlay = false;
		config.itemOverlays.enableCrystalOverlay = false;
		config.notifications.doRamNotif = false;
		config.notifications.doFastRenderNotif = false;
		config.notifications.doOamNotif = false;
		config.itemlist.bgBlurFactor = 0; // Disables heavy mobile FBO blur shader
		if (!config.hidden.loadedModBefore) {
			config.hidden.loadedModBefore = true;
			config.slotLocking.enableSlotLocking = true;
			config.toolbar.quickCommands = true;
			config.misc.hidePotionEffect = true;
		}
	}

	/**
	 * One-time zero-data-loss migration from McQueen v1.2.0 / v1.2.1 flat sections to v1.2.2 nested sidebar sections.
	 * Also enforces wall-respecting tracers (through-walls OFF) and disables paid-only webSearchEnabled on free keys.
	 */
	private void migrateMcQueenConfigToV122() {
		if (config == null || config.mcqueenHud == null || config.mcqueenHud.configSchemaVersion >= 122) return;
		try {
			if (configFile != null && configFile.exists()) {
				JsonObject root = null;
				try (BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(configFile), StandardCharsets.UTF_8))) {
					root = gson.fromJson(br, JsonObject.class);
				}
				if (root != null) {
					JsonObject oldHol = root.has("mcqueenHollows") && root.get("mcqueenHollows").isJsonObject() ? root.getAsJsonObject("mcqueenHollows") : null;
					JsonObject oldNav = root.has("mcqueenNavigation") && root.get("mcqueenNavigation").isJsonObject() ? root.getAsJsonObject("mcqueenNavigation") : null;
					JsonObject oldGr = root.has("mcqueenGemstoneRoutes") && root.get("mcqueenGemstoneRoutes").isJsonObject() ? root.getAsJsonObject("mcqueenGemstoneRoutes") : null;
					JsonObject oldRt = root.has("mcqueenRoutes") && root.get("mcqueenRoutes").isJsonObject() ? root.getAsJsonObject("mcqueenRoutes") : null;
					JsonObject oldHud = root.has("mcqueenHud") && root.get("mcqueenHud").isJsonObject() ? root.getAsJsonObject("mcqueenHud") : null;
					JsonObject oldQol = root.has("mcqueenQol") && root.get("mcqueenQol").isJsonObject() ? root.getAsJsonObject("mcqueenQol") : null;
					JsonObject oldAlerts = root.has("mcqueenAlerts") && root.get("mcqueenAlerts").isJsonObject() ? root.getAsJsonObject("mcqueenAlerts") : null;

					McQueenNavigationConfig nav = config.mcqueenHollows.navigation;
					McQueenGemstoneRoutesConfig gr = config.mcqueenHollows.gemstoneRoutes;
					McQueenRoutesConfig rt = config.mcqueenHollows.manualRoutes;
					McQueenAlertsConfig al = config.mcqueenQol.alerts;

					if (oldHol != null) {
						if (oldHol.has("enabled") && !oldHol.has("beaconsEnabled")) {
							boolean oldEn = oldHol.get("enabled").getAsBoolean();
							config.mcqueenHollows.beaconsEnabled = oldEn;
							nav.waypointsEnabled = oldEn;
						}
						if (oldHol.has("cleanPillWaypoints")) nav.cleanPillWaypoints = oldHol.get("cleanPillWaypoints").getAsBoolean();
						if (oldHol.has("waypointSizePercent")) nav.waypointSizePercent = oldHol.get("waypointSizePercent").getAsInt();
						if (oldHol.has("showCoords")) nav.showCoords = oldHol.get("showCoords").getAsBoolean();
						if (oldHol.has("tracerEnabled")) nav.tracerEnabled = oldHol.get("tracerEnabled").getAsBoolean();
						if (oldHol.has("pathfinderEnabled")) nav.pathfinderEnabled = oldHol.get("pathfinderEnabled").getAsBoolean();
						if (oldHol.has("pathfinderAutoNucleus")) nav.pathfinderAutoNucleus = oldHol.get("pathfinderAutoNucleus").getAsBoolean();
						if (oldHol.has("pathfinderAllowOtherTargets")) nav.pathfinderAllowOtherTargets = oldHol.get("pathfinderAllowOtherTargets").getAsBoolean();
						if (oldHol.has("pathfinderColorIndex")) {
							int pCol = oldHol.get("pathfinderColorIndex").getAsInt();
							nav.pathfinderColorIndex = pCol;
							nav.tracerColorIndex = pCol;
						}
					}
					if (oldNav != null) {
						if (oldNav.has("waypointsEnabled")) nav.waypointsEnabled = oldNav.get("waypointsEnabled").getAsBoolean();
						if (oldNav.has("cleanPillWaypoints")) nav.cleanPillWaypoints = oldNav.get("cleanPillWaypoints").getAsBoolean();
						if (oldNav.has("waypointSizePercent")) nav.waypointSizePercent = oldNav.get("waypointSizePercent").getAsInt();
						if (oldNav.has("showCoords")) nav.showCoords = oldNav.get("showCoords").getAsBoolean();
						if (oldNav.has("tracerEnabled")) nav.tracerEnabled = oldNav.get("tracerEnabled").getAsBoolean();
						if (oldNav.has("tracerColorIndex")) nav.tracerColorIndex = oldNav.get("tracerColorIndex").getAsInt();
						if (oldNav.has("pathfinderEnabled")) nav.pathfinderEnabled = oldNav.get("pathfinderEnabled").getAsBoolean();
						if (oldNav.has("pathfinderAutoNucleus")) nav.pathfinderAutoNucleus = oldNav.get("pathfinderAutoNucleus").getAsBoolean();
						if (oldNav.has("pathfinderAllowOtherTargets")) nav.pathfinderAllowOtherTargets = oldNav.get("pathfinderAllowOtherTargets").getAsBoolean();
						if (oldNav.has("pathfinderColorIndex")) nav.pathfinderColorIndex = oldNav.get("pathfinderColorIndex").getAsInt();
					}
					if (oldGr != null) {
						if (oldGr.has("enabled")) gr.enabled = oldGr.get("enabled").getAsBoolean();
						if (oldGr.has("grHudEnabled")) gr.grHudEnabled = oldGr.get("grHudEnabled").getAsBoolean();
					}
					if (oldRt != null) {
						if (oldRt.has("routesRenderEnabled")) rt.routesRenderEnabled = oldRt.get("routesRenderEnabled").getAsBoolean();
						if (oldRt.has("routeShowLines")) rt.routeShowLines = oldRt.get("routeShowLines").getAsBoolean();
						if (oldRt.has("routeLoopDefault")) rt.routeLoopDefault = oldRt.get("routeLoopDefault").getAsBoolean();
						if (oldRt.has("routeRecordSpacing")) rt.routeRecordSpacing = oldRt.get("routeRecordSpacing").getAsFloat();
						if (oldRt.has("nextRouteName")) rt.nextRouteName = oldRt.get("nextRouteName").getAsString();
					}
					if (oldHud != null) {
						if (oldHud.has("chMapEnabled")) config.mcqueenHollows.chMapEnabled = oldHud.get("chMapEnabled").getAsBoolean();
						if (oldHud.has("chMapHideOutsideCh")) config.mcqueenHollows.chMapHideOutsideCh = oldHud.get("chMapHideOutsideCh").getAsBoolean();
						if (oldHud.has("chMapScale")) config.mcqueenHollows.chMapScale = oldHud.get("chMapScale").getAsInt();
						if (oldHud.has("timerHudEnabled")) config.mcqueenHollows.timerHudEnabled = oldHud.get("timerHudEnabled").getAsBoolean();
						if (oldHud.has("checklistHudEnabled")) config.mcqueenHollows.checklistHudEnabled = oldHud.get("checklistHudEnabled").getAsBoolean();
						if (oldHud.has("lobbyDayEnabled")) config.mcqueenHollows.lobbyDayEnabled = oldHud.get("lobbyDayEnabled").getAsBoolean();
						if (oldHud.has("nucleusRunHudEnabled")) config.mcqueenHollows.nucleusRunHudEnabled = oldHud.get("nucleusRunHudEnabled").getAsBoolean();
						if (oldHud.has("hideNeuDuplicateChOverlay")) config.mcqueenHollows.hideNeuDuplicateChOverlay = oldHud.get("hideNeuDuplicateChOverlay").getAsBoolean();
						if (oldHud.has("autoPushMiningBelowChecklist")) config.mcqueenHollows.autoPushMiningBelowChecklist = oldHud.get("autoPushMiningBelowChecklist").getAsBoolean();
						if (oldHud.has("miningHudEnabled")) config.mcqueenHollows.miningHudEnabled = oldHud.get("miningHudEnabled").getAsBoolean();
						if (oldHud.has("miningTicksHudEnabled")) config.mcqueenHollows.miningTicksHudEnabled = oldHud.get("miningTicksHudEnabled").getAsBoolean();
						if (oldHud.has("miningAbilityHudEnabled")) config.mcqueenHollows.miningAbilityHudEnabled = oldHud.get("miningAbilityHudEnabled").getAsBoolean();
						if (oldHud.has("powderHudEnabled")) config.mcqueenHollows.powderHudEnabled = oldHud.get("powderHudEnabled").getAsBoolean();
						if (oldHud.has("angleHudEnabled")) config.mcqueenGarden.angleHudEnabled = oldHud.get("angleHudEnabled").getAsBoolean();
						if (oldHud.has("farmingHudEnabled")) config.mcqueenGarden.farmingHudEnabled = oldHud.get("farmingHudEnabled").getAsBoolean();
						if (oldHud.has("cropNpcCoinsPerBlock")) config.mcqueenGarden.cropNpcCoinsPerBlock = oldHud.get("cropNpcCoinsPerBlock").getAsInt();
						if (oldHud.has("gardenAlertsEnabled")) config.mcqueenGarden.gardenAlertsEnabled = oldHud.get("gardenAlertsEnabled").getAsBoolean();
						if (oldHud.has("grHudEnabled")) gr.grHudEnabled = oldHud.get("grHudEnabled").getAsBoolean();
					}
					if (oldQol != null) {
						if (oldQol.has("pickupLogEnabled")) config.mcqueenHud.pickupLogEnabled = oldQol.get("pickupLogEnabled").getAsBoolean();
						if (oldQol.has("keywordPingsEnabled")) al.keywordPingsEnabled = oldQol.get("keywordPingsEnabled").getAsBoolean();
						if (oldQol.has("pingKeywords")) al.pingKeywords = oldQol.get("pingKeywords").getAsString();
						if (oldQol.has("rngJournalEnabled")) al.rngJournalEnabled = oldQol.get("rngJournalEnabled").getAsBoolean();
						if (oldQol.has("chatCompactorEnabled")) al.chatCompactorEnabled = oldQol.get("chatCompactorEnabled").getAsBoolean();
						if (oldQol.has("compactDamageNumbers")) al.compactDamageNumbers = oldQol.get("compactDamageNumbers").getAsBoolean();
					}
					if (oldAlerts != null) {
						if (oldAlerts.has("keywordPingsEnabled")) al.keywordPingsEnabled = oldAlerts.get("keywordPingsEnabled").getAsBoolean();
						if (oldAlerts.has("pingKeywords")) al.pingKeywords = oldAlerts.get("pingKeywords").getAsString();
						if (oldAlerts.has("rngJournalEnabled")) al.rngJournalEnabled = oldAlerts.get("rngJournalEnabled").getAsBoolean();
						if (oldAlerts.has("chatCompactorEnabled")) al.chatCompactorEnabled = oldAlerts.get("chatCompactorEnabled").getAsBoolean();
						if (oldAlerts.has("compactDamageNumbers")) al.compactDamageNumbers = oldAlerts.get("compactDamageNumbers").getAsBoolean();
					}
				}
			}
		} catch (Throwable ignored) {}
		// Enforce clean wall-respecting tracers and free-tier-safe AI defaults once on v1.2.2 upgrade
		config.mcqueenHollows.navigation.tracerThroughWalls = false;
		config.mcqueenHollows.gemstoneRoutes.routeThroughWalls = false;
		if (config.mcqueenAssistant != null) {
			config.mcqueenAssistant.webSearchEnabled = false;
		}
		config.mcqueenHud.configSchemaVersion = 122;
		saveConfig();
	}

	/**
	 * One-time migration to McQueen v1.2.3: ensures Slot Locking is enabled by default,
	 * keeps wall-respecting tracers, and resets companion personality cleanly to Cute & Teasing.
	 */
	private void migrateMcQueenConfigToV123() {
		if (config == null || config.mcqueenHud == null || config.mcqueenHud.configSchemaVersion >= 123) return;
		if (config.slotLocking != null) {
			config.slotLocking.enableSlotLocking = true;
		}
		if (config.mcqueenAssistant != null) {
			config.mcqueenAssistant.vibeIndex = 0;
		}
		if (config.mcqueenHollows != null && config.mcqueenHollows.navigation != null) {
			config.mcqueenHollows.navigation.tracerThroughWalls = false;
		}
		config.mcqueenHud.configSchemaVersion = 123;
		saveConfig();
	}

	public void updateSkyblockScoreboard() {
		Minecraft mc = Minecraft.getMinecraft();

		if (mc != null && mc.theWorld != null && mc.thePlayer != null) {
			if (mc.isSingleplayer()) {
				SBInfo.getInstance().resetScoreboardLocation();
				hasSkyblockScoreboard = false;
				return;
			}

			// Fakepixel & Hypixel compatible SkyBlock scoreboard detection (no Hypixel clientBrand lockout!)
			Scoreboard scoreboard = mc.theWorld.getScoreboard();
			ScoreObjective sidebarObjective = scoreboard.getObjectiveInDisplaySlot(1);
			if (sidebarObjective != null) {
				String objectiveName = sidebarObjective.getDisplayName()
					.replaceAll("(?i)\\u00A7.", "")
					.replaceAll("[^\\x20-\\x7E]", "")
					.trim()
					.toUpperCase(Locale.ROOT);
				for (String skyblock : SKYBLOCK_IN_ALL_LANGUAGES) {
					if (objectiveName.contains(skyblock)) {
						hasSkyblockScoreboard = true;
						return;
					}
				}
			}

			// Fallback: if connected to Fakepixel server IP, keep SkyBlock features active
			if (mc.getCurrentServerData() != null && mc.getCurrentServerData().serverIP != null &&
				mc.getCurrentServerData().serverIP.toLowerCase(Locale.ROOT).contains("fakepixel")) {
				hasSkyblockScoreboard = true;
				return;
			}

			SBInfo.getInstance().resetScoreboardLocation();
			hasSkyblockScoreboard = false;
		}
	}
}
// McQueen bundle 2026-12-15
