package io.github.moulberry.notenoughupdates.options.separatesections;

import com.google.gson.annotations.Expose;
import io.github.moulberry.moulconfig.annotations.ConfigEditorBoolean;
import io.github.moulberry.moulconfig.annotations.ConfigEditorButton;
import io.github.moulberry.moulconfig.annotations.ConfigEditorSlider;
import io.github.moulberry.moulconfig.annotations.ConfigOption;
import io.github.moulberry.notenoughupdates.NotEnoughUpdates;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenHudEditorGui;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenManager;

public class McQueenHudConfig {

	@ConfigOption(name = "Touch Drag-to-Move HUD Editor (/mq hud)", desc = "Drag Compass Timer, Main CH/Mining HUD, Goal Tracker & Pickup Log anywhere on screen")
	@ConfigEditorButton(buttonText = "Move HUDs")
	public Runnable openHudEditor = () -> NotEnoughUpdates.INSTANCE.openGui = new McQueenHudEditorGui();

	@Expose
	@ConfigOption(name = "Compass Cooldown HUD", desc = "Show the 20s Wishing Compass cooldown timer inside Crystal Hollows")
	@ConfigEditorBoolean
	public boolean timerHudEnabled = true;

	@Expose
	@ConfigOption(name = "Timer HUD X", desc = "Horizontal position of Compass Cooldown HUD")
	@ConfigEditorSlider(minValue = 2, maxValue = 1200, minStep = 2)
	public int hudX = 10;

	@Expose
	@ConfigOption(name = "Timer HUD Y", desc = "Vertical position of Compass Cooldown HUD")
	@ConfigEditorSlider(minValue = 2, maxValue = 700, minStep = 2)
	public int hudY = 10;

	@Expose
	@ConfigOption(name = "Crystal & Parts Checklist HUD", desc = "Show 5 Crystals status, Precursor Automaton parts & Jungle Keys in CH")
	@ConfigEditorBoolean
	public boolean checklistHudEnabled = true;

	@Expose
	@ConfigOption(name = "Lobby Day & Reset Warning HUD", desc = "Show true CH lobby day, server ID & Old / Resetting Soon / LOBBY RESETTING alerts")
	@ConfigEditorBoolean
	public boolean lobbyDayEnabled = true;

	@Expose
	@ConfigOption(name = "Live Server TPS Detector", desc = "Shows real Fakepixel TPS (Green/Yellow/Red) beside Lobby Day to spot laggy lobbies fast")
	@ConfigEditorBoolean
	public boolean showServerTps = true;

	@Expose
	@ConfigOption(name = "Nucleus Run Counter & Avg Timer HUD", desc = "Times each Nucleus run from start to reward claim and shows Lobby Runs, Best & Avg time")
	@ConfigEditorBoolean
	public boolean nucleusRunHudEnabled = true;

	@Expose
	@ConfigOption(name = "Mining Speed Tick Breakpoint HUD", desc = "Shows live Mining Speed tick breakpoint for Gemstones/Mithril in CH (full table via /mq ticks)")
	@ConfigEditorBoolean
	public boolean miningTicksHudEnabled = true;

	@Expose
	@ConfigOption(name = "Main HUD X", desc = "Horizontal position of Lobby Day, TPS, Checklist, Nucleus Timer, Mining, Farm & Route HUDs")
	@ConfigEditorSlider(minValue = 2, maxValue = 1200, minStep = 2)
	public int checklistX = 10;

	@Expose
	@ConfigOption(name = "Main HUD Y", desc = "Vertical position of Lobby Day, TPS, Checklist, Nucleus Timer, Mining, Farm & Route HUDs")
	@ConfigEditorSlider(minValue = 2, maxValue = 700, minStep = 2)
	public int checklistY = 24;

	@Expose
	@ConfigOption(name = "Read-Only Yaw & Pitch HUD", desc = "Display live decimal Yaw & Pitch in Garden (read-only informational display)")
	@ConfigEditorBoolean
	public boolean angleHudEnabled = true;

	@Expose
	@ConfigOption(name = "All-Crop Farming Rate & Profit HUD", desc = "Show live Blocks/sec, Crops/hr & est. NPC coins/hr for all Garden crops")
	@ConfigEditorBoolean
	public boolean farmingHudEnabled = true;

	@Expose
	@ConfigOption(name = "Est. NPC Coins per Crop Block", desc = "Used by Farming Profit HUD to estimate NPC coins/hr based on your Farming Fortune")
	@ConfigEditorSlider(minValue = 20, maxValue = 500, minStep = 10)
	public int cropNpcCoinsPerBlock = 150;

	@ConfigOption(name = "Reset Farming Session (/mq farm reset)", desc = "Clear current crop counter, blocks/sec, and estimated coins/hr stats")
	@ConfigEditorButton(buttonText = "Reset")
	public Runnable resetFarmBtn = () -> McQueenManager.getInstance().getGarden().resetFarmingSession();

	@Expose
	@ConfigOption(name = "Pest, Visitor & Limbo Alarms", desc = "Play chimes and show screen banners for Pests, Visitors, and Server Kicks/Reboots")
	@ConfigEditorBoolean
	public boolean gardenAlertsEnabled = true;

	@Expose
	@ConfigOption(name = "Mining Ability & Drill Fuel HUD", desc = "Show Mining Speed Boost / Pickobulus cooldown and held drill fuel % (supports k-suffix fuel)")
	@ConfigEditorBoolean
	public boolean miningAbilityHudEnabled = true;

	@Expose
	@ConfigOption(name = "Powder Grinding Session HUD", desc = "Show Treasure Chests opened (accurate single-count) and Mithril/Gemstone powder/hr in CH")
	@ConfigEditorBoolean
	public boolean powderHudEnabled = true;

	@ConfigOption(name = "Reset Powder Session (/mq powder reset)", desc = "Clear current Crystal Hollows Treasure Chest & Powder/hr counters")
	@ConfigEditorButton(buttonText = "Reset")
	public Runnable resetPowderBtn = () -> McQueenManager.getInstance().getGarden().resetPowderSession();

	@Expose
	@ConfigOption(name = "Craft & Upgrade Goal Tracker HUD (/mq goal)", desc = "Show your pinned craft/upgrade material progress on screen (per-profile)")
	@ConfigEditorBoolean
	public boolean goalHudEnabled = true;

	@Expose
	@ConfigOption(name = "Goal HUD X", desc = "Horizontal position of Craft & Upgrade Goal Tracker HUD")
	@ConfigEditorSlider(minValue = 2, maxValue = 1200, minStep = 2)
	public int goalHudX = 10;

	@Expose
	@ConfigOption(name = "Goal HUD Y", desc = "Vertical position of Craft & Upgrade Goal Tracker HUD")
	@ConfigEditorSlider(minValue = 2, maxValue = 700, minStep = 2)
	public int goalHudY = 120;

	@Expose
	@ConfigOption(name = "Pickup Log HUD X", desc = "Horizontal position of Item & Powder Pickup Log HUD")
	@ConfigEditorSlider(minValue = 2, maxValue = 1200, minStep = 2)
	public int pickupHudX = 10;

	@Expose
	@ConfigOption(name = "Pickup Log HUD Y", desc = "Vertical position of Item & Powder Pickup Log HUD")
	@ConfigEditorSlider(minValue = 2, maxValue = 700, minStep = 2)
	public int pickupHudY = 190;
}
