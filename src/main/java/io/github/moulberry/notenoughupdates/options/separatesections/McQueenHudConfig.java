package io.github.moulberry.notenoughupdates.options.separatesections;

import com.google.gson.annotations.Expose;
import io.github.moulberry.moulconfig.annotations.ConfigAccordionId;
import io.github.moulberry.moulconfig.annotations.ConfigEditorAccordion;
import io.github.moulberry.moulconfig.annotations.ConfigEditorBoolean;
import io.github.moulberry.moulconfig.annotations.ConfigEditorButton;
import io.github.moulberry.moulconfig.annotations.ConfigEditorSlider;
import io.github.moulberry.moulconfig.annotations.ConfigOption;
import io.github.moulberry.notenoughupdates.NotEnoughUpdates;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenHudEditorGui;
import io.github.moulberry.notenoughupdates.mcqueen.McQueenManager;

public class McQueenHudConfig {

	@ConfigOption(name = "Touch HUD Editor (/mq hud)", desc = "Drag, resize (50%-200%), 2px-nudge, and toggle all 11 HUDs individually (including the 4-Quadrant CH Map)")
	@ConfigEditorButton(buttonText = "Edit All HUDs")
	public Runnable openHudEditor = () -> NotEnoughUpdates.INSTANCE.openGui = new McQueenHudEditorGui();

	// --- Accordion 1: Clean Phone UI Widgets (Video 2 Style, No HP/Mana/Defense Bar) ---

	@ConfigOption(name = "Clean Phone UI (Top Bar, 4-Quadrant Map & Pet Badge)", desc = "Clean mobile-tailored Top Status Bar, resizable CH 4-Quadrant Map with structure pins, Active Pet Badge & Target Distance Bar")
	@ConfigEditorAccordion(id = 1)
	public boolean cleanUiAccordion = true;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "1. Slim Top Status Bar", desc = "Compact dark translucent strip showing Purse, Bits, Zone, Ping/FPS & Lobby Day")
	@ConfigEditorBoolean
	public boolean topBarEnabled = true;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "2. Crystal Hollows 4-Quadrant Map", desc = "Live 4-zone map (Jungle, Mithril, Goblin, Precursor, Nucleus) with player arrow & synced structure pins")
	@ConfigEditorBoolean
	public boolean chMapEnabled = true;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "Hide 4-Quadrant Map Outside CH", desc = "Auto-hide the map outside Crystal Hollows (always visible inside /mq hud for dragging & resizing)")
	@ConfigEditorBoolean
	public boolean chMapHideOutsideCh = true;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "4-Quadrant Map Size (%)", desc = "Resize the Crystal Hollows 4-Quadrant Map (also resizable directly inside /mq hud)")
	@ConfigEditorSlider(minValue = 50, maxValue = 200, minStep = 5)
	public int chMapScale = 100;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "3. Active Pet Badge", desc = "Clean compact badge displaying your active Pet (Lvl + Name)")
	@ConfigEditorBoolean
	public boolean petBadgeEnabled = true;

	@Expose
	@ConfigAccordionId(id = 1)
	@ConfigOption(name = "4. Target Distance Bar", desc = "Clean 1-line readout showing your active waypoint or Gemstone Route pad distance (e.g. Crystal Nucleus ~400m)")
	@ConfigEditorBoolean
	public boolean targetDistEnabled = true;

	// --- Core Individual HUD Toggles ---

	@Expose
	@ConfigOption(name = "5. Compass Cooldown Timer HUD", desc = "Show the 20s Wishing Compass cooldown timer inside Crystal Hollows")
	@ConfigEditorBoolean
	public boolean timerHudEnabled = true;

	@Expose
	@ConfigOption(name = "6. Crystal & Parts Checklist HUD", desc = "Show 5 Crystals status, Precursor Automaton parts & Jungle Keys in CH (clean shadow text)")
	@ConfigEditorBoolean
	public boolean checklistHudEnabled = true;

	@Expose
	@ConfigOption(name = "Lobby Day & Reset Warning Line", desc = "Show true CH lobby day, server ID & Old / Resetting Soon / LOBBY RESETTING alerts")
	@ConfigEditorBoolean
	public boolean lobbyDayEnabled = true;

	@Expose
	@ConfigOption(name = "Live Server TPS Detector", desc = "Shows real Fakepixel TPS (Green/Yellow/Red) beside Lobby Day to spot laggy lobbies fast")
	@ConfigEditorBoolean
	public boolean showServerTps = true;

	@Expose
	@ConfigOption(name = "Nucleus Run Counter & Avg Timer", desc = "Times each Nucleus run from start to reward claim and shows Lobby Runs, Best & Avg time")
	@ConfigEditorBoolean
	public boolean nucleusRunHudEnabled = true;

	@Expose
	@ConfigOption(name = "Auto-Hide NEU Duplicate CH Overlay", desc = "Automatically hides NEU's built-in Automaton/CH overlay while McQueen's Checklist is ON so it never clashes with the Top Bar")
	@ConfigEditorBoolean
	public boolean hideNeuDuplicateChOverlay = true;

	@Expose
	@ConfigOption(name = "Auto-Push Mining HUD Below Checklist", desc = "Automatically shifts Mining HUD down whenever Need (0/6) or Jungle Keys expands the Checklist so they never overlap")
	@ConfigEditorBoolean
	public boolean autoPushMiningBelowChecklist = true;

	@Expose
	@ConfigOption(name = "7. Mining Speed / Ability / Powder HUD", desc = "Clean left-side shadow text for Mining Speed tick breakpoints, Ability CD, Drill Fuel & Powder/hr")
	@ConfigEditorBoolean
	public boolean miningHudEnabled = true;

	@Expose
	@ConfigOption(name = "Mining Speed Tick Breakpoint Line", desc = "Shows live Mining Speed tick breakpoint for Gemstones/Mithril in CH (full table via /mq ticks)")
	@ConfigEditorBoolean
	public boolean miningTicksHudEnabled = true;

	@Expose
	@ConfigOption(name = "Mining Ability & Drill Fuel Line", desc = "Show Mining Speed Boost / Pickobulus cooldown and held drill fuel %")
	@ConfigEditorBoolean
	public boolean miningAbilityHudEnabled = true;

	@Expose
	@ConfigOption(name = "Powder Grinding Session Line", desc = "Show Treasure Chests opened and Mithril/Gemstone powder/hr in CH")
	@ConfigEditorBoolean
	public boolean powderHudEnabled = true;

	@ConfigOption(name = "Reset Powder Session (/mq powder reset)", desc = "Clear current Crystal Hollows Treasure Chest & Powder/hr counters")
	@ConfigEditorButton(buttonText = "Reset")
	public Runnable resetPowderBtn = () -> McQueenManager.getInstance().getGarden().resetPowderSession();

	@Expose
	@ConfigOption(name = "8. Read-Only Yaw & Pitch HUD (Garden)", desc = "Display live decimal Yaw & Pitch in Garden")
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
	@ConfigOption(name = "9. Gemstone Route HUD", desc = "Show active permanent Gemstone Route & current Pad distance (movable & scalable in /mq hud)")
	@ConfigEditorBoolean
	public boolean grHudEnabled = true;

	@Expose
	@ConfigOption(name = "10. Craft & Upgrade Goal Tracker HUD (/mq goal)", desc = "Show your pinned craft/upgrade material progress on screen (per-profile)")
	@ConfigEditorBoolean
	public boolean goalHudEnabled = true;

	// --- Saved Positions & Scales (50-200%) for All 11 Individual HUDs (Edited Visually in /mq hud) ---

	@Expose public int topBarX = 8;
	@Expose public int topBarY = 4;
	@Expose public int topBarScale = 90;

	@Expose public int chMapX = 340;
	@Expose public int chMapY = 20;

	@Expose public int petBadgeX = 340;
	@Expose public int petBadgeY = 104;
	@Expose public int petBadgeScale = 90;

	@Expose public int targetDistX = 160;
	@Expose public int targetDistY = 18;
	@Expose public int targetDistScale = 95;

	@Expose public int hudX = 8;
	@Expose public int hudY = 20;
	@Expose public int timerScale = 95;

	@Expose public int checklistX = 8;
	@Expose public int checklistY = 32;
	@Expose public int checklistScale = 95;

	@Expose public int miningHudX = 8;
	@Expose public int miningHudY = 82;
	@Expose public int miningHudScale = 95;

	@Expose public int farmHudX = 8;
	@Expose public int farmHudY = 114;
	@Expose public int farmHudScale = 95;

	@Expose public int grHudX = 160;
	@Expose public int grHudY = 30;
	@Expose public int grHudScale = 95;

	@Expose public int goalHudX = 8;
	@Expose public int goalHudY = 136;
	@Expose public int goalHudScale = 90;

	@Expose public int pickupHudX = 8;
	@Expose public int pickupHudY = 182;
	@Expose public int pickupHudScale = 90;

	/**
	 * Applies a clean, non-overlapping Phone Safe Layout that leaves bottom corners open for mobile touch controls.
	 */
	public void applyPhoneSafeLayout(int screenW, int screenH) {
		int sw = Math.max(320, screenW);
		int sh = Math.max(180, screenH);
		int mapW = 78;

		topBarX = Math.max(6, (sw - 250) / 2);
		topBarY = 3;
		topBarScale = 90;

		chMapX = Math.max(10, sw - mapW - 8);
		chMapY = 18;
		chMapScale = 100;

		petBadgeX = Math.max(10, sw - 94);
		petBadgeY = 100;
		petBadgeScale = 90;

		targetDistX = Math.max(10, (sw - 120) / 2);
		targetDistY = Math.max(20, sh - 54);
		targetDistScale = 95;

		hudX = 6;
		hudY = 18;
		timerScale = 90;

		checklistX = 6;
		checklistY = 30;
		checklistScale = 90;

		miningHudX = 6;
		miningHudY = 82;
		miningHudScale = 90;

		farmHudX = 6;
		farmHudY = 118;
		farmHudScale = 90;

		grHudX = Math.max(10, (sw - 130) / 2);
		grHudY = 17;
		grHudScale = 90;

		goalHudX = 6;
		goalHudY = 144;
		goalHudScale = 85;

		pickupHudX = Math.max(10, sw - 128);
		pickupHudY = 118;
		pickupHudScale = 85;
	}
}
